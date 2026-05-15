package com.chat.mediaservice.controller;

import com.chat.mediaservice.dto.MediaDtos.MediaResponse;
import com.chat.mediaservice.service.MediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/media")
@RequiredArgsConstructor
public class MediaController {
    private final MediaService mediaService;

    @PostMapping("/upload")
    public ResponseEntity<MediaResponse> upload(
            @RequestParam(required = false) UUID roomId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(mediaService.upload(roomId, file));
    }
    @GetMapping("/{id}")
    public ResponseEntity<MediaResponse> get(@PathVariable UUID id) { return ResponseEntity.ok(mediaService.get(id)); }
    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<MediaResponse>> byRoom(@PathVariable UUID roomId) { return ResponseEntity.ok(mediaService.byRoom(roomId)); }
}
