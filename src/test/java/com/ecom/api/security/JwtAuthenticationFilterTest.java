package com.ecom.api.security;

import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_authenticateUser_when_validJwtCookieIsPresent() throws Exception {
        // Arrange
        UserDetails user = User.withUsername("partha.chakra2")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();
        when(jwtService.extractUsername("valid-jwt")).thenReturn("partha.chakra2");
        when(userDetailsService.loadUserByUsername("partha.chakra2")).thenReturn(user);
        when(jwtService.isTokenValid("valid-jwt", user)).thenReturn(true);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(JwtAuthenticationFilter.COOKIE_NAME, "valid-jwt"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> authentication = new AtomicReference<>();

        // Act
        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                authentication.set(SecurityContextHolder.getContext().getAuthentication()));

        // Assert
        assertThat(authentication.get()).isNotNull();
        assertThat(authentication.get().getName()).isEqualTo("partha.chakra2");
        assertThat(authentication.get().isAuthenticated()).isTrue();
        verify(jwtService).isTokenValid("valid-jwt", user);
    }

    @Test
    void should_leaveRequestUnauthenticated_when_jwtIsInvalid() throws Exception {
        // Arrange
        when(jwtService.extractUsername("invalid-jwt"))
                .thenThrow(new MalformedJwtException("Invalid JWT"));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(JwtAuthenticationFilter.COOKIE_NAME, "invalid-jwt"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> authentication = new AtomicReference<>();

        // Act
        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                authentication.set(SecurityContextHolder.getContext().getAuthentication()));

        // Assert
        assertThat(authentication.get()).isNull();
    }

    @Test
    void should_leaveRequestUnauthenticated_when_jwtIsExpired() throws Exception {
        // Arrange
        UserDetails user = User.withUsername("partha.chakra2")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();
        when(jwtService.extractUsername("expired-jwt")).thenReturn("partha.chakra2");
        when(userDetailsService.loadUserByUsername("partha.chakra2")).thenReturn(user);
        when(jwtService.isTokenValid("expired-jwt", user)).thenReturn(false);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(JwtAuthenticationFilter.COOKIE_NAME, "expired-jwt"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> authentication = new AtomicReference<>();

        // Act
        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                authentication.set(SecurityContextHolder.getContext().getAuthentication()));

        // Assert
        assertThat(authentication.get()).isNull();
    }

    @Test
    void should_preserveExistingAuthentication_whenJwtCookieIsPresent() throws Exception {
        // Arrange
        Authentication existingAuthentication =
                new UsernamePasswordAuthenticationToken("existing-user", null, List.of());
        SecurityContextHolder.getContext().setAuthentication(existingAuthentication);

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(JwtAuthenticationFilter.COOKIE_NAME, "valid-jwt"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> authentication = new AtomicReference<>();

        // Act
        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                authentication.set(SecurityContextHolder.getContext().getAuthentication()));

        // Assert
        assertThat(authentication.get()).isSameAs(existingAuthentication);
        verify(jwtService, org.mockito.Mockito.never()).extractUsername("valid-jwt");
    }
}
