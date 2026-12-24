package com.homi.accounts.api;

import com.homi.accounts.api.AuthRequests.ChangePasswordRequest;
import com.homi.accounts.api.AuthRequests.ConfirmPasswordResetRequest;
import com.homi.accounts.api.AuthRequests.LoginRequest;
import com.homi.accounts.api.AuthRequests.PasswordResetRequest;
import com.homi.accounts.api.AuthRequests.PasswordResetResponse;
import com.homi.accounts.api.AuthRequests.SignupRequest;
import com.homi.accounts.application.AuthService;
import com.homi.accounts.application.PasswordResetService;
import com.homi.accounts.application.TokenPair;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.ProblemResponses;
import com.homi.common.error.UnauthorizedException;
import com.homi.common.security.HouseholdContext;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.1 Auth. */
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    /** CSRF guard for the cookie-authenticated endpoints (API.md §3.4). */
    static final String REFRESH_HEADER = "X-HOMI-Refresh";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final RefreshCookies cookies;
    private final ProblemResponses problems;

    AuthController(AuthService authService, PasswordResetService passwordResetService, RefreshCookies cookies,
                   ProblemResponses problems) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.cookies = cookies;
        this.problems = problems;
    }

    @PostMapping("/signup")
    @ApiResponse(responseCode = "201", description = "Signed up; the refresh token is set as the homi_rt cookie")
    ResponseEntity<TokenResponse> signUp(@Valid @RequestBody SignupRequest request) {
        TokenPair tokens = authService.signUp(request.name(), request.email(), request.password());
        return withCookie(HttpStatus.CREATED, tokens);
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> logIn(@Valid @RequestBody LoginRequest request) {
        return withCookie(HttpStatus.OK, authService.logIn(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    @ApiResponse(responseCode = "200", description = "New access token; the homi_rt cookie is rotated",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    ResponseEntity<?> refresh(HttpServletRequest request,
                              @Parameter(required = true, description = "Always 1 (CSRF guard, API.md §3.4)")
                              @RequestHeader(value = REFRESH_HEADER, required = false) String guard,
                              @Parameter(hidden = true)
                              @CookieValue(value = RefreshCookies.NAME, required = false) String token) {
        if (!"1".equals(guard)) {
            throw new UnauthorizedException(ErrorCode.REFRESH_INVALID);
        }
        try {
            return withCookie(HttpStatus.OK, authService.refresh(token));
        } catch (UnauthorizedException invalid) {
            // API.md §8.1: REFRESH_INVALID also clears the cookie
            ResponseEntity<ProblemDetail> problem = problems.entity(invalid, request);
            return ResponseEntity.status(problem.getStatusCode())
                    .headers(problem.getHeaders())
                    .header(HttpHeaders.SET_COOKIE, cookies.clear())
                    .body(problem.getBody());
        }
    }

    @PostMapping("/logout")
    @ApiResponse(responseCode = "204", description = "Logged out; the homi_rt cookie is cleared")
    ResponseEntity<Void> logOut(@Parameter(required = true, description = "Always 1 (CSRF guard, API.md §3.4)")
                                @RequestHeader(value = REFRESH_HEADER, required = false) String guard,
                                @Parameter(hidden = true)
                                @CookieValue(value = RefreshCookies.NAME, required = false) String token) {
        if ("1".equals(guard)) {
            authService.logOut(token);
        }
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookies.clear()).build();
    }

    @PostMapping("/password")
    @ApiResponse(responseCode = "204", description = "Password changed; other sessions are ended")
    ResponseEntity<Void> changePassword(HouseholdContext context, @Valid @RequestBody ChangePasswordRequest request,
                                        @Parameter(hidden = true)
                                        @CookieValue(value = RefreshCookies.NAME, required = false) String token) {
        authService.changePassword(context, request.currentPassword(), request.newPassword(), token);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    PasswordResetResponse requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordResetService.request(request.email());
        return new PasswordResetResponse("If an account exists, we've sent an email.");
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmPasswordReset(@Valid @RequestBody ConfirmPasswordResetRequest request) {
        passwordResetService.confirm(request.token(), request.newPassword());
    }

    private ResponseEntity<TokenResponse> withCookie(HttpStatus status, TokenPair tokens) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookies.issue(tokens.refreshToken(), tokens.refreshTokenExpiresAt()))
                .body(TokenResponse.from(tokens));
    }
}
