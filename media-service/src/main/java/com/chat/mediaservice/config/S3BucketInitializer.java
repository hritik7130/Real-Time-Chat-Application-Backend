package com.chat.mediaservice.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class S3BucketInitializer {
    private final S3Client s3Client;
    @Value("${app.s3.bucket}") private String bucket;

    @PostConstruct
    public void init() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            log.info("Bucket {} already exists", bucket);
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                log.info("Creating bucket {}", bucket);
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } else {
                log.error("Failed to check/create bucket", e);
            }
        }
    }
}
