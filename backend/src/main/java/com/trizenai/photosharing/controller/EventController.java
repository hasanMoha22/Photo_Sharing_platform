package com.trizenai.photosharing.controller;

import com.trizenai.photosharing.dto.common.ApiResponse;
import com.trizenai.photosharing.dto.common.PageResponse;
import com.trizenai.photosharing.dto.event.*;
import com.trizenai.photosharing.dto.photo.PhotoResponse;
import com.trizenai.photosharing.security.UserPrincipal;
import com.trizenai.photosharing.service.EventService;
import com.trizenai.photosharing.service.PhotoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Events")
public class EventController {

    private final EventService eventService;
    private final PhotoService photoService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EventResponse>> create(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody EventCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Event created successfully", eventService.createEvent(principal.getUser(), request)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<EventResponse>>> list(@AuthenticationPrincipal UserPrincipal principal,
                                                                           @RequestParam(defaultValue = "0") int page,
                                                                           @RequestParam(defaultValue = "20") int size,
                                                                           @RequestParam(required = false) String search) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(eventService.listEvents(principal.getUser(), search, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(eventService.getEvent(id, principal.getUser())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EventResponse>> update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                               @Valid @RequestBody EventUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Event updated successfully", eventService.updateEvent(id, principal.getUser(), request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        eventService.deleteEvent(id, principal.getUser());
        return ResponseEntity.ok(ApiResponse.success("Event deleted successfully", null));
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EventMemberResponse>> addMember(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                        @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Team member added successfully", eventService.addMember(id, principal.getUser(), request)));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> removeMember(@AuthenticationPrincipal UserPrincipal principal,
                                                            @PathVariable Long id, @PathVariable Long userId) {
        eventService.removeMember(id, principal.getUser(), userId);
        return ResponseEntity.ok(ApiResponse.success("Team member removed successfully", null));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<ApiResponse<List<EventMemberResponse>>> listMembers(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(eventService.listMembers(id, principal.getUser())));
    }

    @GetMapping("/{id}/photos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<PhotoResponse>>> listPhotos(@AuthenticationPrincipal UserPrincipal principal,
                                                                                 @PathVariable Long id,
                                                                                 @RequestParam(required = false) Long uploaderId,
                                                                                 @RequestParam(required = false) Boolean selected,
                                                                                 @RequestParam(required = false) String filename,
                                                                                 @RequestParam(defaultValue = "0") int page,
                                                                                 @RequestParam(defaultValue = "24") int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(
                photoService.listEventPhotosForAdmin(id, principal.getUser(), uploaderId, selected, filename, pageable)));
    }
}
