package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
    Page<Event> findByCreatedById(Long adminId, Pageable pageable);
    Page<Event> findByCreatedByIdAndNameContainingIgnoreCase(Long adminId, String name, Pageable pageable);
}
