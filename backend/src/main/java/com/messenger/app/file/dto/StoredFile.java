package com.messenger.app.file.dto;

import java.io.InputStream;

public record StoredFile(InputStream inputStream, String contentType, String filename, long size) {
}
