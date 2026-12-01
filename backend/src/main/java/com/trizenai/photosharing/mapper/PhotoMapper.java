package com.trizenai.photosharing.mapper;

import com.trizenai.photosharing.dto.photo.PhotoResponse;
import com.trizenai.photosharing.entity.Photo;

public class PhotoMapper {
    private PhotoMapper() {}

    /**
     * @param baseUrl the backend's own public base URL (e.g. https://api.example.com),
     *                used to build a direct link to the image-serving endpoint. This is
     *                the only "external" URL concept left now that storage is local —
     *                there's no cloud provider URL to pass through anymore.
     */
    public static PhotoResponse toResponse(Photo photo, String baseUrl) {
        return new PhotoResponse(
                photo.getId(),
                photo.getEvent().getId(),
                photo.getFilename(),
                photo.getUploadedBy().getName(),
                photo.getUploadedBy().getId(),
                Boolean.TRUE.equals(photo.getSelected()),
                photo.getCreatedAt(),
                baseUrl + "/api/photos/image/" + photo.getImageToken(),
                photo.getFileSize(),
                photo.getContentType()
        );
    }
}
