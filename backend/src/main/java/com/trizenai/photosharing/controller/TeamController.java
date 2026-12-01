package com.trizenai.photosharing.controller;

import com.trizenai.photosharing.dto.common.ApiResponse;
import com.trizenai.photosharing.dto.common.PageResponse;
import com.trizenai.photosharing.dto.event.EventResponse;
import com.trizenai.photosharing.dto.photo.PhotoResponse;
import com.trizenai.photosharing.security.UserPrincipal;
import com.trizenai.photosharing.service.EventService;
import com.trizenai.photosharing.service.PhotoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Team Member")
public class TeamController {

    private final EventService eventService;
    private final PhotoService photoService;

    @GetMapping("/api/team/events")
    @PreAuthorize("hasRole('TEAM_MEMBER')")
    public ResponseEntity<ApiResponse<PageResponse<EventResponse>>> myEvents(@AuthenticationPrincipal UserPrincipal principal,
                                                                               @RequestParam(defaultValue = "0") int page,
                                                                               @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return ResponseEntity.ok(ApiResponse.success(eventService.listAssignedEvents(principal.getUser(), pageable)));
    }

    @GetMapping("/api/events/{eventId}/my-photos")
    @PreAuthorize("hasRole('TEAM_MEMBER')")
    public ResponseEntity<ApiResponse<PageResponse<PhotoResponse>>> myPhotos(@AuthenticationPrincipal UserPrincipal principal,
                                                                               @PathVariable Long eventId,
                                                                               @RequestParam(defaultValue = "0") int page,
                                                                               @RequestParam(defaultValue = "24") int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(photoService.myPhotos(eventId, principal.getUser(), pageable)));
    }
}
