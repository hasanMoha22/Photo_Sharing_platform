package com.trizenai.photosharing.dto.event;

import java.time.LocalDateTime;

public record EventMemberResponse(
        Long id,
        Long userId,
        String name,
        String email,
        LocalDateTime assignedAt
) {}
