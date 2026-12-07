package com.eventsapp.organizer.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.exception.ResourceNotFoundException;
import com.eventsapp.notification.service.NotificationService;
import com.eventsapp.organizer.dto.CategoryResponse;
import com.eventsapp.organizer.dto.EventMapper;
import com.eventsapp.organizer.dto.EventRequest;
import com.eventsapp.organizer.dto.EventResponse;
import com.eventsapp.organizer.dto.TicketRequest;
import com.eventsapp.organizer.model.ApprovalMode;
import com.eventsapp.organizer.model.Category;
import com.eventsapp.organizer.model.Event;
import com.eventsapp.organizer.model.EventStatus;
import com.eventsapp.organizer.model.TicketCategory;
import com.eventsapp.organizer.model.Venue;
import com.eventsapp.organizer.repository.CategoryRepository;
import com.eventsapp.organizer.repository.EventRepository;
import com.eventsapp.registration.service.SeatService;
import com.eventsapp.user.model.Organizer;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.OrganizerRepository;
import com.eventsapp.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All the event logic lives here: the organizer's events, sending them for approval, and the public list. */
@Service
public class EventService {

    private final EventRepository repository;
    private final CategoryRepository categories;
    private final UserService userService;
    private final NotificationService notifications;
    private final SeatService seats;
    private final OrganizerRepository organizerRepository;

    public EventService(EventRepository repository, CategoryRepository categories, UserService userService,
                        NotificationService notifications, SeatService seats,
                        OrganizerRepository organizerRepository) {
        this.repository = repository;
        this.categories = categories;
        this.userService = userService;
        this.notifications = notifications;
        this.seats = seats;
        this.organizerRepository = organizerRepository;
    }

    // ---------- organizer ----------

