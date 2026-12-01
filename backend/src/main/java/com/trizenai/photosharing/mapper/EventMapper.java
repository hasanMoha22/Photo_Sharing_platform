package com.trizenai.photosharing.mapper;

import com.trizenai.photosharing.dto.event.EventMemberResponse;
import com.trizenai.photosharing.dto.event.EventResponse;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.EventMember;

public class EventMapper {
    private EventMapper() {}

    public static EventResponse toResponse(Event event, long totalPhotos, long selectedPhotos,
                                            long totalMembers, boolean galleryPublished) {
        return new EventResponse(
                event.getId(),
                event.getName(),
                event.getDescription(),
                event.getEventDate(),
                event.getLocation(),
                event.getCreatedBy().getName(),
                event.getCreatedBy().getId(),
                event.getCreatedAt(),
                event.getUpdatedAt(),
                totalPhotos,
                selectedPhotos,
                totalMembers,
                galleryPublished
        );
    }

    public static EventMemberResponse toMemberResponse(EventMember member) {
        return new EventMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                member.getAssignedAt()
        );
    }
}
