package com.trizenai.photosharing.service;

import com.trizenai.photosharing.dto.common.DashboardStatsResponse;
import com.trizenai.photosharing.entity.Event;
import com.trizenai.photosharing.entity.User;
import com.trizenai.photosharing.repository.EventMemberRepository;
import com.trizenai.photosharing.repository.EventRepository;
import com.trizenai.photosharing.repository.GalleryRepository;
import com.trizenai.photosharing.repository.PhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EventRepository eventRepository;
    private final EventMemberRepository eventMemberRepository;
    private final PhotoRepository photoRepository;
    private final GalleryRepository galleryRepository;

    public DashboardStatsResponse getStatsForAdmin(User admin) {
        List<Event> events = eventRepository.findByCreatedById(admin.getId(), Pageable.unpaged()).getContent();

        long totalPhotos = 0;
        long totalSelected = 0;
        long publishedGalleries = 0;
        Set<Long> distinctTeamMembers = new HashSet<>();

        for (Event event : events) {
            totalPhotos += photoRepository.countByEventId(event.getId());
            totalSelected += photoRepository.countByEventIdAndSelectedTrue(event.getId());
            if (galleryRepository.findByEventId(event.getId()).map(g -> Boolean.TRUE.equals(g.getPublished())).orElse(false)) {
                publishedGalleries++;
            }
            eventMemberRepository.findByEventId(event.getId()).forEach(m -> distinctTeamMembers.add(m.getUser().getId()));
        }

        return new DashboardStatsResponse(events.size(), distinctTeamMembers.size(), totalPhotos, totalSelected, publishedGalleries);
    }
}
