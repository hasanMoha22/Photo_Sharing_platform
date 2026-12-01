package com.trizenai.photosharing.controller;

import com.trizenai.photosharing.dto.common.ApiResponse;
import com.trizenai.photosharing.dto.gallery.GalleryAccessResponse;
import com.trizenai.photosharing.dto.gallery.GalleryInfoResponse;
import com.trizenai.photosharing.dto.gallery.PinVerifyRequest;
import com.trizenai.photosharing.dto.gallery.PublicGalleryPhotosResponse;
import com.trizenai.photosharing.exception.BadRequestException;
import com.trizenai.photosharing.service.PublicGalleryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * No authentication required — this is the customer-facing surface.
 * getPhotos() still requires a valid short-lived gallery-access token obtained from verify(),
 * which is enforced in the service layer, not via Spring Security's normal auth chain.
 */
@RestController
@RequestMapping("/api/public/galleries")
@RequiredArgsConstructor
@Tag(name = "Public Gallery (Customer)")
public class PublicGalleryController {

    private final PublicGalleryService publicGalleryService;

    @GetMapping("/{shareToken}")
    public ResponseEntity<ApiResponse<GalleryInfoResponse>> getInfo(@PathVariable String shareToken) {
        return ResponseEntity.ok(ApiResponse.success(publicGalleryService.getGalleryInfo(shareToken)));
    }

    @PostMapping("/{shareToken}/verify")
    public ResponseEntity<ApiResponse<GalleryAccessResponse>> verifyPin(@PathVariable String shareToken,
                                                                          @Valid @RequestBody PinVerifyRequest request) {
        return ResponseEntity.ok(ApiResponse.success("PIN verified", publicGalleryService.verifyPin(shareToken, request)));
    }

    @GetMapping("/{shareToken}/photos")
    public ResponseEntity<ApiResponse<PublicGalleryPhotosResponse>> getPhotos(@PathVariable String shareToken,
                                                                                @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BadRequestException("Missing gallery access token");
        }
        String token = authHeader.substring(7);
        return ResponseEntity.ok(ApiResponse.success(publicGalleryService.getPhotos(shareToken, token)));
    }
}
