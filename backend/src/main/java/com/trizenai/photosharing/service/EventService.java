package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.common.PageResponse;
import com.trizenai.photosharing.dto.event.*;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.EventMember;
import com.trizenai.photosharing.entity.Gallery;
import com.trizenai.photosharing.entity.Photo;
import com.trizenai.photosharing.entity.Role;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.exception.BadRequestException;
import com.trizenai.photosharing.exception.ConflictException;
import com.trizenai.photosharing.exception.ForbiddenException;
import com.trizenai.photosharing.exception.ResourceNotFoundException;
import com.trizenai.photosharing.mapper.EventMapper;
import com.trizenai.photosharing.repository.EventMemberRepository;
import com.trizenai.photosharing.repository.EventRepository;
import com.trizenai.photosharing.repository.GalleryPhotoRepository;
import com.trizenai.photosharing.repository.GalleryRepository;
import com.trizenai.photosharing.repository.PhotoImageRepository;
import com.trizenai.photosharing.repository.PhotoRepository;
import com.trizenai.photosharing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EventService {

    private final EventRepository eventRepository;
    private final EventMemberRepository eventMemberRepository;
    private final UserRepository userRepository;
    private final GalleryPhotoRepository galleryPhotoRepository;
    private final PhotoRepository photoRepository;
    private final PhotoImageRepository photoImageRepository;
    private final GalleryRepository galleryRepository;

    // ---------- CRUD ----------

    public EventResponse createEvent(User admin, EventCreateRequest request) {
        Event event = Event.builder()
                .name(request.name())
                .description(request.description())
                .eventDate(request.eventDate())
                .location(request.location())
                .createdBy(admin)
                .build();
        event = eventRepository.save(event);
        return toResponse(event);
    }

    public PageResponse<EventResponse> listEvents(User admin, String search, Pageable pageable) {
        Page<Event> events = (search == null || search.isBlank())
                ? eventRepository.findByCreatedById(admin.getId(), pageable)
                : eventRepository.findByCreatedByIdAndNameContainingIgnoreCase(admin.getId(), search, pageable);
        return PageResponse.from(events.map(this::toResponse));
    }

    public EventResponse getEvent(Long eventId, User requester) {
        Event event = getEventOrThrow(eventId);
        verifyReadAccess(event, requester);
        return toResponse(event);
    }

    public EventResponse updateEvent(Long eventId, User admin, EventUpdateRequest request) {
        Event event = getEventOrThrow(eventId);
        verifyOwnership(event, admin);
        event.setName(request.name());
        event.setDescription(request.description());
        event.setEventDate(request.eventDate());
        event.setLocation(request.location());
        event = eventRepository.save(event);
        return toResponse(event);
    }

    public void deleteEvent(Long eventId, User admin) {
        Event event = getEventOrThrow(eventId);
        verifyOwnership(event, admin);

        List<Gallery> galleries = galleryRepository.findAllByEventId(eventId);
        galleries.forEach(gallery -> galleryPhotoRepository.deleteByGalleryId(gallery.getId()));

        List<Photo> photos = photoRepository.findAllByEventId(eventId);
        for (Photo photo : photos) {
            galleryPhotoRepository.deleteByPhotoId(photo.getId());
            photoImageRepository.deleteById(photo.getId());
        }

        photoRepository.deleteAll(photos);
        galleryRepository.deleteAll(galleries);
        eventMemberRepository.deleteAll(eventMemberRepository.findByEventId(eventId));
        eventRepository.delete(event);
    }

    // ---------- Team membership ----------

    public EventMemberResponse addMember(Long eventId, User admin, AddMemberRequest request) {
        Event event = getEventOrThrow(eventId);
        verifyOwnership(event, admin);

        User target = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("No user found with email " + request.email()));

        if (target.getRole() != Role.TEAM_MEMBER) {
            throw new BadRequestException("Only users with the TEAM_MEMBER role can be added to an event");
        }
        if (eventMemberRepository.existsByEventIdAndUserId(eventId, target.getId())) {
            throw new ConflictException("This user is already a member of the event");
        }

        EventMember member = EventMember.builder().event(event).user(target).build();
        member = eventMemberRepository.save(member);
        return EventMapper.toMemberResponse(member);
    }

    public void removeMember(Long eventId, User admin, Long userId) {
        Event event = getEventOrThrow(eventId);
        verifyOwnership(event, admin);
        EventMember member = eventMemberRepository.findByEventIdAndUserId(eventId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("This user is not a member of the event"));
        eventMemberRepository.delete(member);
    }

    public List<EventMemberResponse> listMembers(Long eventId, User requester) {
        Event event = getEventOrThrow(eventId);
        verifyReadAccess(event, requester);
        return eventMemberRepository.findByEventId(eventId).stream()
                .map(EventMapper::toMemberResponse)
                .toList();
    }

    public PageResponse<EventResponse> listAssignedEvents(User teamMember, Pageable pageable) {
        List<Long> eventIds = eventMemberRepository.findByUserId(teamMember.getId()).stream()
                .map(m -> m.getEvent().getId())
                .toList();
        List<EventResponse> responses = eventIds.stream()
                .map(this::getEventOrThrow)
                .map(this::toResponse)
                .toList();
        // Simple in-memory pagination since assigned-event lists are small per team member.
        int start = Math.min((int) pageable.getOffset(), responses.size());
        int end = Math.min(start + pageable.getPageSize(), responses.size());
        return new PageResponse<>(responses.subList(start, end), pageable.getPageNumber(), pageable.getPageSize(),
                responses.size(), (int) Math.ceil((double) responses.size() / pageable.getPageSize()));
    }

    // ---------- Access control helpers (shared with PhotoService / GalleryService) ----------

    public Event getEventOrThrow(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    public void verifyOwnership(Event event, User admin) {
        if (admin.getRole() != Role.ADMIN || !event.getCreatedBy().getId().equals(admin.getId())) {
            throw new ForbiddenException("You do not have permission to manage this event");
        }
    }

    /** Admin owner OR an assigned team member may read the event. */
    public void verifyReadAccess(Event event, User user) {
        boolean isOwner = user.getRole() == Role.ADMIN && event.getCreatedBy().getId().equals(user.getId());
        boolean isAssigned = eventMemberRepository.existsByEventIdAndUserId(event.getId(), user.getId());
        if (!isOwner && !isAssigned) {
            throw new ForbiddenException("You do not have access to this event");
        }
    }

    public void verifyAssigned(Event event, User teamMember) {
        if (!eventMemberRepository.existsByEventIdAndUserId(event.getId(), teamMember.getId())) {
            throw new ForbiddenException("You are not assigned to this event");
        }
    }

    private EventResponse toResponse(Event event) {
        long totalPhotos = photoRepository.countByEventId(event.getId());
        long selectedPhotos = photoRepository.countByEventIdAndSelectedTrue(event.getId());
        long totalMembers = eventMemberRepository.countByEventId(event.getId());
        boolean published = galleryRepository.findByEventId(event.getId())
                .map(g -> Boolean.TRUE.equals(g.getPublished()))
                .orElse(false);
        return EventMapper.toResponse(event, totalPhotos, selectedPhotos, totalMembers, published);
    }
}
