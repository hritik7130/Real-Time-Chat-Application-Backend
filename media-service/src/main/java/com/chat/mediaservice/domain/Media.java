package com.chat.mediaservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "media")
public class Media {
    @Id
    private UUID mediaId;
    @Column(nullable = false)
    private UUID roomId;
    @Column(nullable = false, length = 250)
    private String fileName;
    @Column(nullable = false, length = 100)
    private String contentType;
    @Column(nullable = false)
    private Long sizeBytes;
    @Column(nullable = false, length = 500)
    private String mediaUrl;
    @Column(length = 500)
    private String thumbnailUrl;
    @Column(nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (mediaId == null) mediaId = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
