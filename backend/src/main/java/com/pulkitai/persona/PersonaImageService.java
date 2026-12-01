package com.pulkitai.persona;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;

import com.pulkitai.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;

/**
 * Stores the persona photo on disk and returns the URL the client should render.
 *
 * <p>Uploads are written outside the classpath so the file survives repackaging,
 * and {@link com.pulkitai.config.WebConfig} publishes the directory at
 * {@code /persona/**}.</p>
 */
@Service
public class PersonaImageService {

    private static final Logger log = LoggerFactory.getLogger(PersonaImageService.class);

    /** Extensions we are willing to write - never trust the client-supplied name. */
    private static final Map<String, String> ALLOWED_EXTENSIONS = Map.of(
            "jpg", "jpg",
            "jpeg", "jpg",
            "png", "png",
            "webp", "webp",
            "gif", "gif",
            "svg", "svg");

    private static final String BASE_NAME = "main";

    /** Bundled persona image used to seed a fresh (or ephemeral) filesystem. */
    private static final String[] DEFAULT_IMAGES = {"persona-default/main.jpg", "persona-default/main.svg"};

    private final Path personaDir;

    public PersonaImageService(AppProperties props) {
        this.personaDir = Path.of(props.personaDir());
    }

    /**
     * Seeds the persona directory from the classpath on startup when it is empty -
     * Render's free tier (and Docker images generally) ship a writable but empty
     * filesystem, so the avatar would otherwise 404 until the user uploads one.
     */
    @PostConstruct
    void seedDefaultsIfEmpty() {
        try {
            if (Files.isDirectory(personaDir)) {
                try (var existing = Files.list(personaDir)) {
                    if (existing.findAny().isPresent()) {
                        return;
                    }
                }
            }
            Files.createDirectories(personaDir);
            for (String location : DEFAULT_IMAGES) {
                ClassPathResource resource = new ClassPathResource(location);
                if (!resource.exists()) {
                    continue;
                }
                Path target = personaDir.resolve(resource.getFilename());
                try (InputStream in = resource.getInputStream()) {
                    Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            log.info("Seeded default persona images in {}", personaDir.toAbsolutePath());
        } catch (IOException e) {
            log.warn("Could not seed default persona images into {}", personaDir, e);
        }
    }

    /**
     * @return the public URL of the stored image, e.g. {@code /persona/main.png}
     */
    public String store(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No image file provided");
        }

        Files.createDirectories(personaDir);

        String extension = resolveExtension(file.getOriginalFilename());
        String publicPath = "/persona/" + BASE_NAME + "." + extension;

        // Remove any previous main.* so a jpg -> png switch does not leave a stale file
        try (var stream = Files.list(personaDir)) {
            stream.filter(p -> p.getFileName().toString().startsWith(BASE_NAME + "."))
                    .toList()
                    .forEach(this::deleteQuietly);
        }

        Path target = personaDir.resolve(BASE_NAME + "." + extension);
        try (var in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        log.info("Persona image stored at {}", target.toAbsolutePath());
        return publicPath;
    }

    private String resolveExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return "jpg";
        }
        String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.getOrDefault(ext, "jpg");
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete stale persona image {}", path);
        }
    }
}
