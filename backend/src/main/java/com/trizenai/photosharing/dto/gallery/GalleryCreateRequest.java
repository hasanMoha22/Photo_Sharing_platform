package com.trizenai.photosharing.dto.gallery;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record GalleryCreateRequest(
        @NotBlank(message = "PIN is required")
        @Pattern(regexp = "^[0-9]{4,8}$", message = "PIN must be 4-8 digits")
        String pin
) {}
