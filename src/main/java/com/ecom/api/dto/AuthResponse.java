package com.ecom.api.dto;

import com.ecom.api.entity.UserRole;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response containing login authentication details")
public class AuthResponse {

    @Schema(description = "User ID", example = "1")
    private Long id;

    @Schema(description = "Username", example = "partha.chakra2")
    private String username;

    @Schema(description = "First name of the user", example = "Partha")
    private String firstName;

    @Schema(description = "Last name of the user", example = "Chakraborty")
    private String lastName;

     @Schema(description = "Role of the user", example = "ROLE_USER")
     private UserRole role;

     @Schema(description = "Linked customer ID", example = "19")
     private Long customerId;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
