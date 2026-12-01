package com.trizenai.photosharing.dto.photo;

import java.time.LocalDateTime;

public record PhotoResponse(
        Long id,
        Long eventId,
        String filename,
        String uploaderName,
        Long uploaderId,
        boolean selected,
        LocalDateTime createdAt,
        String url,
        Long fileSize,
        String contentType
) {}
