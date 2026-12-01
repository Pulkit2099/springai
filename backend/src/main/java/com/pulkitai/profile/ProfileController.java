package com.pulkitai.profile;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the persona document to the Next.js client.
 *
 * <pre>
 * GET  /api/profile        - read profile.json
 * POST /api/profile        - merge-update profile.json
 * </pre>
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Profile get() {
        return profileService.get();
    }

    @PostMapping
    public ProfileResponse update(@RequestBody JsonNode patch) throws Exception {
        return new ProfileResponse(true, profileService.update(patch));
    }

    /** Shape expected by the admin form: {@code { success, profile }}. */
    public record ProfileResponse(boolean success, Profile profile) {
    }
}
