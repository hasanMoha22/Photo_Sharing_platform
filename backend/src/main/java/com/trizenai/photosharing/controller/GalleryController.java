package com.trizenai.photosharing.controller;

import com.trizenai.photosharing.dto.common.ApiResponse;
import com.trizenai.photosharing.dto.gallery.GalleryCreateRequest;
import com.trizenai.photosharing.dto.gallery.GalleryResponse;
import com.trizenai.photosharing.security.UserPrincipal;
import com.trizenai.photosharing.service.GalleryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Gallery (Admin)")
public class GalleryController {

    private final GalleryService galleryService;

    @PostMapping("/api/events/{eventId}/gallery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GalleryResponse>> create(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @PathVariable Long eventId,
                                                                 @Valid @RequestBody GalleryCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Gallery created successfully", galleryService.createGallery(eventId, principal.getUser(), request)));
    }

    @PostMapping("/api/galleries/{galleryId}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GalleryResponse>> publish(@AuthenticationPrincipal UserPrincipal principal,
                                                                  @PathVariable Long galleryId) {
        return ResponseEntity.ok(ApiResponse.success("Gallery published successfully", galleryService.publishGallery(galleryId, principal.getUser())));
    }

    @GetMapping("/api/events/{eventId}/gallery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GalleryResponse>> getForEvent(@AuthenticationPrincipal UserPrincipal principal,
                                                                      @PathVariable Long eventId) {
        return ResponseEntity.ok(ApiResponse.success(galleryService.getGalleryForEvent(eventId, principal.getUser())));
    }
}
