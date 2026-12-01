package com.trizenai.photosharing.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EventCreateRequest(
        @NotBlank(message = "Event name is required") @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @NotNull(message = "Event date is required") LocalDate eventDate,
        @Size(max = 300) String location
) {}
