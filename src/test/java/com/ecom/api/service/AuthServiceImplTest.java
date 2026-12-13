package com.ecom.api.service;

import com.ecom.api.dto.AuthResponse;
import com.ecom.api.dto.LoginRequest;
import com.ecom.api.dto.SignupRequest;
import com.ecom.api.dto.SignupResponse;
import com.ecom.api.entity.User;
import com.ecom.api.exception.DuplicateResourceException;
import com.ecom.api.exception.ResourceNotFoundException;
import com.ecom.api.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void should_returnSignupResponse_when_signupSuccessful() {
        // Arrange
        SignupRequest request = SignupRequest.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .password("admin123")
                .build();

        when(userRepository.existsByUsername("partha.chakra2")).thenReturn(false);
        when(passwordEncoder.encode("admin123")).thenReturn("encoded_pass");

        // Act
        SignupResponse response = authService.signup(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getMessage()).isEqualTo("Registration successful");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void should_throwDuplicateResourceException_when_usernameAlreadyExistsOnSignup() {
        // Arrange
        SignupRequest request = SignupRequest.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .password("admin123")
                .build();

        when(userRepository.existsByUsername("partha.chakra2")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("partha.chakra2");
    }

    @Test
    void should_returnAuthResponse_when_loginSuccessful() {
        // Arrange
        LoginRequest request = LoginRequest.builder()
                .username("partha.chakra2")
                .password("admin123")
                .build();

        User user = User.builder()
                .id(1L)
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .password("encoded_pass")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("partha.chakra2", null));
        when(userRepository.findByUsername("partha.chakra2")).thenReturn(Optional.of(user));

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getFirstName()).isEqualTo("Partha");
        assertThat(response.getLastName()).isEqualTo("Chakraborty");
    }

    @Test
    void should_returnCurrentUser_when_usernameExists() {
        // Arrange
        User user = User.builder()
                .firstName("Partha")
                .lastName("Chakraborty")
                .username("partha.chakra2")
                .build();
        when(userRepository.findByUsername("partha.chakra2")).thenReturn(Optional.of(user));

        // Act
        AuthResponse response = authService.getCurrentUser("partha.chakra2");

        // Assert
        assertThat(response.getFirstName()).isEqualTo("Partha");
        assertThat(response.getLastName()).isEqualTo("Chakraborty");
    }

    @Test
    void should_throwResourceNotFoundException_when_currentUserHasBeenDeleted() {
        // Arrange
        when(userRepository.findByUsername("partha.chakra2")).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> authService.getCurrentUser("partha.chakra2"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found with username: partha.chakra2");
    }

    @Test
    void should_throwBadCredentialsException_when_invalidCredentialsOnLogin() {
        // Arrange
        LoginRequest request = LoginRequest.builder()
                .username("partha.chakra2")
                .password("wrongpassword")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act & Assert
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Bad credentials");
    }
}
