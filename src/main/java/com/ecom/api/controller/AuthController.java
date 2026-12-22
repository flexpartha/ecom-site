package com.ecom.api.controller;

import com.ecom.api.dto.AuthResponse;
import com.ecom.api.dto.LoginRequest;
import com.ecom.api.dto.SignupRequest;
import com.ecom.api.dto.SignupResponse;
import com.ecom.api.security.JwtAuthenticationFilter;
import com.ecom.api.security.JwtService;
import com.ecom.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and registration APIs")
public class AuthController {

        private final AuthService authService;
        private final JwtService jwtService;
        private final UserDetailsService userDetailsService;

        @Value("${app.cookie.secure:true}")
        private boolean cookieSecure;

        @Value("${app.cookie.same-site:Strict}")
        private String cookieSameSite;

        @Operation(summary = "User login", description = "Authenticate and receive JWT via HttpOnly cookie")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Successfully authenticated", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
                        @ApiResponse(responseCode = "400", description = "Invalid input", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content)
        })
        @PostMapping(value = { "/login", "/auth/login" })
        public ResponseEntity<AuthResponse> login(
                        @Valid @RequestBody LoginRequest request,
                        HttpServletResponse response) {

                AuthResponse authResponse = authService.login(request);

                UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
                String token = jwtService.generateToken(userDetails);

                ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.COOKIE_NAME, token)
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .path("/")
                                .maxAge(jwtService.getExpirationTime() / 1000)
                                .sameSite(cookieSameSite)
                                .build();

                response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
                return ResponseEntity.ok(authResponse);
        }

        @Operation(summary = "User registration", description = "Register a new user account")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "User registered successfully", content = @Content(mediaType = "application/json", schema = @Schema(implementation = SignupResponse.class))),
                        @ApiResponse(responseCode = "400", description = "Invalid input", content = @Content),
                        @ApiResponse(responseCode = "409", description = "Username already exists", content = @Content)
        })
        @PostMapping(value = { "/signup", "/auth/signup" })
        public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
                return ResponseEntity.ok(authService.signup(request));
        }

        @Operation(summary = "Get current user")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Current user details", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
                        @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
        })
        @GetMapping("/me")
        public ResponseEntity<AuthResponse> getCurrentUser(Authentication authentication) {
                if (authentication == null
                                || !authentication.isAuthenticated()
                                || authentication instanceof AnonymousAuthenticationToken) {
                        return ResponseEntity.status(401).build();
                }

                return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
        }

        @Operation(summary = "User logout", description = "Clear the JWT authentication cookie")
        @PostMapping(value = { "/logout", "/auth/logout" })
        public ResponseEntity<Void> logout(HttpServletResponse response) {
                ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.COOKIE_NAME, "")
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .path("/")
                                .maxAge(0)
                                .sameSite(cookieSameSite)
                                .build();
                response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
                return ResponseEntity.noContent().build();
        }

        @Operation(summary = "Link authenticated user to a customer")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Customer linked", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AuthResponse.class))),
                        @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content),
                        @ApiResponse(responseCode = "404", description = "Customer not found", content = @Content),
                        @ApiResponse(responseCode = "409", description = "Customer already linked", content = @Content)
        })
        @PutMapping("/me/customer/{customerId}")
        public ResponseEntity<AuthResponse> linkCustomer(
                        @PathVariable Long customerId,
                        Authentication authentication) {

                if (authentication == null
                                || !authentication.isAuthenticated()
                                || authentication instanceof AnonymousAuthenticationToken) {
                        return ResponseEntity.status(401).build();
                }

                AuthResponse response = authService.linkCustomer(
                                authentication.getName(),
                                customerId);

                return ResponseEntity.ok(response);
        }
}
