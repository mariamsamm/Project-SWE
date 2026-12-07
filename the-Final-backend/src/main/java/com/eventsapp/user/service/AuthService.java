package com.eventsapp.user.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.UnauthorizedException;
import com.eventsapp.common.util.InputValidator;
import com.eventsapp.common.util.PasswordValidator;
import com.eventsapp.user.dto.LoginRequest;
import com.eventsapp.user.dto.RegisterRequest;
import com.eventsapp.user.dto.UpdateProfileRequest;
import com.eventsapp.user.dto.UserResponse;
import com.eventsapp.user.model.Organizer;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Sign up, verify email, log in, profile. Passwords are checked with BCrypt.
 * A new account cannot log in until the email code is confirmed.
 */
@Service
public class AuthService {

    private final UserRepository users;
    private final OrganizerRepository organizers;
    private final PasswordEncoder encoder;
    private final UserService userService;
    private final EmailVerificationService verification;

    public AuthService(UserRepository users, OrganizerRepository organizers,
                       PasswordEncoder encoder, UserService userService,
                       EmailVerificationService verification) {
        this.users = users;
        this.organizers = organizers;
        this.encoder = encoder;
        this.userService = userService;
        this.verification = verification;
    }

    /** True if an account with this email already exists. */
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return users.existsByEmailIgnoreCase(InputValidator.requireValidEmail(email));
    }

    /** Creates a PARTICIPANT account (not verified yet) and emails the 6-digit code. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String cleanName = InputValidator.requireValidFullName(request.fullName());
        String cleanEmail = InputValidator.requireValidEmail(request.email());
        String cleanPhone = InputValidator.cleanPhone(request.phone());
        InputValidator.requireValidBirthDate(request.dateOfBirth());
        if (cleanEmail.length() > 150) {
            throw new BadRequestException("Email is too long (max 150 characters).");
        }
        User existing = users.findByEmailIgnoreCase(cleanEmail).orElse(null);
        if (existing != null) {
            if (!existing.isEmailVerified()) {
                throw new ConflictException("This email is already registered but not verified. "
                        + "Enter the code we sent you, or ask for a new one.");
            }
            throw new ConflictException("This email is already registered. Please log in.");
        }

        List<String> problems = PasswordValidator.validate(request.password());
        if (!problems.isEmpty()) {
            throw new BadRequestException(String.join(" ", problems));
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Passwords do not match.");
        }

        User user = new User(cleanName, cleanEmail, encoder.encode(request.password()),
                Role.PARTICIPANT, cleanPhone, request.dateOfBirth());
        User saved = users.save(user);
        // The email is sent in the background after the account is saved (see EmailService).
        verification.sendNewCode(saved);
        return toResponse(saved);
    }

    /**
     * Checks the code. Not @Transactional on purpose: the wrong-attempt counter must be saved
     * even when the answer is an error.
     */
    public UserResponse verifyEmail(String email, String code) {
        return toResponse(verification.verify(email, code));
    }

    /** Sends a new code (at most one per minute). */
    public void resendCode(String email) {
        verification.resend(email);
    }

    /** Works for admins, organizers and participants. The frontend reads "role" to open the right page. */
    @Transactional(readOnly = true)
    public UserResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(InputValidator.normalizeEmail(request.email()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been deactivated. Contact the admin.");
        }
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }
        if (!user.isEmailVerified()) {
            throw new ForbiddenException("Please verify your email first. Enter the code we sent you.");
        }
        return toResponse(user);
    }

    /** Name and phone can change here. The email cannot, because a new email would not be verified. */
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userService.get(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Admin accounts are fixed and cannot be changed.");
        }
        String cleanName = InputValidator.requireValidFullName(request.fullName());
        String cleanEmail = InputValidator.requireValidEmail(request.email());
        String cleanPhone = InputValidator.cleanPhone(request.phone());
        if (!cleanEmail.equalsIgnoreCase(user.getEmail())) {
            throw new BadRequestException("The email cannot be changed because it is verified.");
        }
        user.setFullName(cleanName);
        user.setPhone(cleanPhone);
        return toResponse(users.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long userId) {
        return toResponse(userService.get(userId));
    }

    /** Adds the organization name for organizers. */
    private UserResponse toResponse(User user) {
        String organization = null;
        if (user.getRole() == Role.ORGANIZER) {
            organization = organizers.findById(user.getId()).map(Organizer::getOrganizationName).orElse(null);
        }
        return UserResponse.from(user, organization);
    }
}
