package com.chat.mediaservice.service.impl;

import com.chat.mediaservice.domain.Media;
import com.chat.mediaservice.dto.MediaDtos.MediaResponse;
import com.chat.mediaservice.exception.ApiException;
import com.chat.mediaservice.repository.MediaRepository;
import com.chat.mediaservice.service.MediaService;
import lombok.RequiredArgsConstructor;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MediaServiceImpl implements MediaService {
    private static final long MAX_SIZE = 25L * 1024 * 1024;
    private static final Set<String> ALLOWED = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "video/mp4", "video/mpeg", "video/quicktime", "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/msword", "text/plain",
            "application/zip"
    );
    private final MediaRepository mediaRepository;
    private final S3Client s3Client;

    @Value("${app.s3.bucket}") private String bucket;
    @Value("${app.s3.public-base-url}") private String publicBaseUrl;

    @Override
    public MediaResponse upload(UUID roomId, MultipartFile file) {
        validate(file);
        UUID actualRoomId = (roomId != null) ? roomId : UUID.fromString("00000000-0000-0000-0000-000000000000");
        String key = "media/" + actualRoomId + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();
        put(key, file);

        String thumbnailUrl = null;
        if (file.getContentType() != null && file.getContentType().startsWith("image/")) {
            String thumbKey = "media/" + actualRoomId + "/thumbnails/" + UUID.randomUUID() + "-thumb.jpg";
            putThumbnail(thumbKey, file);
            thumbnailUrl = buildUrl(thumbKey);
        }
        Media media = new Media();
        media.setRoomId(actualRoomId);
        media.setFileName(file.getOriginalFilename());
        media.setContentType(file.getContentType());
        media.setSizeBytes(file.getSize());
        media.setMediaUrl(buildUrl(key));
        media.setThumbnailUrl(thumbnailUrl);
        return toResponse(mediaRepository.save(media));
    }

    @Override
    public MediaResponse get(UUID mediaId) {
        return toResponse(mediaRepository.findById(mediaId).orElseThrow(() -> new ApiException("Media not found")));
    }

    @Override
    public List<MediaResponse> byRoom(UUID roomId) {
        return mediaRepository.findByRoomIdOrderByCreatedAtDesc(roomId).stream().map(this::toResponse).toList();
    }

    private void validate(MultipartFile file) {
        if (file.isEmpty()) throw new ApiException("File cannot be empty");
        if (file.getSize() > MAX_SIZE) throw new ApiException("File exceeds 25MB limit");
        if (file.getContentType() == null || !ALLOWED.contains(file.getContentType())) {
            throw new ApiException("Unsupported file type");
        }
    }
    private void put(String key, MultipartFile file) {
        try {
            s3Client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(file.getContentType()).acl(ObjectCannedACL.PUBLIC_READ).build(),
                    RequestBody.fromBytes(file.getBytes()));
        } catch (IOException ex) {
            throw new ApiException("Failed to upload file");
        }
    }
    private void putThumbnail(String key, MultipartFile file) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Thumbnails.of(file.getInputStream()).size(240, 240).outputFormat("jpg").toOutputStream(out);
            s3Client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType("image/jpeg").acl(ObjectCannedACL.PUBLIC_READ).build(),
                    RequestBody.fromBytes(out.toByteArray()));
        } catch (IOException ex) {
            throw new ApiException("Failed to generate thumbnail");
        }
    }
    private String buildUrl(String key) { return publicBaseUrl + "/" + bucket + "/" + key; }
    private MediaResponse toResponse(Media media) {
        return new MediaResponse(media.getMediaId(), media.getRoomId(), media.getFileName(), media.getContentType(), media.getSizeBytes(),
                media.getMediaUrl(), media.getThumbnailUrl(), media.getCreatedAt());
    }
}
