package com.chat.mediaservice.service;

import com.chat.mediaservice.dto.MediaDtos.MediaResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MediaService {
    MediaResponse upload(UUID roomId, MultipartFile file);
    MediaResponse get(UUID mediaId);
    List<MediaResponse> byRoom(UUID roomId);
}
