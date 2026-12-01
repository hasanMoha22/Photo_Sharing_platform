package com.trizenai.photosharing.dto.common;

public record DashboardStatsResponse(
        long totalEvents,
        long totalTeamMembers,
        long totalPhotos,
        long totalSelectedPhotos,
        long publishedGalleries
) {}
