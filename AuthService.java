package com.gatepass.service;

import com.gatepass.dto.AuthResponse;
import com.gatepass.dto.LoginRequest;
import com.gatepass.dto.RegisterRequest;
import com.gatepass.dto.UserResponse;
import com.gatepass.entity.User;
import com.gatepass.exception.ApiException;
import com.gatepass.repository.UserRepository;
import com.gatepass.security.JwtService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        User u = new User();
        u.setName(req.name().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(req.password()));
        u.setCreatedAt(LocalDateTime.now(clock));
        users.save(u);
        return new AuthResponse(jwt.generate(u.getId()), UserResponse.from(u));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        // Same message for "no such user" and "wrong password" so attackers cannot probe which emails exist.
        User u = users.findByEmail(email)
                .filter(found -> encoder.matches(req.password(), found.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password."));
        return new AuthResponse(jwt.generate(u.getId()), UserResponse.from(u));
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> ApiException.unauthorized("Please sign in again."));
    }
}
