package com.trizenai.photosharing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Photo METADATA only. The actual image bytes live in a separate {@link PhotoImage}
 * row (same primary key, one-to-one) so that listing/paginating photos — which can
 * return dozens of rows per page — never pulls megabytes of binary data along with it.
 * The image itself is only loaded when someone hits the dedicated image-serving endpoint.
 */
@Entity
@Table(name = "photos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Photo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @Column(nullable = false, length = 300)
    private String filename;

    // Random, non-guessable identifier used to build this photo's public image URL.
    // Knowledge of the token is what grants viewing access — the same trade-off as
    // any "unlisted" link — so it is never derived from the sequential database id.
    @Column(name = "image_token", nullable = false, unique = true, length = 64)
    private String imageToken;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    @Builder.Default
    private Boolean selected = false;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
