package com.messenger.app.file.service;

import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.file.model.FileMetadata;
import com.messenger.app.file.model.FilePurpose;
import com.messenger.app.file.repository.FileMetadataRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @Mock
    private MinioClient minioClient;
    @Mock
    private FileMetadataRepository fileMetadataRepository;

    @InjectMocks
    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fileStorageService, "bucket", "messenger-files");
        ReflectionTestUtils.setField(fileStorageService, "maxFileSizeBytes", 1024L * 1024L);
    }

    @Test
    void upload_savesObjectAndMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                "image".getBytes()
        );

        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);
        when(fileMetadataRepository.save(any(FileMetadata.class))).thenAnswer(inv -> {
            FileMetadata metadata = inv.getArgument(0);
            if (metadata.getId() == null) {
                metadata.setId("file-1");
            }
            return metadata;
        });

        var response = fileStorageService.upload("user-1", file, FilePurpose.AVATAR);

        assertEquals("file-1", response.getId());
        assertEquals("/api/files/file-1", response.getUrl());
        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient).putObject(any(PutObjectArgs.class));
        verify(fileMetadataRepository, times(2)).save(any(FileMetadata.class));
    }

    @Test
    void upload_rejectsUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "program.exe",
                "application/x-msdownload",
                "binary".getBytes()
        );

        assertThrows(BadRequestException.class,
                () -> fileStorageService.upload("user-1", file, FilePurpose.MESSAGE_ATTACHMENT));
        verifyNoInteractions(minioClient, fileMetadataRepository);
    }
}
