package com.homi.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.common.error.ProblemResponses;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

@ExtendWith(OutputCaptureExtension.class)
class RequestFiltersTest {

    private static final int TOO_LARGE = (int) RequestSizeFilter.MAX_BODY_BYTES + 1;

    private final RequestSizeFilter sizeFilter = new RequestSizeFilter(new ProblemResponses(new ObjectMapper()));

    @Test
    void logsTheTemplateAndUserButNeverIdsOrQueryStrings_API_14_1(CapturedOutput output) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/tasks/secret-id");
        request.setQueryString("q=private");

        new RequestLogFilter().doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/tasks/{id}");
            req.setAttribute(RequestLogFilter.USER_ID_ATTRIBUTE, "user-1");
            ((MockHttpServletResponse) res).setStatus(404);
        });

        assertThat(output).containsPattern("GET /api/v1/tasks/\\{id} -> 404 in \\d+ ms \\(user user-1\\)")
                .doesNotContain("secret-id", "private");
    }

    @Test
    void refusesADeclaredBodyOver6MbBeforeReadingIt_ARCH_15_2() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/tasks");
        request.setContent(new byte[TOO_LARGE]);
        MockHttpServletResponse response = new MockHttpServletResponse();

        sizeFilter.doFilter(request, response, (req, res) -> {
            throw new AssertionError("must not continue");
        });

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getContentAsString()).contains("FILE_TOO_LARGE");
    }

    @Test
    void cutsOffAnOversizedBodyWithoutADeclaredLength() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/tasks") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(new byte[TOO_LARGE]);

        assertThatThrownBy(() -> sizeFilter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> ((HttpServletRequest) req).getInputStream().readAllBytes()))
                .isInstanceOf(IOException.class);
    }
}
