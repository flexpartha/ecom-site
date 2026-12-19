package com.ecom.api.dto;

import com.ecom.api.entity.UserRole;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response containing login authentication details")
public class AuthResponse {

    @Schema(description = "First name of the user", example = "Partha")
    private String firstName;

    @Schema(description = "Last name of the user", example = "Chakraborty")
    private String lastName;

     @Schema(description = "Role of the user", example = "ROLE_USER")
     private UserRole role;
}
