package com.pulkitai.profile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.pulkitai.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * File-backed profile store. There is deliberately no database: the persona
 * document lives in a single JSON file, exactly like the original Next.js build,
 * which keeps the backend stateless and easy to seed or version control.
 */
@Service
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    /** Bundled persona used to seed a fresh (or ephemeral) filesystem. */
    private static final String DEFAULT_PROFILE = "profile-default.json";

    private final Path file;
    private final ObjectMapper objectMapper;

    public ProfileService(AppProperties props, ObjectMapper objectMapper) {
        this.file = Path.of(props.profileFile());
        this.objectMapper = objectMapper;
    }

    /**
     * @throws ProfileNotFoundException when the file is missing or unreadable
     */
    public Profile get() {
        JsonNode node = read();
        return objectMapper.convertValue(node, Profile.class);
    }

    /**
     * Merges {@code patch} on top of whatever is already stored, then rewrites the file.
     * Only the keys actually present in the request are replaced, so a partial admin
     * payload can never wipe unrelated sections of the persona.
     */
    public Profile update(JsonNode patch) throws IOException {
        ObjectNode merged = objectMapper.createObjectNode();
        JsonNode existing = read();
        if (existing instanceof ObjectNode existingObject) {
            merged.setAll(existingObject);
        }
        if (patch instanceof ObjectNode patchObject) {
            merged.setAll(patchObject);
        }

        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(merged),
                StandardCharsets.UTF_8);
        log.info("Profile updated at {}", file.toAbsolutePath());
        return objectMapper.convertValue(merged, Profile.class);
    }

    /**
     * Reads the persona file, seeding it from the classpath the first time it is
     * missing. PaaS filesystems (Render free tier, Docker containers) start empty,
     * so without this the app would boot with no persona at all.
     */
    private JsonNode read() {
        try {
            if (!Files.exists(file)) {
                seedFromDefaults();
            }
            if (!Files.exists(file)) {
                throw new ProfileNotFoundException(file);
            }
            return objectMapper.readTree(Files.readString(file, StandardCharsets.UTF_8));
        } catch (ProfileNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Could not read profile file {}", file.toAbsolutePath(), e);
            throw new ProfileNotFoundException(file, e);
        }
    }

    /** Copies the bundled {@code profile-default.json} to the configured location. */
    private void seedFromDefaults() throws IOException {
        ClassPathResource resource = new ClassPathResource(DEFAULT_PROFILE);
        if (!resource.exists()) {
            return;
        }
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (InputStream in = resource.getInputStream()) {
            Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
        }
        log.info("Seeded default persona at {}", file.toAbsolutePath());
    }
}
