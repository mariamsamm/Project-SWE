package com.eventsapp.user.controller;

import com.eventsapp.user.dto.LoginRequest;
import com.eventsapp.user.dto.RegisterRequest;
import com.eventsapp.user.dto.ResendCodeRequest;
import com.eventsapp.user.dto.UpdateProfileRequest;
import com.eventsapp.user.dto.UserResponse;
import com.eventsapp.user.dto.VerifyEmailRequest;
import com.eventsapp.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Sign up / verify email / log in for everybody. The login answer contains "id" and "role":
 * the frontend keeps them and opens the admin, organizer or participant page.
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    /** /auth/signup and /auth/register do the same thing. The user must now enter the code from his email. */
    @PostMapping({"/auth/signup", "/auth/register"})
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse signup(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    /** Body: { "email": "...", "code": "123456" }. After this the user can log in. */
    @PostMapping("/auth/verify-email")
    public UserResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return service.verifyEmail(request.email(), request.code());
    }

    /** Body: { "email": "..." }. Sends a new code (one per minute). */
    @PostMapping("/auth/resend-code")
    public Map<String, String> resendCode(@Valid @RequestBody ResendCodeRequest request) {
        service.resendCode(request.email());
        return Map.of("message", "If this email is waiting for verification, a new code was sent.");
    }

    @PostMapping("/auth/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    /** Lets the sign up page tell the user at once that the email is already used. */
    @GetMapping("/auth/email-exists")
    public Map<String, Boolean> emailExists(@RequestParam String email) {
        return Map.of("exists", service.emailExists(email));
    }

    @GetMapping("/users/{userId}")
    public UserResponse getUser(@PathVariable Long userId) {
        return service.getUser(userId);
    }

    @PutMapping("/users/{userId}/profile")
    public UserResponse updateProfile(@PathVariable Long userId, @Valid @RequestBody UpdateProfileRequest request) {
        return service.updateProfile(userId, request);
    }
}