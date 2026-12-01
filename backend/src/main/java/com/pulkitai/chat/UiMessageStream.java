package com.pulkitai.chat;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Writes the <em>AI SDK UI Message Stream</em> protocol over Server-Sent Events.
 *
 * <p>This is the exact wire format {@code toUIMessageStreamResponse()} produces on
 * the Vercel AI SDK side, so the unmodified {@code useChat()} client on the Next.js
 * side can consume it:</p>
 *
 * <pre>
 * data: {"type":"start","messageId":"msg_..."}
 *
 * data: {"type":"text-start","id":"txt_..."}
 *
 * data: {"type":"text-delta","id":"txt_...","delta":"Hello"}
 *
 * data: {"type":"text-end","id":"txt_..."}
 *
 * data: {"type":"finish","finishReason":"stop"}
 *
 * data: [DONE]
 *
 * </pre>
 *
 * <p>Implementing the protocol by hand (instead of delegating to the SDK) is what
 * lets a Spring Boot service stream tokens to a React client that was written for
 * the Vercel AI SDK.</p>
 */
public final class UiMessageStream {

    private static final Logger log = LoggerFactory.getLogger(UiMessageStream.class);

    private final SseEmitter emitter = new SseEmitter(0L);
    private final String messageId = "msg_" + UUID.randomUUID();
    private final String textPartId = "txt_" + UUID.randomUUID();

    /** Set once the client goes away so we stop writing to a dead socket. */
    private volatile boolean closed;

    public SseEmitter emitter() {
        return emitter;
    }

    public boolean isClosed() {
        return closed;
    }

    /** Announces the assistant message and opens a text part. */
    public void start() {
        send("start", Map.of("messageId", messageId));
        send("text-start", Map.of("id", textPartId));
    }

    /** Emits one token. @return false when the client has disconnected */
    public boolean delta(String text) {
        if (text == null || text.isEmpty()) {
            return !closed;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", textPartId);
        payload.put("delta", text);
        return send("text-delta", payload);
    }

    public void closeText() {
        send("text-end", Map.of("id", textPartId));
    }

    public void finish() {
        send("finish", Map.of("finishReason", "stop"));
    }

    /** Surfaces a failure to the client, which flips {@code useChat()} into its error state. */
    public void error(String message) {
        if (closed) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("errorText", message);
        send("error", payload);
    }

    /** SSE end-of-stream marker understood by {@code parseJsonEventStream}. */
    public void done() {
        if (closed) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().data("[DONE]", MediaType.TEXT_PLAIN));
        } catch (IOException | IllegalStateException e) {
            closed = true;
        }
    }

    public void complete() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            emitter.complete();
        } catch (IllegalStateException e) {
            log.debug("Emitter already completed", e);
        }
    }

    /** @return {@code false} when the write failed (client gone) */
    private boolean send(String type, Map<String, Object> fields) {
        if (closed) {
            return false;
        }
        Map<String, Object> chunk = new LinkedHashMap<>();
        chunk.put("type", type);
        chunk.putAll(fields);
        try {
            emitter.send(SseEmitter.event().data(chunk, MediaType.APPLICATION_JSON));
            return true;
        } catch (IOException | IllegalStateException e) {
            closed = true;
            log.debug("SSE write failed, closing stream", e);
            return false;
        }
    }
}
