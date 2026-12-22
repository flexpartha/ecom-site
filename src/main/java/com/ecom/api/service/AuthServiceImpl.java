package com.ecom.api.service;

import com.ecom.api.dto.AuthResponse;
import com.ecom.api.dto.LoginRequest;
import com.ecom.api.dto.SignupRequest;
import com.ecom.api.dto.SignupResponse;
import com.ecom.api.entity.User;
import com.ecom.api.entity.UserRole;
import com.ecom.api.exception.DuplicateResourceException;
import com.ecom.api.exception.ResourceNotFoundException;
import com.ecom.api.repository.CustomerRepository;
import com.ecom.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final AuthenticationManager authenticationManager;
        private final CustomerRepository customerRepository;

        @Override
        @Transactional
        public SignupResponse signup(SignupRequest request) {
                if (userRepository.existsByUsername(request.getUsername())) {
                        throw new DuplicateResourceException(
                                        "Username '" + request.getUsername() + "' is already taken");
                }

                User user = User.builder()
                                .firstName(request.getFirstName())
                                .lastName(request.getLastName())
                                .username(request.getUsername())
                                .password(passwordEncoder.encode(request.getPassword()))
                                .role(UserRole.ROLE_USER) // Assign default role
                                .build();

                userRepository.save(user);

                return SignupResponse.builder()
                                .status(200)
                                .message("Registration successful")
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        public AuthResponse login(LoginRequest request) {
                Authentication authentication = authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

                User user = userRepository.findByUsername(request.getUsername())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found with username: " + request.getUsername()));

                return AuthResponse.builder()
                                .id(user.getId())
                                .username(user.getUsername())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .role(user.getRole())
                                .customerId(user.getCustomerId())
                                .createdAt(user.getCreatedAt())
                                .updatedAt(user.getUpdatedAt())
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        public AuthResponse getCurrentUser(String username) {
                User user = userRepository.findByUsername(username)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found with username: " + username));

                return AuthResponse.builder()
                                .id(user.getId())
                                .username(user.getUsername())
                                .firstName(user.getFirstName())
                                .lastName(user.getLastName())
                                .role(user.getRole())
                                .customerId(user.getCustomerId())
                                .createdAt(user.getCreatedAt())
                                .updatedAt(user.getUpdatedAt())
                                .build();
        }

        @Override
        @Transactional
        public AuthResponse linkCustomer(String username, Long customerId) {
                User user = userRepository.findByUsername(username)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "User not found with username: " + username));

                customerRepository.findById(customerId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Customer not found with id: " + customerId));

                if (user.getCustomerId() != null
                                && !user.getCustomerId().equals(customerId)) {
                        throw new DuplicateResourceException(
                                        "User is already linked to another customer");
                }

                userRepository.findByCustomerId(customerId)
                                .filter(existing -> !existing.getId().equals(user.getId()))
                                .ifPresent(existing -> {
                                        throw new DuplicateResourceException(
                                                        "Customer is already linked to another user");
                                });

                user.setCustomerId(customerId);
                userRepository.save(user);

                return getCurrentUser(username);
        }
}
