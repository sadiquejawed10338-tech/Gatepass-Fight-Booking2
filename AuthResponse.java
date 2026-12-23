package com.gatepass.dto;

public record AuthResponse(String token, UserResponse user) {
}
