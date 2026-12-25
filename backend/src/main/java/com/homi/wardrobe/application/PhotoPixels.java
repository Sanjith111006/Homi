package com.homi.wardrobe.application;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Decodes photos small. The JDK reads JPG and PNG; a WEBP gives an empty result. */
final class PhotoPixels {

    /** A tiny file can claim a huge picture; larger ones are not decoded. */
    private static final long MAX_PIXELS = 60_000_000;
    private static final Logger log = LoggerFactory.getLogger(PhotoPixels.class);

    private PhotoPixels() {
    }

    /** The photo on white, at most {@code maxSide} pixels long, without its metadata. */
    static Optional<BufferedImage> decode(byte[] photo, int maxSide) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(photo))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return Optional.empty();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    return Optional.empty();
                }
                ImageReadParam skipping = reader.getDefaultReadParam();
                // Read about twice the needed size at most, so a large photo needs little memory.
                int step = Math.max(1, Math.max(width, height) / (maxSide * 2));
                skipping.setSourceSubsampling(step, step, 0, 0);
                return Optional.of(shrink(reader.read(0, skipping), maxSide));
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            log.info("A clothing photo could not be decoded: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    static byte[] toJpeg(BufferedImage image) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "jpg", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static BufferedImage shrink(BufferedImage source, int maxSide) {
        double scale = Math.min(1, (double) maxSide / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage small = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = small.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, width, height, Color.WHITE, null);
        } finally {
            graphics.dispose();
        }
        return small;
    }
}
