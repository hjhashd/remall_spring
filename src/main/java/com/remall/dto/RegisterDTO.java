package com.remall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Register DTO")
public class RegisterDTO {

    @Schema(description = "Username")
    @NotBlank(message = "Username cannot be empty")
    private String username;

    @Schema(description = "Email")
    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Invalid email format")
    private String email;

    @Schema(description = "Password")
    @NotBlank(message = "Password cannot be empty")
    private String password;

    @Schema(description = "Confirm Password")
    @NotBlank(message = "Confirm password cannot be empty")
    private String confirmPassword;
}
