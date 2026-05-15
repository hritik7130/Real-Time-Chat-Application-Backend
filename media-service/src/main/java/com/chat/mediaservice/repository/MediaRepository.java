package com.chat.mediaservice.repository;

import com.chat.mediaservice.domain.Media;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MediaRepository extends JpaRepository<Media, UUID> {
    List<Media> findByRoomIdOrderByCreatedAtDesc(UUID roomId);
}
