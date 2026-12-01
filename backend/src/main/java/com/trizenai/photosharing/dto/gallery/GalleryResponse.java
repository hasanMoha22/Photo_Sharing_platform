package com.trizenai.photosharing.dto.gallery;

public record GalleryResponse(
        Long galleryId,
        String shareToken,
        String galleryUrl,
        boolean published
) {}
