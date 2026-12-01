package com.trizenai.photosharing.repository;

import com.trizenai.photosharing.entity.PhotoImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoImageRepository extends JpaRepository<PhotoImage, Long> {
    // findById(photoId) is all we need — PhotoImage shares its primary key with Photo.
}
