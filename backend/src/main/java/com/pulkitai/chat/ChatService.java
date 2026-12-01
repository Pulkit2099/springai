package com.pulkitai.chat;

import java.util.ArrayList;
import java.util.List;

import com.pulkitai.profile.Profile;
import com.pulkitai.profile.ProfileService;
import com.pulkitai.search.WebSearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

/**
 * Orchestrates one streaming chat turn:
 *
 * <ol>
 *   <li>load the persona and (optionally) fetch live web context,</li>
 *   <li>assemble the system prompt + conversation history,</li>
 *   <li>stream Spring AI's {@code ChatClient} tokens straight into the UI Message
 *       SSE stream the React client understands.</li>
 * </ol>
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatClient chatClient;
    private final ProfileService profileService;
    private final WebSearchService webSearchService;
    private final PersonaPromptBuilder promptBuilder;

    public ChatService(ChatClient.Builder chatClientBuilder,
                       ProfileService profileService,
                       WebSearchService webSearchService,
                       PersonaPromptBuilder promptBuilder) {
        this.chatClient = chatClientBuilder.build();
        this.profileService = profileService;
        this.webSearchService = webSearchService;
        this.promptBuilder = promptBuilder;
    }

    public SseEmitter stream(ChatRequest request) {
        UiMessageStream stream = new UiMessageStream();
        SseEmitter emitter = stream.emitter();

        List<ChatRequest.UIMessage> incoming =
                request.messages() == null ? List.of() : request.messages();

        Profile profile;
        try {
            profile = profileService.get();
        } catch (RuntimeException e) {
            log.error("Cannot start chat turn", e);
            stream.start();
            stream.error("Persona profile could not be loaded: " + e.getMessage());
            stream.complete();
            return emitter;
        }

        // Best effort - the chat must still work when search is disabled/failing
        String searchContext = webSearchService.context(lastQuestion(incoming));
        String systemPrompt = promptBuilder.build(profile, searchContext);
        List<Message> history = toSpringMessages(incoming);

        stream.start();

        try {
            Disposable subscription = chatClient.prompt()
                    .system(systemPrompt)
                    .messages(history)
                    .stream()
                    .content()
                    .subscribe(
                            token -> {
                                if (!stream.delta(token)) {
                                    throw new ClientDisconnected();
                                }
                            },
                            error -> fail(stream, emitter, error),
                            () -> complete(stream, emitter));

            emitter.onCompletion(subscription::dispose);
            emitter.onError(error -> subscription.dispose());
        } catch (Exception e) {
            fail(stream, emitter, e);
        }

        return emitter;
    }

    private void complete(UiMessageStream stream, SseEmitter emitter) {
        stream.closeText();
        stream.finish();
        stream.done();
        emitter.complete();
    }

    private void fail(UiMessageStream stream, SseEmitter emitter, Throwable error) {
        if (error instanceof ClientDisconnected) {
            log.info("Client disconnected mid-stream");
            stream.complete();
            return;
        }
        log.error("Chat streaming failed", error);
        stream.error("Something went wrong while generating a response. Please try again.");
        stream.complete();
    }

    /** The newest question is what we try to ground with web search. */
    private String lastQuestion(List<ChatRequest.UIMessage> messages) {
        if (messages.isEmpty()) {
            return "";
        }
        return messages.get(messages.size() - 1).text();
    }

    /**
     * Maps AI SDK messages onto Spring AI messages. System messages are intentionally
     * dropped - the persona system prompt is rebuilt from {@code profile.json} on
     * every turn so it can never drift from the stored data.
     */
    private List<Message> toSpringMessages(List<ChatRequest.UIMessage> messages) {
        List<Message> history = new ArrayList<>(messages.size());
        for (ChatRequest.UIMessage message : messages) {
            String role = message.role() == null ? "" : message.role();
            String text = message.text();
            if (text.isBlank()) {
                continue;
            }
            switch (role) {
                case "user" -> history.add(new UserMessage(text));
                case "assistant" -> history.add(new AssistantMessage(text));
                default -> {
                    // ignore system/tool roles from the client
                }
            }
        }
        return history;
    }

    /** Thrown from {@code onNext} to cancel the upstream LLM subscription. */
    private static final class ClientDisconnected extends RuntimeException {
        private ClientDisconnected() {
            super("client disconnected", null, false, false);
        }
    }
}
