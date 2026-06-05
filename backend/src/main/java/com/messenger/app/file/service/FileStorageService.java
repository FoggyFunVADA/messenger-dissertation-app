package com.messenger.app.file.service;

import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.file.dto.FileResponse;
import com.messenger.app.file.dto.StoredFile;
import com.messenger.app.file.model.FileMetadata;
import com.messenger.app.file.model.FilePurpose;
import com.messenger.app.file.repository.FileMetadataRepository;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/webp"
    );
    private static final Set<String> ALLOWED_DOCUMENT_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "text/plain",
            "text/csv"
    );

    private final MinioClient minioClient;
    private final FileMetadataRepository fileMetadataRepository;

    @Value("${app.storage.bucket}")
    private String bucket;

    @Value("${app.storage.max-file-size-bytes}")
    private long maxFileSizeBytes;

    public FileResponse upload(String ownerUserId, MultipartFile file, FilePurpose purpose) {
        validate(file);
        ensureBucket();

        String contentType = file.getContentType();
        String originalFilename = originalFilename(file.getOriginalFilename());
        String objectKey = ownerUserId + "/" + purpose.name().toLowerCase() + "/" + UUID.randomUUID() + "-" + cleanFilename(originalFilename);

        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .contentType(contentType)
                    .stream(file.getInputStream(), file.getSize(), -1L)
                    .build());
        } catch (Exception e) {
            log.error("File upload failed: {}", e.getMessage());
            throw new BadRequestException("File upload failed");
        }

        FileMetadata metadata = fileMetadataRepository.save(FileMetadata.builder()
                .ownerUserId(ownerUserId)
                .objectKey(objectKey)
                .originalFilename(originalFilename)
                .contentType(contentType)
                .size(file.getSize())
                .purpose(purpose)
                .url("/api/files/")
                .createdAt(Instant.now())
                .build());
        metadata.setUrl("/api/files/" + metadata.getId());
        metadata = fileMetadataRepository.save(metadata);

        return toResponse(metadata);
    }

    public StoredFile download(String fileId) {
        FileMetadata metadata = fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));

        try {
            return new StoredFile(
                    minioClient.getObject(GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(metadata.getObjectKey())
                            .build()),
                    metadata.getContentType(),
                    metadata.getOriginalFilename(),
                    metadata.getSize()
            );
        } catch (Exception e) {
            log.error("File download failed: {}", e.getMessage());
            throw new ResourceNotFoundException("File not found");
        }
    }

    public FileMetadata getMetadata(String fileId) {
        return fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("File is too large");
        }
        String contentType = file.getContentType();
        if (!ALLOWED_IMAGE_TYPES.contains(contentType) && !ALLOWED_DOCUMENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Unsupported file type");
        }
    }

    private void ensureBucket() {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e) {
            log.error("MinIO bucket check failed: {}", e.getMessage());
            throw new BadRequestException("File storage is unavailable");
        }
    }

    private String cleanFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "image";
        }
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String originalFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "file";
        }
        return filename;
    }

    private FileResponse toResponse(FileMetadata metadata) {
        return FileResponse.builder()
                .id(metadata.getId())
                .originalFilename(metadata.getOriginalFilename())
                .contentType(metadata.getContentType())
                .size(metadata.getSize())
                .purpose(metadata.getPurpose())
                .url(metadata.getUrl())
                .build();
    }
}
