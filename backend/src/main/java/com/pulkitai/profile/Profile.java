package com.pulkitai.profile;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The persona document that is persisted as {@code data/profile.json}.
 *
 * <p>Modelled as a Java record so the shape is enforced at compile time and Jackson
 * (2.12+) deserialises it natively - no setters, no mutable DTO.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Profile(
        String name,
        String title,
        String image,
        String bio,
        List<Experience> experience,
        List<Journey> journey,
        List<String> skills,
        List<Project> projects,
        List<String> followUpQuestions) {

    public record Experience(String role, String company, String duration, String description) {
    }

    public record Journey(String year, String milestone) {
    }

    public record Project(String name, String description, List<String> tech) {
    }
}
