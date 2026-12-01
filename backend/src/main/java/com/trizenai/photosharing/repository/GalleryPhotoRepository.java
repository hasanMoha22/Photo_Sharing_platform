package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.GalleryPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GalleryPhotoRepository extends JpaRepository<GalleryPhoto, Long> {
    List<GalleryPhoto> findByGalleryId(Long galleryId);
    boolean existsByGalleryIdAndPhotoId(Long galleryId, Long photoId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from GalleryPhoto gp where gp.gallery.id = :galleryId")
    void deleteByGalleryId(@Param("galleryId") Long galleryId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from GalleryPhoto gp where gp.photo.id = :photoId")
    void deleteByPhotoId(@Param("photoId") Long photoId);
}
