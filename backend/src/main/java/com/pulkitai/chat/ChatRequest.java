package com.pulkitai.chat;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Payload posted by {@code @ai-sdk/react}'s {@code useChat()} transport.
 *
 * <p>In AI SDK v5 a message no longer carries a plain {@code content} string - its
 * text lives in {@code parts}. Both shapes are accepted so the backend stays
 * tolerant of older clients.</p>
 */
public record ChatRequest(List<UIMessage> messages) {

    public record UIMessage(String id, String role, String content, List<Part> parts) {

        public String text() {
            if (content != null && !content.isBlank()) {
                return content;
            }
            if (parts == null) {
                return "";
            }
            return parts.stream()
                    .filter(part -> "text".equals(part.type()))
                    .map(Part::text)
                    .filter(java.util.Objects::nonNull)
                    .collect(Collectors.joining());
        }
    }

    public record Part(String type, String text) {
    }
}
