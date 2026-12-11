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

/** Sign up, log in, profile. Passwords are checked with BCrypt (the demo accounts in the .sql file use BCrypt too). */
@Service
public class AuthService {

    private final UserRepository users;
    private final OrganizerRepository organizers;
    private final PasswordEncoder encoder;
    private final UserService userService;

    public AuthService(UserRepository users, OrganizerRepository organizers,
                       PasswordEncoder encoder, UserService userService) {
        this.users = users;
        this.organizers = organizers;
        this.encoder = encoder;
        this.userService = userService;
    }

    /** True if an account with this email already exists. */
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return users.existsByEmailIgnoreCase(InputValidator.requireValidEmail(email));
    }

    /** Creates a PARTICIPANT account. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String cleanName = InputValidator.requireValidFullName(request.fullName());
        String cleanEmail = InputValidator.requireValidEmail(request.email());
        String cleanPhone = InputValidator.cleanPhone(request.phone());
        InputValidator.requireValidBirthDate(request.dateOfBirth());
        if (cleanEmail.length() > 150) {
            throw new BadRequestException("Email is too long (max 150 characters).");
        }
        if (users.findByEmailIgnoreCase(cleanEmail).isPresent()) {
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
        return toResponse(users.save(user));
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
        return toResponse(user);
    }

    /** Name, email and phone can change here. */
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userService.get(userId);
        if (user.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Admin accounts are fixed and cannot be changed.");
        }
        String cleanName = InputValidator.requireValidFullName(request.fullName());
        String cleanEmail = InputValidator.requireValidEmail(request.email());
        String cleanPhone = InputValidator.cleanPhone(request.phone());
        users.findByEmailIgnoreCase(cleanEmail).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new ConflictException("This email is already used by another account.");
            }
        });
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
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
