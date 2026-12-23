package com.gatepass.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your name")
        @Size(min = 2, max = 60, message = "Name must be 2 to 60 characters")
        @Pattern(regexp = "^[\\p{L} .'-]+$", message = "Name can only contain letters, spaces, . ' and -")
        String name,

        @NotBlank(message = "Enter your email")
        @Email(message = "Enter a valid email address")
        @Size(max = 120, message = "Email is too long")
        String email,

        @NotBlank(message = "Choose a password")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password needs at least one letter and one number")
        String password) {
}
