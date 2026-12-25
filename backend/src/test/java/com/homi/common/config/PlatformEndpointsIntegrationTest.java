package com.homi.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import org.junit.jupiter.api.Test;

/** Public platform endpoints (API.md §2.1, §8.13) and security headers (ARCHITECTURE.md §15.2). */
class PlatformEndpointsIntegrationTest extends IntegrationTest {

    @Test
    void healthIsPublicAndHidesDetails() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void publishesTheOpenApiContractWithTheAuthAndHouseholdEndpoints() throws Exception {
        mvc.perform(get("/api/v1/openapi.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth/signup']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/household']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void sendsSecurityHeadersAndNoStoreOnApiResponses() throws Exception {
        mvc.perform(get("/api/v1/me"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Strict-Transport-Security"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    /** The photo picker previews the chosen file from a {@code blob:} URL before it is uploaded. */
    @Test
    void imagePolicyAllowsPhotoPreviewsAndCloudinary_US_60() throws Exception {
        mvc.perform(get("/api/v1/me"))
                .andExpect(header().string("Content-Security-Policy", org.hamcrest.Matchers.containsString(
                        "img-src 'self' data: blob: https://res.cloudinary.com;")));
    }

    /** Uses {@code src/test/resources/static/assets/cache-test-1a2b3c.js}. */
    @Test
    void hashedAssetsAreCachedForGoodAndMissingOnesAre404_NFR_PERF_03() throws Exception {
        mvc.perform(get("/assets/cache-test-1a2b3c.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"))
                .andExpect(header().doesNotExist("Pragma"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get("/assets/from-an-older-deploy.js"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
    }

    /** Uses {@code src/test/resources/static/food/cache-test.txt}. */
    @Test
    void foodPhotosAreCachedForADayAndMissingOnesAre404() throws Exception {
        mvc.perform(get("/food/cache-test.txt"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=86400, public"));
        mvc.perform(get("/food/ingredients/no-such-photo.webp")).andExpect(status().isNotFound());
    }

    @Test
    void otherActuatorEndpointsAreNotPublic() throws Exception {
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }
}
