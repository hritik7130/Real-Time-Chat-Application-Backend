package com.chat.mediaservice.dto;

import java.time.Instant;
import java.util.UUID;

public class MediaDtos {
    public record MediaResponse(UUID mediaId, UUID roomId, String fileName, String contentType, Long sizeBytes,
                                String mediaUrl, String thumbnailUrl, Instant createdAt) {}
}
