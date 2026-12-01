package com.trizenai.photosharing.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "gallery_photos",
        uniqueConstraints = @UniqueConstraint(columnNames = {"gallery_id", "photo_id"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gallery_id", nullable = false)
    private Gallery gallery;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "photo_id", nullable = false)
    private Photo photo;
}
