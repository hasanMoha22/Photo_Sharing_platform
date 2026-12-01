package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.Photo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface PhotoRepository extends JpaRepository<Photo, Long>, JpaSpecificationExecutor<Photo> {
    List<Photo> findAllByEventId(Long eventId);
    Page<Photo> findByEventId(Long eventId, Pageable pageable);
    Page<Photo> findByEventIdAndUploadedById(Long eventId, Long userId, Pageable pageable);
    List<Photo> findByEventIdAndSelectedTrue(Long eventId);
    long countByEventId(Long eventId);
    long countByEventIdAndSelectedTrue(Long eventId);
    long countByUploadedById(Long userId);
    Optional<Photo> findByImageToken(String imageToken);
}
