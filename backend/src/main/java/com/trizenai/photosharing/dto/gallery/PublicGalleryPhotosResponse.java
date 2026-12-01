package com.trizenai.photosharing.dto.gallery;

import com.trizenai.photosharing.dto.photo.PhotoResponse;

import java.util.List;

public record PublicGalleryPhotosResponse(String eventName, List<PhotoResponse> photos) {}
