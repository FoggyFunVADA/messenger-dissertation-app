package com.messenger.app.file.controller;

import com.messenger.app.file.dto.FileResponse;
import com.messenger.app.file.dto.StoredFile;
import com.messenger.app.file.model.FilePurpose;
import com.messenger.app.file.service.FileStorageService;
import com.messenger.app.file.support.ContentDispositionInline;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping(value = "/api/files/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "MESSAGE_ATTACHMENT") FilePurpose purpose) {
        return ResponseEntity.ok(fileStorageService.upload(user.getUsername(), file, purpose));
    }

    @GetMapping("/api/files/{fileId}")
    public ResponseEntity<byte[]> download(@PathVariable String fileId) {
        StoredFile file = fileStorageService.download(fileId);
        try (InputStream inputStream = file.inputStream()) {
            byte[] body = inputStream.readAllBytes();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(file.contentType()))
                    .contentLength(body.length)
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDispositionInline.safeInline(file.filename()))
                    .body(body);
        } catch (Exception e) {
            throw new com.messenger.app.common.exception.ResourceNotFoundException("File not found");
        }
    }
}
