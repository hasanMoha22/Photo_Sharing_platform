package com.trizenai.photosharing.dto.photo;

import jakarta.validation.constraints.NotNull;

public record PhotoSelectionRequest(@NotNull(message = "selected is required") Boolean selected) {}
