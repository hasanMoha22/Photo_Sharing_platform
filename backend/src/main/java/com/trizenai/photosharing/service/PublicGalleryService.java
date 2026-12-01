package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.gallery.GalleryAccessResponse;
import com.trizenai.photosharing.dto.gallery.GalleryInfoResponse;
import com.trizenai.photosharing.dto.gallery.PinVerifyRequest;
import com.trizenai.photosharing.dto.gallery.PublicGalleryPhotosResponse;
import com.trizenai.photosharing.entity.Gallery;
import com.trizenai.photosharing.exception.ForbiddenException;
import com.trizenai.photosharing.exception.ResourceNotFoundException;
import com.trizenai.photosharing.mapper.PhotoMapper;
import com.trizenai.photosharing.repository.GalleryPhotoRepository;
import com.trizenai.photosharing.repository.GalleryRepository;
import com.trizenai.photosharing.security.JwtService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Everything a customer (no account) can do: look up gallery basics by shareToken,
 * verify the PIN, and — only with a valid short-lived access token — view photos.
 * No endpoint here ever returns the PIN hash or unpublished/unselected photos.
 */
@Service
@RequiredArgsConstructor
public class PublicGalleryService {

    private final GalleryRepository galleryRepository;
    private final GalleryPhotoRepository galleryPhotoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.base-url}")
    private String baseUrl;

    public GalleryInfoResponse getGalleryInfo(String shareToken) {
        Gallery gallery = findPublishedGalleryOrNotFound(shareToken);
        return new GalleryInfoResponse(gallery.getEvent().getName(), true);
    }

    public GalleryAccessResponse verifyPin(String shareToken, PinVerifyRequest request) {
        Gallery gallery = findPublishedGalleryOrNotFound(shareToken);

        if (gallery.getExpiresAt() != null && gallery.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ForbiddenException("This gallery link has expired");
        }
        if (!passwordEncoder.matches(request.pin(), gallery.getPinHash())) {
            throw new ForbiddenException("Incorrect PIN");
        }

        String accessToken = jwtService.generateGalleryAccessToken(gallery.getId());
        return new GalleryAccessResponse(accessToken);
    }

    public PublicGalleryPhotosResponse getPhotos(String shareToken, String accessToken) {
        Gallery gallery = findPublishedGalleryOrNotFound(shareToken);

        Claims claims = jwtService.extractGalleryAccessClaims(accessToken); // throws JwtException if invalid/expired/wrong type
        long galleryIdFromToken = ((Number) claims.get("gid")).longValue();
        if (galleryIdFromToken != gallery.getId()) {
            throw new ForbiddenException("This access token is not valid for this gallery");
        }

        var photos = galleryPhotoRepository.findByGalleryId(gallery.getId()).stream()
                .map(gp -> PhotoMapper.toResponse(gp.getPhoto(), baseUrl))
                .toList();

        return new PublicGalleryPhotosResponse(gallery.getEvent().getName(), photos);
    }

    /** Unpublished galleries are treated as not found so their existence isn't leaked. */
    private Gallery findPublishedGalleryOrNotFound(String shareToken) {
        Gallery gallery = galleryRepository.findByShareToken(shareToken)
                .orElseThrow(() -> new ResourceNotFoundException("Gallery not found"));
        if (!Boolean.TRUE.equals(gallery.getPublished())) {
            throw new ResourceNotFoundException("Gallery not found");
        }
        return gallery;
    }
}
