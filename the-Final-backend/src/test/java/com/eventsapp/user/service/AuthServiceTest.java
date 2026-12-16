package com.eventsapp.user.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.common.exception.UnauthorizedException;
import com.eventsapp.user.dto.LoginRequest;
import com.eventsapp.user.dto.RegisterRequest;
import com.eventsapp.user.dto.UpdateProfileRequest;
import com.eventsapp.user.dto.UserResponse;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked with Mockito, real BCrypt) - sign up, log in and edit profile.
 * Sign up logs in directly (email verification was removed).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String PASSWORD = "EventHub#2026";

    @Mock UserRepository users;
    @Mock OrganizerRepository organizers;
    @Mock UserService userService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, organizers, encoder, userService);
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(users.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
    }

    private static RegisterRequest signUp(String email, String password, String confirm) {
        return new RegisterRequest("Layla Shaheen", email, "01001234567", LocalDate.of(2005, 3, 1), password, confirm);
    }

    private User savedUser(String email, Role role, boolean active) {
        User user = new User("Layla Shaheen", email, encoder.encode(PASSWORD), role, null, LocalDate.of(2005, 3, 1));
        ReflectionTestUtils.setField(user, "id", 20L);
        user.setActive(active);
        return user;
    }

    // ---------- sign up ----------

    @Test
    @DisplayName("Sign up creates a PARTICIPANT with a hashed password and a lower-case email")
    void signUpCreatesParticipant() {
        UserResponse r = service.register(signUp(" Layla@EventHub.com", PASSWORD, PASSWORD));

        assertThat(r.role()).isEqualTo(Role.PARTICIPANT);
        assertThat(r.email()).isEqualTo("layla@eventhub.com");
        assertThat(r.active()).isTrue();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(encoder.matches(PASSWORD, saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("Sign up with an email that already exists is refused (409)")
    void duplicateEmail() {
        when(users.findByEmailIgnoreCase("layla@eventhub.com"))
                .thenReturn(Optional.of(savedUser("layla@eventhub.com", Role.PARTICIPANT, true)));

        assertThatThrownBy(() -> service.register(signUp("layla@eventhub.com", PASSWORD, PASSWORD)))
                .isInstanceOf(ConflictException.class);
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("Sign up with a weak password is refused")
    void weakPassword() {
        assertThatThrownBy(() -> service.register(signUp("layla@eventhub.com", "abc", "abc")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least 8");
    }

    @Test
    @DisplayName("Sign up where the two passwords differ is refused")
    void passwordsDoNotMatch() {
        assertThatThrownBy(() -> service.register(signUp("layla@eventhub.com", PASSWORD, "EventHub#2027")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Passwords do not match.");
    }

    @Test
    @DisplayName("Sign up with an invalid email is refused")
    void invalidEmail() {
        assertThatThrownBy(() -> service.register(signUp("layla-at-eventhub", PASSWORD, PASSWORD)))
                .isInstanceOf(BadRequestException.class);
    }

    // ---------- log in ----------

    @Test
    @DisplayName("Log in with the right password returns the user and its role")
    void loginOk() {
        when(users.findByEmailIgnoreCase("layla@eventhub.com"))
                .thenReturn(Optional.of(savedUser("layla@eventhub.com", Role.ORGANIZER, true)));

        UserResponse r = service.login(new LoginRequest("LAYLA@eventhub.com ", PASSWORD));

        assertThat(r.id()).isEqualTo(20L);
        assertThat(r.role()).isEqualTo(Role.ORGANIZER);
    }

    @Test
    @DisplayName("Log in with a wrong password gives the same message as an unknown email")
    void loginWrongPassword() {
        when(users.findByEmailIgnoreCase("layla@eventhub.com"))
                .thenReturn(Optional.of(savedUser("layla@eventhub.com", Role.PARTICIPANT, true)));

        assertThatThrownBy(() -> service.login(new LoginRequest("layla@eventhub.com", "Wrong#2026")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password.");
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@eventhub.com", PASSWORD)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password.");
    }

    @Test
    @DisplayName("A deactivated account cannot log in")
    void loginDeactivated() {
        when(users.findByEmailIgnoreCase("layla@eventhub.com"))
                .thenReturn(Optional.of(savedUser("layla@eventhub.com", Role.PARTICIPANT, false)));

        assertThatThrownBy(() -> service.login(new LoginRequest("layla@eventhub.com", PASSWORD)))
                .isInstanceOf(ForbiddenException.class);
    }

    // ---------- profile ----------

    @Test
    @DisplayName("An admin profile cannot be edited")
    void adminProfileFixed() {
        when(userService.get(1L)).thenReturn(savedUser("admin@eventhub.com", Role.ADMIN, true));

        assertThatThrownBy(() -> service.updateProfile(1L,
                new UpdateProfileRequest("New Name", "admin@eventhub.com", null)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("A user cannot take an email that another account uses")
    void profileEmailTaken() {
        when(userService.get(20L)).thenReturn(savedUser("layla@eventhub.com", Role.PARTICIPANT, true));
        User other = savedUser("mariam@eventhub.com", Role.PARTICIPANT, true);
        ReflectionTestUtils.setField(other, "id", 21L);
        when(users.findByEmailIgnoreCase("mariam@eventhub.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.updateProfile(20L,
                new UpdateProfileRequest("Layla Shaheen", "mariam@eventhub.com", null)))
                .isInstanceOf(ConflictException.class);
    }
}