    /** A new event starts as DRAFT. Call submit() to send it to the admin. */
    @Transactional
    public EventResponse create(Long organizerId, EventRequest request) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        LocalDateTime now = LocalDateTime.now();
        if (request.startDateTime().isBefore(now)) {
            throw new BadRequestException("The event cannot start in the past.");
        }
        if (request.registrationDeadline().isBefore(now)) {
            throw new BadRequestException("The registration deadline cannot be in the past.");
        }
        Event event = new Event();
        event.setOrganizerId(organizerId);
        apply(event, request);
        return toResponse(repository.save(event));
    }

    /** Empty list = the page shows "No events yet" with the Create event button. */
    @Transactional(readOnly = true)
    public List<EventResponse> list(Long organizerId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        return repository.findByOrganizerIdOrderByStartDateTimeAsc(organizerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventResponse get(Long organizerId, Long eventId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        return toResponse(find(organizerId, eventId));
    }

    /** Only DRAFT or REVISION_REQUIRED events can be edited (a published event must not change without the admin). */
    @Transactional
    public EventResponse update(Long organizerId, Long eventId, EventRequest request) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        Event event = find(organizerId, eventId);
        event.requireEditable();
        apply(event, request);
        return toResponse(repository.save(event));
    }

    /** Send for admin approval: DRAFT / REVISION_REQUIRED -> PENDING_REVIEW, and all admins are notified. */
    @Transactional
    public EventResponse submit(Long organizerId, Long eventId) {
        User organizer = userService.requireRole(organizerId, Role.ORGANIZER);
        Event event = find(organizerId, eventId);
        event.submit();
        repository.save(event);
        notifications.sendToAllAdmins("New event request from " + organizer.getFullName()
                + ": \"" + event.getName() + "\" is waiting for review.");
        return toResponse(event);
    }

    @Transactional
    public void delete(Long organizerId, Long eventId) {
        userService.requireRole(organizerId, Role.ORGANIZER);
        Event event = find(organizerId, eventId);
        if (seats.hasRegistrations(eventId)) {
            throw new ConflictException("This event already has registrations and cannot be deleted.");
        }
        repository.delete(event);
    }

    // ---------- public (homepage / participants) ----------

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    /** Published events that have not finished yet. categoryId is an optional filter. */
    @Transactional(readOnly = true)
    public List<EventResponse> listPublished(Integer categoryId) {
        return repository.findByStatusAndEndDateTimeAfterOrderByStartDateTimeAsc(
                        EventStatus.PUBLISHED, LocalDateTime.now()).stream()
                .filter(e -> categoryId == null
                        || (e.getCategory() != null && categoryId.equals(e.getCategory().getId())))
                .map(this::toResponse)
                .toList();
    }

    /** One published event (the homepage details page). */
    @Transactional(readOnly = true)
    public EventResponse getPublished(Long eventId) {
        Event event = repository.findById(eventId)
                .filter(e -> e.getStatus() == EventStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
        return toResponse(event);
    }

    // ---------- shared helper (also used by AdminService) ----------

    /** Event + organizer name + how many tickets are left for each ticket category. */
    @Transactional(readOnly = true)
    public EventResponse toResponse(Event event) {
        String organizerName = userService.get(event.getOrganizerId()).getFullName();
        String organizationName = organizerRepository.findById(event.getOrganizerId())
                .map(Organizer::getOrganizationName).orElse(null);
        return EventMapper.toResponse(event, seats.reservedByCategory(event.getId()),
                organizerName, organizationName);
    }

    /** An organizer can only see and change his own events. */
    private Event find(Long organizerId, Long eventId) {
        return repository.findByIdAndOrganizerId(eventId, organizerId)
                .orElseThrow(() -> new ResourceNotFoundException("Event " + eventId + " was not found."));
    }

    /** Checks the business rules (the same rules as the CHECK constraints of the .sql file) and copies the data. */
    private void apply(Event event, EventRequest request) {
        if (!request.endDateTime().isAfter(request.startDateTime())) {
            throw new BadRequestException("The event must end after it starts.");
        }
        if (request.registrationDeadline().isAfter(request.startDateTime())) {
            throw new BadRequestException("The registration deadline must be before the event starts.");
        }

        Set<String> seenNames = new HashSet<>();
        for (TicketRequest ticket : request.tickets()) {
            if (!seenNames.add(ticket.name().trim().toLowerCase())) {
                throw new BadRequestException("Ticket category \"" + ticket.name().trim() + "\" is used more than once.");
            }
        }

        Category category = null;
        if (request.categoryId() != null) {
            category = categories.findById(request.categoryId())
                    .orElseThrow(() -> new BadRequestException("Category " + request.categoryId() + " does not exist."));
        }

        Set<String> facilities = new LinkedHashSet<>();
        if (request.facilities() != null) {
            for (String facility : request.facilities()) {
                if (facility == null || facility.isBlank()) continue;
                String clean = facility.trim();
                if (clean.length() > 100) {
                    throw new BadRequestException("A facility name is too long (max 100 characters).");
                }
                facilities.add(clean);
            }
        }

        event.setName(request.name().trim());
        event.setCategory(category);
        event.setImagePath(request.imagePath());
        event.setStartDateTime(request.startDateTime());
        event.setEndDateTime(request.endDateTime());
        event.setRegistrationDeadline(request.registrationDeadline());
        event.setAbout(request.about().trim());
        event.setApprovalMode(request.approvalMode() == null ? ApprovalMode.AUTOMATIC : request.approvalMode());
        event.setVenue(new Venue(
                request.venue().name().trim(),
                request.venue().location().trim(),
                request.venue().imagePath()));

        syncTickets(event, request.tickets());
        event.setCapacity(event.sumTicketCapacity());

        event.getFacilities().clear();
        event.getFacilities().addAll(facilities);
    }

    /**
     * Updates the ticket categories by name: same name = same ticket (price and capacity change),
     * new name = new ticket. The order of the list is saved too (it is the order buyers see).
     * A ticket that already has registrations cannot be removed,
     * and its capacity cannot go below the tickets already reserved.
     */
    private void syncTickets(Event event, List<TicketRequest> requested) {
        Map<Long, Integer> reserved = event.getId() == null ? Map.of() : seats.reservedByCategory(event.getId());

        Map<String, TicketCategory> existing = new LinkedHashMap<>();
        for (TicketCategory t : event.getTickets()) {
            existing.put(t.getName().trim().toLowerCase(), t);
        }

        int position = 0;
        for (TicketRequest r : requested) {
            String name = r.name().trim();
            BigDecimal price = r.price().setScale(2, RoundingMode.HALF_UP);
            TicketCategory ticket = existing.remove(name.toLowerCase());
            if (ticket == null) {
                ticket = new TicketCategory(name, price, r.capacity());
                ticket.setEvent(event);
                event.getTickets().add(ticket);
            } else {
                int alreadyReserved = reserved.getOrDefault(ticket.getId(), 0);
                if (r.capacity() < alreadyReserved) {
                    throw new ConflictException("Ticket \"" + name + "\" already has " + alreadyReserved
                            + " reserved tickets, so its capacity cannot be lower than that.");
                }
                ticket.setName(name);
                ticket.setPrice(price);
                ticket.setCapacity(r.capacity());
            }
            ticket.setPosition(position++);

            // optional settings
            String description = r.description() == null ? null : r.description().trim();
            ticket.setDescription(description == null || description.isEmpty() ? null : description);
            if (r.saleStart() != null && r.saleEnd() != null && !r.saleEnd().isAfter(r.saleStart())) {
                throw new BadRequestException("Ticket \"" + name + "\": the sale end must be after the sale start.");
            }
            ticket.setSaleStart(r.saleStart());
            ticket.setSaleEnd(r.saleEnd());
            ticket.setMaxPerOrder(r.maxPerOrder());
            ticket.setPaused(Boolean.TRUE.equals(r.paused()));
        }

        for (TicketCategory removed : existing.values()) {
            if (seats.hasRegistrations(event.getId())) {
                throw new ConflictException("Ticket \"" + removed.getName()
                        + "\" cannot be removed because this event already has registrations.");
            }
            event.getTickets().remove(removed);
        }
    }
}