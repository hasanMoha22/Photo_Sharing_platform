package com.trizenai.photosharing.specification;

import com.trizenai.photosharing.entity.Photo;
import org.springframework.data.jpa.domain.Specification;

/**
 * Composable filters for the admin photo-review screen (GET /api/events/{id}/photos).
 * Kept separate from the repository so filtering logic doesn't bloat PhotoService.
 */
public class PhotoSpecification {

    private PhotoSpecification() {}

    public static Specification<Photo> hasEventId(Long eventId) {
        return (root, query, cb) -> cb.equal(root.get("event").get("id"), eventId);
    }

    public static Specification<Photo> hasUploader(Long uploaderId) {
        return (root, query, cb) -> uploaderId == null ? null : cb.equal(root.get("uploadedBy").get("id"), uploaderId);
    }

    public static Specification<Photo> isSelected(Boolean selected) {
        return (root, query, cb) -> selected == null ? null : cb.equal(root.get("selected"), selected);
    }

    public static Specification<Photo> filenameContains(String filename) {
        return (root, query, cb) -> (filename == null || filename.isBlank())
                ? null
                : cb.like(cb.lower(root.get("filename")), "%" + filename.toLowerCase() + "%");
    }
}
