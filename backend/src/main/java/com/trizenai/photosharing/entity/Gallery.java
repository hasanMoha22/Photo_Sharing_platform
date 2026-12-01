package com.trizenai.photosharing.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "galleries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Gallery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    // Securely generated random public identifier — never a sequential ID.
    @Column(name = "share_token", nullable = false, unique = true, length = 64)
    private String shareToken;

    // BCrypt hash of the PIN — never store the PIN in plain text.
    @Column(name = "pin_hash", nullable = false)
    private String pinHash;

    @Column(nullable = false)
    @Builder.Default
    private Boolean published = false;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Optional expiry — null means it never expires.
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
}
