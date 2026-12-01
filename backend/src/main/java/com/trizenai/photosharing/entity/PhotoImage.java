package com.trizenai.photosharing.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * The actual image bytes for a {@link Photo}, stored directly in PostgreSQL as
 * bytea — no cloud storage, no object storage provider, nothing outside this
 * database. Shares its primary key with the owning Photo (classic one-to-one
 * "detail table" pattern) so that normal photo listing/pagination queries never
 * touch this table at all; only the dedicated image-serving endpoint does.
 */
@Entity
@Table(name = "photo_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PhotoImage {

    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "id")
    private Photo photo;

    @Column(name = "data", nullable = false, columnDefinition = "bytea")
    private byte[] data;
}
