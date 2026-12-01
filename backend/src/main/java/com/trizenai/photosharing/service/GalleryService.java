package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.gallery.GalleryCreateRequest;
import com.trizenai.photosharing.dto.gallery.GalleryResponse;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.Gallery;
import com.trizenai.photosharing.entity.GalleryPhoto;
import com.trizenai.photosharing.entity.Photo;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.exception.BadRequestException;
import com.trizenai.photosharing.exception.ConflictException;
import com.trizenai.photosharing.exception.ResourceNotFoundException;
import com.trizenai.photosharing.repository.GalleryPhotoRepository;
import com.trizenai.photosharing.repository.GalleryRepository;
import com.trizenai.photosharing.repository.PhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GalleryService {

    private final GalleryRepository galleryRepository;
    private final GalleryPhotoRepository galleryPhotoRepository;
    private final PhotoRepository photoRepository;
    private final EventService eventService;
    private final PasswordEncoder passwordEncoder;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional
    public GalleryResponse createGallery(Long eventId, User admin, GalleryCreateRequest request) {
        Event event = eventService.getEventOrThrow(eventId);
        eventService.verifyOwnership(event, admin);

        if (galleryRepository.findByEventId(eventId).isPresent()) {
            throw new ConflictException("A gallery already exists for this event");
        }

        Gallery gallery = Gallery.builder()
                .event(event)
                .shareToken(generateShareToken())
                .pinHash(passwordEncoder.encode(request.pin())) // never store the raw PIN
                .published(false)
                .build();
        gallery = galleryRepository.save(gallery);

        // Snapshot whatever is currently selected; publish() re-syncs this before going live.
        List<Photo> selected = photoRepository.findByEventIdAndSelectedTrue(eventId);
        for (Photo photo : selected) {
            if (!galleryPhotoRepository.existsByGalleryIdAndPhotoId(gallery.getId(), photo.getId())) {
                galleryPhotoRepository.save(GalleryPhoto.builder().gallery(gallery).photo(photo).build());
            }
        }

        return toResponse(gallery);
    }

    @Transactional
    public GalleryResponse publishGallery(Long galleryId, User admin) {        Gallery gallery = galleryRepository.findById(galleryId)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery not found"));
        Event event = gallery.getEvent();
        eventService.verifyOwnership(event, admin);

        // Re-sync selected photos in case selection changed after gallery creation.
        galleryPhotoRepository.deleteByGalleryId(gallery.getId());
        galleryPhotoRepository.flush();

        List<Photo> selected = photoRepository.findByEventIdAndSelectedTrue(event.getId());
        if (selected.isEmpty()) {
            throw new BadRequestException("Cannot publish a gallery with no selected photos");
        }
        for (Photo photo : selected) {
            if (!galleryPhotoRepository.existsByGalleryIdAndPhotoId(gallery.getId(), photo.getId())) {
                galleryPhotoRepository.save(GalleryPhoto.builder().gallery(gallery).photo(photo).build());
            }
        }

        gallery.setPublished(true);
        gallery.setPublishedAt(LocalDateTime.now());
        gallery = galleryRepository.save(gallery);

        return toResponse(gallery);
    }

    public GalleryResponse getGalleryForEvent(Long eventId, User admin) {
        Event event = eventService.getEventOrThrow(eventId);
        eventService.verifyOwnership(event, admin);
        Gallery gallery = galleryRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("No gallery exists yet for this event"));
        return toResponse(gallery);
    }

    /** Cryptographically random, URL-safe, non-sequential public identifier. */
    private String generateShareToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private GalleryResponse toResponse(Gallery gallery) {
        return new GalleryResponse(
                gallery.getId(),
                gallery.getShareToken(),
                "/gallery/" + gallery.getShareToken(),
                Boolean.TRUE.equals(gallery.getPublished())
        );
    }
}
