package com.trizenai.photosharing.controller;

import com.trizenai.photosharing.dto.common.ApiResponse;
import com.trizenai.photosharing.dto.photo.PhotoResponse;
import com.trizenai.photosharing.dto.photo.PhotoSelectionRequest;
import com.trizenai.photosharing.security.UserPrincipal;
import com.trizenai.photosharing.service.PhotoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Photos")
public class PhotoController {

    private final PhotoService photoService;

    @PostMapping(value = "/api/events/{eventId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<PhotoResponse>>> upload(@AuthenticationPrincipal UserPrincipal principal,
                                                                     @PathVariable Long eventId,
                                                                     @RequestParam("files") MultipartFile[] files) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Photos uploaded successfully", photoService.uploadPhotos(eventId, principal.getUser(), files)));
    }

    @PutMapping("/api/photos/{photoId}/selection")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PhotoResponse>> setSelection(@AuthenticationPrincipal UserPrincipal principal,
                                                                     @PathVariable Long photoId,
                                                                     @Valid @RequestBody PhotoSelectionRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Photo selection updated",
                photoService.setSelection(photoId, principal.getUser(), request.selected())));
    }

    @DeleteMapping("/api/photos/{photoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long photoId) {
        photoService.deletePhoto(photoId, principal.getUser());
        return ResponseEntity.ok(ApiResponse.success("Photo deleted successfully", null));
    }

    /**
     * Serves the raw image bytes straight out of PostgreSQL. Deliberately public
     * (no JWT) — same trade-off as any unlisted link: knowing the random token is
     * what grants viewing access, exactly like the URL this replaced. This is what
     * every {@code photo.url} in the app actually points to, so <img> tags work
     * with a plain src attribute everywhere (admin review grid, team uploads,
     * and the customer gallery) without needing to attach an Authorization header.
     */
    @GetMapping("/api/photos/image/{imageToken}")
    public ResponseEntity<byte[]> getImage(@PathVariable String imageToken) {
        PhotoService.PhotoImageContent content = photoService.getImageByToken(imageToken);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .body(content.data());
    }
}
