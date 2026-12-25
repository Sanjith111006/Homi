package com.homi.wardrobe.application;

import com.homi.wardrobe.domain.ImageFormats.Format;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Cloudinary adapter (D5, ADR 0011) over its signed REST upload API, without the SDK (AGENTS.md:
 * no new dependencies). Configured by {@code CLOUDINARY_URL}
 * ({@code cloudinary://<api_key>:<api_secret>@<cloud_name>}); the secret is only used to sign and
 * is never logged.
 *
 * <ul>
 *   <li>Photos go to {@code homi/<householdId>/wardrobe} or {@code /recipes}, limited to 1600 px on upload.</li>
 *   <li>Delivery: 800 px for the item screen, 300 px for thumbnails, automatic format and quality.</li>
 *   <li>Upload: 15 s timeout, 1 retry. Delete: 5 s timeout, 2 retries.</li>
 *   <li>After 5 failures in a row, calls are skipped for 60 s (PRD INT-02).</li>
 * </ul>
 */
class CloudinaryImageStorage implements ImageStorage {

    static final int FAILURES_BEFORE_OPEN = 5;
    static final Duration OPEN_FOR = Duration.ofSeconds(60);
    private static final String API = "https://api.cloudinary.com/v1_1/";
    private static final String UPLOAD_TRANSFORMATION = "c_limit,w_1600,h_1600";
    private static final String DISPLAY_TRANSFORMATION = "c_limit,w_800,f_auto,q_auto";
    private static final String THUMBNAIL_TRANSFORMATION = "c_limit,w_300,f_auto,q_auto";
    private static final Logger log = LoggerFactory.getLogger(CloudinaryImageStorage.class);

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final RestClient uploadClient;
    private final RestClient deleteClient;
    private final Clock clock;

    private int consecutiveFailures;
    private Instant openUntil = Instant.MIN;

    CloudinaryImageStorage(String cloudinaryUrl, Clock clock) {
        URI uri = URI.create(cloudinaryUrl.trim());
        if (!"cloudinary".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() == null
                || !uri.getRawUserInfo().contains(":")) {
            throw new IllegalStateException(
                    "CLOUDINARY_URL must look like cloudinary://<api_key>:<api_secret>@<cloud_name>");
        }
        String[] credentials = uri.getRawUserInfo().split(":", 2);
        this.cloudName = uri.getHost();
        this.apiKey = URLDecoder.decode(credentials[0], StandardCharsets.UTF_8);
        this.apiSecret = URLDecoder.decode(credentials[1], StandardCharsets.UTF_8);
        this.uploadClient = client(Duration.ofSeconds(15));
        this.deleteClient = client(Duration.ofSeconds(5));
        this.clock = clock;
    }

    private static RestClient client(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(API).requestFactory(factory).build();
    }

    @Override
    public StoredImage upload(Folder folder, UUID householdId, UUID itemId, byte[] bytes, Format format) {
        SortedMap<String, String> signed = new TreeMap<>();
        signed.put("folder", "homi/" + householdId + "/" + folder.name().toLowerCase(Locale.ROOT));
        // A new public ID per upload, so a replaced photo is never served from a cache.
        signed.put("public_id", itemId + "-" + UUID.randomUUID().toString().substring(0, 8));
        signed.put("timestamp", Long.toString(clock.instant().getEpochSecond()));
        signed.put("transformation", UPLOAD_TRANSFORMATION);

        MultiValueMap<String, Object> body = form(signed);
        body.add("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return itemId + "." + format.extension();
            }
        });
        Map<String, Object> response = call(2, "upload", () -> uploadClient.post()
                .uri(cloudName + "/image/upload")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {
                }));
        Object publicId = response == null ? null : response.get("public_id");
        if (!(publicId instanceof String id) || id.isBlank()) {
            throw new ImageStorageException("Cloudinary returned no public_id", null);
        }
        return new StoredImage(id, deliveryUrl(DISPLAY_TRANSFORMATION, id));
    }

    @Override
    public void delete(String publicId) {
        SortedMap<String, String> signed = new TreeMap<>();
        signed.put("public_id", publicId);
        signed.put("timestamp", Long.toString(clock.instant().getEpochSecond()));
        MultiValueMap<String, Object> body = form(signed);
        try {
            call(3, "delete", () -> deleteClient.post()
                    .uri(cloudName + "/image/destroy")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity());
        } catch (ImageStorageException e) {
            log.warn("Could not delete a photo from Cloudinary; it stays orphaned: {}", e.getMessage());
        }
    }

    @Override
    public String thumbnailUrl(String publicId, String photoUrl) {
        return deliveryUrl(THUMBNAIL_TRANSFORMATION, publicId);
    }

    private String deliveryUrl(String transformation, String publicId) {
        return "https://res.cloudinary.com/" + cloudName + "/image/upload/" + transformation + "/" + publicId;
    }

    private MultiValueMap<String, Object> form(SortedMap<String, String> signed) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        signed.forEach(body::add);
        body.add("api_key", apiKey);
        body.add("signature", sign(signed));
        return body;
    }

    /** Cloudinary signature: SHA-1 of the sorted {@code key=value} pairs joined by {@code &}, then the secret. */
    String sign(SortedMap<String, String> params) {
        String toSign = params.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"));
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            return HexFormat.of().formatHex(sha1.digest((toSign + apiSecret).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> T call(int attempts, String operation, Supplier<T> request) {
        if (isOpen()) {
            throw new ImageStorageException("Cloudinary " + operation + " skipped: too many recent failures", null);
        }
        RuntimeException last = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                T result = request.get();
                recordSuccess();
                return result;
            } catch (RuntimeException e) {
                last = e;
            }
        }
        recordFailure();
        // Only the exception type: messages can echo request details.
        throw new ImageStorageException("Cloudinary " + operation + " failed: " + last.getClass().getSimpleName(),
                last);
    }

    private synchronized boolean isOpen() {
        return clock.instant().isBefore(openUntil);
    }

    private synchronized void recordSuccess() {
        consecutiveFailures = 0;
    }

    private synchronized void recordFailure() {
        consecutiveFailures++;
        if (consecutiveFailures >= FAILURES_BEFORE_OPEN) {
            openUntil = clock.instant().plus(OPEN_FOR);
            consecutiveFailures = 0;
            log.warn("Cloudinary failed {} times in a row; skipping calls for {} s", FAILURES_BEFORE_OPEN,
                    OPEN_FOR.toSeconds());
        }
    }
}
