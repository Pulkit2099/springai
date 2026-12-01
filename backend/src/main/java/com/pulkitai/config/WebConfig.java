package com.pulkitai.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC wiring for the API:
 *
 * <ul>
 *   <li><b>CORS</b> - the Next.js dev server runs on :3000, the API on :8080.</li>
 *   <li><b>Static persona images</b> - uploaded photos are stored on disk (not on the
 *       classpath, so they survive repackaging) and exposed at {@code /persona/**}.</li>
 * </ul>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);

    private final String profileFile;
    private final Path personaDir;
    private final String[] allowedOrigins;

    public WebConfig(AppProperties props, @Value("${app.persona-dir}") String personaDir) {
        this.profileFile = props.profileFile();
        this.personaDir = Path.of(personaDir);
        this.allowedOrigins = props.cors().origins();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        log.info("CORS allowed origins: {}", String.join(", ", allowedOrigins));
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        ensureDirectory(personaDir, "persona images");
        ensureDirectory(Path.of(profileFile).getParent(), "profile data");

        // file: URI keeps this working both from the IDE and from a packaged jar
        String location = personaDir.toAbsolutePath().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/persona/**").addResourceLocations(location);
        log.info("Serving persona images from {}", location);
    }

    private void ensureDirectory(Path dir, String what) {
        if (dir == null) {
            return;
        }
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            log.error("Could not create {} directory at {}", what, dir.toAbsolutePath(), e);
        }
    }
}
