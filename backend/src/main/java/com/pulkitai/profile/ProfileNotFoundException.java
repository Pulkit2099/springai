package com.pulkitai.profile;

import java.nio.file.Path;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Raised when {@code profile.json} cannot be read - mapped to a 404 by the advice. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ProfileNotFoundException extends RuntimeException {

    public ProfileNotFoundException(Path file) {
        super("Profile not found: " + file.toAbsolutePath());
    }

    public ProfileNotFoundException(Path file, Throwable cause) {
        super("Profile not found: " + file.toAbsolutePath(), cause);
    }
}
