package com.gatepass.controller;

import com.gatepass.dto.AuthResponse;
import com.gatepass.dto.LoginRequest;
import com.gatepass.dto.RegisterRequest;
import com.gatepass.dto.UserResponse;
import com.gatepass.security.CurrentUser;
import com.gatepass.security.RateLimiter;
import com.gatepass.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService auth;
    private final RateLimiter limiter;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        limiter.check("register:" + http.getRemoteAddr(), 10, Duration.ofMinutes(10));
        return auth.register(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        limiter.check("login:" + http.getRemoteAddr(), 10, Duration.ofMinutes(1)); // slows password guessing
        return auth.login(req);
    }

    @GetMapping("/me")
    public UserResponse me() {
        return auth.me(CurrentUser.id());
    }
}
