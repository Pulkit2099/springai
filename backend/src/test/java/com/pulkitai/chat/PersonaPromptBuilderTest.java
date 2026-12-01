package com.pulkitai.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.pulkitai.profile.Profile;
import org.junit.jupiter.api.Test;

/**
 * The prompt is the heart of the "digital twin" behaviour, so it is pinned by a test.
 */
class PersonaPromptBuilderTest {

    private final PersonaPromptBuilder builder = new PersonaPromptBuilder();

    private Profile profile() {
        return new Profile(
                "Pulkit",
                "Full-Stack Developer",
                "/persona/main.jpg",
                "I build things.",
                List.of(new Profile.Experience("Senior Developer", "Tech Corp", "2022 - Present", "Shipping")),
                List.of(new Profile.Journey("2018", "Started")),
                List.of("Java", "Spring Boot"),
                List.of(new Profile.Project("CollabFlow", "Real-time tool", List.of("React"))),
                List.of("How did you start?"));
    }

    @Test
    void buildsAnInCharacterSystemPrompt() {
        String prompt = builder.build(profile(), null);

        assertThat(prompt)
                .contains("digital twin / AI persona of Pulkit")
                .contains("Never break character")
                .contains("Name: Pulkit")
                .contains("Senior Developer at Tech Corp (2022 - Present): Shipping")
                .contains("- 2018: Started")
                .contains("- Java")
                .contains("- CollabFlow: Real-time tool (React)")
                .doesNotContain("Web Search Context");
    }

    @Test
    void appendsWebSearchContextWhenProvided() {
        String prompt = builder.build(profile(), "Answer: Java 25 released");

        assertThat(prompt)
                .contains("--- Web Search Context")
                .contains("Answer: Java 25 released");
    }

    @Test
    void toleratesMissingSections() {
        Profile empty = new Profile("A", null, null, null, null, null, null, null, null);

        String prompt = builder.build(empty, null);

        assertThat(prompt).contains("Name: A").contains("Title: ");
    }

    @Test
    void chatRequestSupportsBothContentShapes() {
        ChatRequest withContent = new ChatRequest(
                List.of(new ChatRequest.UIMessage("1", "user", "hello", null)));
        assertThat(withContent.messages().get(0).text()).isEqualTo("hello");

        ChatRequest withParts = new ChatRequest(
                List.of(new ChatRequest.UIMessage("1", "user", null,
                        List.of(new ChatRequest.Part("text", "hi there"),
                                new ChatRequest.Part("tool-confirmation", "ignored")))));
        assertThat(withParts.messages().get(0).text()).isEqualTo("hi there");
    }
}
