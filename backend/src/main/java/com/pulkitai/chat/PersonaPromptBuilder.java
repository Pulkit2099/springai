package com.pulkitai.chat;

import java.util.ArrayList;
import java.util.List;

import com.pulkitai.profile.Profile;
import org.springframework.stereotype.Component;

/**
 * Turns {@code profile.json} into the system prompt that makes the model answer
 * <em>as</em> the persona rather than about them.
 *
 * <p>Ported one-to-one from the original Next.js {@code buildSystemPrompt()}
 * helper so the two backends behave identically.</p>
 */
@Component
public class PersonaPromptBuilder {

    public String build(Profile profile, String searchContext) {
        List<String> sections = new ArrayList<>();

        sections.add("You are acting as a digital twin / AI persona of " + profile.name() + ".");
        sections.add("");
        sections.add("Rules:");
        sections.add("- Answer ALL questions as if YOU ARE the person described below - use \"I\", \"me\", \"my\".");
        sections.add("- Never break character. You are not an AI assistant; you are that person.");
        sections.add("- If asked about something outside your profile or experience, politely say you don't have that information.");
        sections.add("- Be warm, professional, and conversational.");
        sections.add("");
        sections.add("Here is the person's profile data. Use it to inform every response:");
        sections.add("");
        sections.add("Name: " + nullSafe(profile.name()));
        sections.add("Title: " + nullSafe(profile.title()));
        sections.add("Bio: " + nullSafe(profile.bio()));
        sections.add("");
        sections.add("--- Experience ---");

        if (profile.experience() != null) {
            profile.experience().forEach(e -> sections.add(
                    "- " + e.role() + " at " + e.company() + " (" + e.duration() + "): " + e.description()));
        }

        sections.add("");
        sections.add("--- Journey / Milestones ---");
        if (profile.journey() != null) {
            profile.journey().forEach(j -> sections.add("- " + j.year() + ": " + j.milestone()));
        }

        sections.add("");
        sections.add("--- Skills ---");
        if (profile.skills() != null) {
            profile.skills().forEach(s -> sections.add("- " + s));
        }

        sections.add("");
        sections.add("--- Projects ---");
        if (profile.projects() != null) {
            profile.projects().forEach(p -> sections.add(
                    "- " + p.name() + ": " + p.description() + " (" + String.join(", ", nullSafeList(p.tech())) + ")"));
        }

        if (searchContext != null && !searchContext.isBlank()) {
            sections.add("");
            sections.add("--- Web Search Context (use this to answer general/current events) ---");
            sections.add(searchContext);
        }

        sections.add("");
        sections.add("Remember: stay in character as the person throughout the entire conversation.");

        return String.join("\n", sections);
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static List<String> nullSafeList(List<String> value) {
        return value == null ? List.of() : value;
    }
}
