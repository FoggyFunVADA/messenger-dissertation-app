package com.messenger.app.file.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentDispositionInlineTest {

    @Test
    void safeInline_neverIncludesOriginalUnicodeName() {
        String header = ContentDispositionInline.safeInline("шифр.webp");

        assertEquals("inline; filename=\"file.webp\"", header);
        assertFalse(header.contains("шифр"));
        assertFalse(header.contains("filename*="));
    }

    @Test
    void safeInline_mojibakeNameUsesAsciiFallbackOnly() {
        String header = ContentDispositionInline.safeInline("¤Ёшфр.webp");

        assertEquals("inline; filename=\"file.webp\"", header);
        assertTrue(header.chars().allMatch(c -> c <= 127));
    }

    @Test
    void safeInline_keepsSimpleAsciiName() {
        assertEquals("inline; filename=\"file.webp\"", ContentDispositionInline.safeInline("photo.webp"));
    }

    @Test
    void safeInline_blankReturnsInlineOnly() {
        assertEquals("inline", ContentDispositionInline.safeInline("  "));
    }
}
