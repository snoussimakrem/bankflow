package com.bankflow.controller;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.exception.ApiException;
import com.bankflow.model.AppUser;
import com.bankflow.repo.UserRepository;
import com.bankflow.security.JwtService;
import com.bankflow.service.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final CurrentUser current;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt, CurrentUser current) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.current = current;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Views.UserView register(@Valid @RequestBody Requests.Register req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        AppUser user = new AppUser();
        user.email = email;
        user.fullName = req.fullName();
        user.passwordHash = encoder.encode(req.password());
        users.save(user);
        return Views.UserView.of(user);
    }

    @PostMapping("/auth/login")
    public Map<String, String> login(@Valid @RequestBody Requests.Login req) {
        AppUser user = users.findByEmail(req.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!encoder.matches(req.password(), user.passwordHash)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return Map.of("accessToken", jwt.create(user.email), "tokenType", "Bearer");
    }

    @GetMapping("/users/me")
    public Views.UserView me() {
        return Views.UserView.of(current.get());
    }
}
