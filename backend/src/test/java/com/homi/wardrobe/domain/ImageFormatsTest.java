package com.homi.wardrobe.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.homi.wardrobe.domain.ImageFormats.Format;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** FR-WARD-02: the photo type is read from the file's bytes. */
class ImageFormatsTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
    static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P'};

    @Test
    void detectsTheThreeAllowedFormats() {
        assertThat(ImageFormats.detect(PNG)).contains(Format.PNG);
        assertThat(ImageFormats.detect(JPEG)).contains(Format.JPEG);
        assertThat(ImageFormats.detect(WEBP)).contains(Format.WEBP);
    }

    @Test
    void rejectsAnythingElse() {
        assertThat(ImageFormats.detect("GIF89a....".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(ImageFormats.detect("<svg></svg>".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(ImageFormats.detect(new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E'})).isEmpty();
        assertThat(ImageFormats.detect(new byte[] {(byte) 0xFF})).isEmpty();
        assertThat(ImageFormats.detect(new byte[0])).isEmpty();
    }
}
