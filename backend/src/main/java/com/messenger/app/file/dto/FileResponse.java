package com.messenger.app.file.dto;

import com.messenger.app.file.model.FilePurpose;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileResponse {
    private String id;
    private String originalFilename;
    private String contentType;
    private long size;
    private FilePurpose purpose;
    private String url;
}
