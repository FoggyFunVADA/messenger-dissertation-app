package com.messenger.app.file.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "files")
public class FileMetadata {

    @Id
    private String id;

    @Indexed
    private String ownerUserId;

    @Indexed(unique = true)
    private String objectKey;

    private String originalFilename;
    private String contentType;
    private long size;
    private FilePurpose purpose;
    private String url;

    @CreatedDate
    private Instant createdAt;
}
