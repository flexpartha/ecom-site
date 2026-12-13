package com.ecom.api.controller;

import com.ecom.api.dto.AuthResponse;
import com.ecom.api.dto.LoginRequest;
import com.ecom.api.dto.SignupRequest;
import com.ecom.api.dto.SignupResponse;
import com.ecom.api.exception.DuplicateResourceException;
import com.ecom.api.exception.ResourceNotFoundException;
import com.ecom.api.security.JwtService;
import com.ecom.api.service.AuthService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = AuthController.class, properties = "app.cookie.secure=false")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    @WithMockUser
    void should_return200Ok_when_loginSuccessful() throws Exception {
        // Arrange
        LoginRequest request = LoginRequest.builder()
                .username("partha.chakra2")
                .password("admin123")
                .build();

        AuthResponse response = AuthResponse.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(response);
        when(userDetailsService.loadUserByUsername("partha.chakra2")).thenReturn(userDetails());
        when(jwtService.generateToken(any(UserDetails.class))).thenReturn("jwt-token-123");
        when(jwtService.getExpirationTime()).thenReturn(86_400_000L);

        // Act & Assert
        MvcResult result = mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Partha"))
                .andExpect(jsonPath("$.lastName").value("Chakraborty"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenType").doesNotExist())
                .andExpect(jsonPath("$.username").doesNotExist())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.expiresIn").doesNotExist())
                .andReturn();

        org.assertj.core.api.Assertions.assertThat(result.getResponse().getCookie("jwt_token"))
                .isNotNull()
                .extracting(Cookie::isHttpOnly)
                .isEqualTo(true);
    }

    @Test
    @WithMockUser
    void should_return200Ok_when_signupSuccessful() throws Exception {
        // Arrange
        SignupRequest request = SignupRequest.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .password("admin123")
                .build();

        SignupResponse response = SignupResponse.builder()
                .status(200)
                .message("Registration successful")
                .build();

        when(authService.signup(any(SignupRequest.class))).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Registration successful"));
    }

    @Test
    @WithMockUser
    void should_return400BadRequest_when_loginValidationFails() throws Exception {
        // Arrange
        LoginRequest request = LoginRequest.builder()
                .username("")
                .password("")
                .build();

        // Act & Assert
        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @WithMockUser
    void should_return409Conflict_when_signupDuplicateUsername() throws Exception {
        // Arrange
        SignupRequest request = SignupRequest.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .password("admin123")
                .build();

        when(authService.signup(any(SignupRequest.class)))
                .thenThrow(new DuplicateResourceException("Username 'partha.chakra2' is already taken"));

        // Act & Assert
        mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Username 'partha.chakra2' is already taken"));
    }

    @Test
    @WithMockUser
    void should_return401Unauthorized_when_loginBadCredentials() throws Exception {
        // Arrange
        LoginRequest request = LoginRequest.builder()
                .username("partha.chakra2")
                .password("wrongpass")
                .build();

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act & Assert
        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    @WithMockUser(username = "partha.chakra2")
    void should_returnCurrentUser_when_authenticated() throws Exception {
        // Arrange
        when(authService.getCurrentUser("partha.chakra2")).thenReturn(AuthResponse.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .build());

        // Act & Assert
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Partha"))
                .andExpect(jsonPath("$.lastName").value("Chakraborty"))
                .andExpect(jsonPath("$.token").doesNotExist());

        verify(authService).getCurrentUser("partha.chakra2");
    }

    @Test
    void should_return401Unauthorized_when_authenticationIsMissing() throws Exception {
        // Arrange

        // Act & Assert
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized());
        verify(authService, never()).getCurrentUser(any());
    }

    @Test
    void should_return401Unauthorized_when_authenticationIsAnonymous() throws Exception {
        // Arrange

        // Act & Assert
        mockMvc.perform(get("/api/v1/me").with(anonymous()))
                .andExpect(status().isUnauthorized());
        verify(authService, never()).getCurrentUser(any());
    }

    @Test
    void should_return401Unauthorized_when_jwtIsInvalid() throws Exception {
        // Arrange
        // Act & Assert
        mockMvc.perform(get("/api/v1/me").cookie(new Cookie("jwt_token", "invalid-jwt")))
                .andExpect(status().isUnauthorized());
        verify(authService, never()).getCurrentUser(any());
    }

    @Test
    void should_return401Unauthorized_when_jwtIsExpired() throws Exception {
        // Arrange
        // Act & Assert
        mockMvc.perform(get("/api/v1/me").cookie(new Cookie("jwt_token", "expired-jwt")))
                .andExpect(status().isUnauthorized());
        verify(authService, never()).getCurrentUser(any());
    }

    @Test
    @WithMockUser(username = "partha.chakra2")
    void should_return404NotFound_when_authenticatedUserHasBeenDeleted() throws Exception {
        // Arrange
        UserDetails user = userDetails();
        when(jwtService.extractUsername("valid-jwt")).thenReturn("partha.chakra2");
        when(userDetailsService.loadUserByUsername("partha.chakra2")).thenReturn(user);
        when(jwtService.isTokenValid("valid-jwt", user)).thenReturn(true);
        when(authService.getCurrentUser("partha.chakra2"))
                .thenThrow(new ResourceNotFoundException("User not found with username: partha.chakra2"));

        // Act & Assert
        mockMvc.perform(get("/api/v1/me").cookie(new Cookie("jwt_token", "valid-jwt")))
                .andExpect(status().isNotFound());
    }

    private UserDetails userDetails() {
        return User.withUsername("partha.chakra2")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();
    }
}
