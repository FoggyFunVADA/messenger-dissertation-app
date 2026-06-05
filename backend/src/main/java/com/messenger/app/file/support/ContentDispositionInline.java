package com.messenger.app.file.support;

/**
 * Tomcat only accepts ISO-8859-1 in Content-Disposition; never put the original Unicode name in the header.
 */
public final class ContentDispositionInline {

    private ContentDispositionInline() {
    }

    /**
     * Safe inline disposition: ASCII filename derived from extension only (e.g. {@code file.webp}).
     */
    public static String safeInline(String filename) {
        if (filename == null || filename.isBlank()) {
            return "inline";
        }
        return "inline; filename=\"" + asciiFallback(filename) + "\"";
    }

    static String asciiFallback(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot > 0 && dot < filename.length() - 1) {
            String ext = filename.substring(dot).replaceAll("[^a-zA-Z0-9.]", "");
            if (!ext.isEmpty() && !ext.equals(".")) {
                return "file" + ext;
            }
        }
        return "file.bin";
    }
}
