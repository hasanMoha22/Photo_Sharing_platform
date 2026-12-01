package com.trizenai.photosharing.dto.event;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String name,
        String description,
        LocalDate eventDate,
        String location,
        String createdByName,
        Long createdById,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long totalPhotos,
        long selectedPhotos,
        long totalMembers,
        boolean galleryPublished
) {}
