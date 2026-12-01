package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.Gallery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GalleryRepository extends JpaRepository<Gallery, Long> {
    Optional<Gallery> findByShareToken(String shareToken);
    Optional<Gallery> findByEventId(Long eventId);
    List<Gallery> findAllByEventId(Long eventId);
    long countByPublishedTrue();
}
