package com.eventsapp.usher.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.common.util.InputValidator;
import com.eventsapp.common.util.PasswordValidator;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
import com.eventsapp.usher.dto.CreateUsherRequest;
import com.eventsapp.usher.dto.UsherResponse;
import com.eventsapp.usher.model.EventUsher;
import com.eventsapp.usher.repository.EventUsherRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Usher accounts and who works at which event.
 * The admin creates usher accounts (or turns a participant into an usher).
 * The organizer of an event assigns ushers to it; many ushers can work at the same event.
 */
@Service
public class UsherManagementService {

    private final UserRepository users;
    private final UserService userService;
    private final EventRepository events;
    private final EventUsherRepository assignments;
    private final PasswordEncoder encoder;

    public UsherManagementService(UserRepository users, UserService userService, EventRepository events,
                                  EventUsherRepository assignments, PasswordEncoder encoder) {
        this.users = users;
        this.userService = userService;
        this.events = events;
        this.assignments = assignments;
        this.encoder = encoder;
    }

    // ---------- admin ----------

    @Transactional
    public UsherResponse create(Long adminId, CreateUsherRequest request) {
        userService.requireRole(adminId, Role.ADMIN);
        String cleanName = InputValidator.requireValidFullName(request.fullName());
        String cleanEmail = InputValidator.requireValidEmail(request.email());
        String cleanPhone = InputValidator.cleanPhone(request.phone());
        if (users.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ConflictException("This email is already registered.");
        }
        List<String> problems = PasswordValidator.validate(request.password());
        if (!problems.isEmpty()) {
            throw new BadRequestException(String.join(" ", problems));
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new BadRequestException("Passwords do not match.");
        }
        User usher = new User(cleanName, cleanEmail, encoder.encode(request.password()),
                Role.USHER, cleanPhone, null);
        // the admin made this account, so there is no email code to type: it can log in at once
        usher.setEmailVerified(true);
        usher = users.save(usher);
        return UsherResponse.from(usher, List.of());
    }

    /** A participant becomes an usher (the "usher" role is given, nothing else changes). */
    @Transactional
    public UsherResponse promote(Long adminId, Long userId) {
        userService.requireRole(adminId, Role.ADMIN);
        User user = userService.get(userId);
        if (user.getRole() == Role.USHER) {
            throw new ConflictException("This user is already an usher.");
        }
        if (user.getRole() != Role.PARTICIPANT) {
            throw new ConflictException("Only participants can become ushers.");
        }
        if (!user.isEmailVerified()) {
            throw new ConflictException("This user has not verified their email yet.");
        }
        user.setRole(Role.USHER);
        return UsherResponse.from(users.save(user), List.of());
    }

    // ---------- admin and organizer ----------

    /** Every usher account, so the organizer can pick who works at the event. */
    @Transactional(readOnly = true)
    public List<UsherResponse> allUshers(Long staffId) {
        User staff = userService.get(staffId);
        // admins and organizers only (requireRole also checks that the account is active)
        userService.requireRole(staffId, staff.getRole() == Role.ADMIN ? Role.ADMIN : Role.ORGANIZER);
        return users.findByRole(Role.USHER).stream()
                .map(this::toResponse)
                .toList();
    }

    // ---------- organizer ----------

    @Transactional(readOnly = true)
    public List<UsherResponse> ushersOfEvent(Long organizerId, Long eventId) {
        ownedEvent(organizerId, eventId);
        return assignments.findByEventIdOrderByAssignedAtAsc(eventId).stream()
                .map(a -> toResponse(userService.get(a.getUsherId())))
                .toList();
    }

    @Transactional
    public UsherResponse assign(Long organizerId, Long eventId, Long usherId) {
        ownedEvent(organizerId, eventId);
        User usher = userService.requireRole(usherId, Role.USHER);
        if (assignments.existsByEventIdAndUsherId(eventId, usherId)) {
            throw new ConflictException(usher.getFullName() + " already works at this event.");
        }
        assignments.save(new EventUsher(eventId, usherId, organizerId));
        return toResponse(usher);
    }

    @Transactional
    public void unassign(Long organizerId, Long eventId, Long usherId) {
        ownedEvent(organizerId, eventId);
        EventUsher assignment = assignments.findByEventIdAndUsherId(eventId, usherId)
                .orElseThrow(() -> new ResourceNotFoundException("This usher does not work at this event."));
        assignments.delete(assignment);
    }

    // ---------- helpers ----------

    private Event ownedEvent(Long organizerId, Long eventId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        return events.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }

    private UsherResponse toResponse(User usher) {
        List<Long> eventIds = assignments.findByUsherIdOrderByEventIdAsc(usher.getId()).stream()
                .map(EventUsher::getEventId)
                .toList();
        return UsherResponse.from(usher, eventIds);
    }
}
