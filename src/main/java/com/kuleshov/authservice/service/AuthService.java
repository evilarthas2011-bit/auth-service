package com.kuleshov.authservice.service;

import com.kuleshov.authservice.dto.*;
import com.kuleshov.authservice.entity.AuthUser;
import com.kuleshov.authservice.entity.Role;
import com.kuleshov.authservice.exception.DuplicateLoginException;
import com.kuleshov.authservice.exception.InvalidCredentialsException;
import com.kuleshov.authservice.exception.InvalidTokenException;
import com.kuleshov.authservice.repository.AuthUserRepository;
import com.kuleshov.authservice.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String GENERIC_AUTH_ERROR = "Invalid login or password";

    private final AuthUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthService(AuthUserRepository repository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public UserCredentialsResponse register(RegisterRequest request) {
        if (repository.existsByLogin(request.login())) {
            throw new DuplicateLoginException("Login already taken: " + request.login());
        }

        AuthUser user = new AuthUser(
                request.login(),
                passwordEncoder.encode(request.password()),
                Role.USER
        );
        AuthUser saved = repository.save(user);

        log.info("Registered user id={} login={}", saved.getId(), saved.getLogin());
        return new UserCredentialsResponse(
                saved.getId(), saved.getLogin(), saved.getRole(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        AuthUser user = repository.findByLogin(request.login())
                .orElseThrow(() -> new InvalidCredentialsException(GENERIC_AUTH_ERROR));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException(GENERIC_AUTH_ERROR);
        }

        log.info("Login success id={} login={}", user.getId(), user.getLogin());
        return buildTokens(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse refresh(RefreshRequest request) {
        Claims claims = tokenProvider.parseRefreshToken(request.refreshToken());
        Long userId = tokenProvider.getUserId(claims);

        AuthUser user = repository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User no longer exists"));

        log.info("Tokens refreshed for id={}", userId);
        return buildTokens(user);
    }

    public TokenValidationResponse validate(ValidateRequest request) {
        try {
            Claims claims = tokenProvider.parseAccessToken(request.token());
            return new TokenValidationResponse(
                    true,
                    tokenProvider.getUserId(claims),
                    claims.get("login", String.class),
                    tokenProvider.getRole(claims),
                    claims.getExpiration().toInstant()
            );
        } catch (InvalidTokenException ex) {
            log.debug("Token validation failed: {}", ex.getMessage());
            return new TokenValidationResponse(false, null, null, null, null);
        }
    }

    private TokenResponse buildTokens(AuthUser user) {
        String access = tokenProvider.generateAccessToken(user.getId(), user.getLogin(), user.getRole());
        String refresh = tokenProvider.generateRefreshToken(user.getId(), user.getLogin(), user.getRole());

        return new TokenResponse(
                access, refresh, "Bearer",
                tokenProvider.getAccessExpiration() / 1000,
                user.getId(), user.getRole());
    }
}