package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.EventMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventMemberRepository extends JpaRepository<EventMember, Long> {
    boolean existsByEventIdAndUserId(Long eventId, Long userId);
    List<EventMember> findByEventId(Long eventId);
    List<EventMember> findByUserId(Long userId);
    Optional<EventMember> findByEventIdAndUserId(Long eventId, Long userId);
    long countByEventId(Long eventId);
    long countByUserId(Long userId);
}
