package com.pulkitai.persona;

import java.io.IOException;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * {@code POST /api/profile/upload} - multipart image upload used by the admin form.
 */
@RestController
@RequestMapping("/api/profile/upload")
public class PersonaImageController {

    private final PersonaImageService personaImageService;

    public PersonaImageController(PersonaImageService personaImageService) {
        this.personaImageService = personaImageService;
    }

    @PostMapping
    public UploadResponse upload(@RequestParam(value = "image", required = false) MultipartFile image)
            throws IOException {
        return new UploadResponse(true, personaImageService.store(image));
    }

    /** Shape expected by the admin form: {@code { success, image }}. */
    public record UploadResponse(boolean success, String image) {
    }
}
