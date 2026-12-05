package com.eventsapp.history.filter;

import com.eventsapp.history.service.UserHistoryService;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the user history without touching any controller or service of the project.
 * After every /api request it looks at the URL (the project puts the user id in the URL), finds out which
 * action it was and saves one row in user_history. A problem while saving never breaks the real request.
 * Only the email is read from a login request: the password is never stored.
 */
@Component
public class UserHistoryFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(UserHistoryFilter.class);

    /** One known action: HTTP method + URL pattern. {eid}, {rid}, {target} in the text are filled from the URL. */
    private record Rule(String method, Pattern pattern, String action, String text) {
    }

    private static final String PARTICIPANT = "/api/participants/(?<uid>\\d+)";
    private static final String ORGANIZER = "/api/organizers/(?<uid>\\d+)";
    private static final String ADMIN = "/api/admin/(?<uid>\\d+)";
    private static final String USER = "/api/users/(?<uid>\\d+)";

    private static final List<Rule> RULES = List.of(
            // everybody
            rule("PUT", USER + "/profile", "PROFILE_UPDATED", "Updated his profile"),
            rule("GET", USER + "/notifications", "VIEWED_NOTIFICATIONS", "Opened the notifications"),
            rule("POST", USER + "/notifications/read-all", "NOTIFICATIONS_MARKED_READ", "Marked all notifications as read"),

            // participant
            rule("GET", PARTICIPANT + "/registrations", "VIEWED_MY_TICKETS", "Opened my tickets"),
            rule("POST", PARTICIPANT + "/registrations", "REGISTERED_FOR_EVENT", "Registered for an event"),
            rule("POST", PARTICIPANT + "/registrations/(?<rid>\\d+)/cancel", "CANCELLED_REGISTRATION", "Cancelled registration #{rid}"),

            // organizer
            rule("GET", ORGANIZER + "/events", "VIEWED_MY_EVENTS", "Opened the list of my events"),
            rule("POST", ORGANIZER + "/events", "EVENT_CREATED", "Created a new event"),
            rule("GET", ORGANIZER + "/events/(?<eid>\\d+)", "VIEWED_EVENT", "Opened event #{eid}"),
            rule("PUT", ORGANIZER + "/events/(?<eid>\\d+)", "EVENT_UPDATED", "Edited event #{eid}"),
            rule("POST", ORGANIZER + "/events/(?<eid>\\d+)/submit", "EVENT_SUBMITTED", "Submitted event #{eid} for review"),
            rule("DELETE", ORGANIZER + "/events/(?<eid>\\d+)", "EVENT_DELETED", "Deleted event #{eid}"),
            rule("GET", ORGANIZER + "/stats", "VIEWED_STATS", "Opened the organizer statistics"),
            rule("GET", ORGANIZER + "/events/(?<eid>\\d+)/registrations", "VIEWED_EVENT_REGISTRATIONS", "Opened the registrations of event #{eid}"),
            rule("POST", ORGANIZER + "/registrations/(?<rid>\\d+)/approve", "REGISTRATION_APPROVED", "Approved registration #{rid}"),
            rule("POST", ORGANIZER + "/registrations/(?<rid>\\d+)/reject", "REGISTRATION_REJECTED", "Rejected registration #{rid}"),
            rule("POST", ORGANIZER + "/events/(?<eid>\\d+)/check-in", "CHECKED_IN_ATTENDEE", "Checked in a ticket at event #{eid}"),

            // admin
            rule("GET", ADMIN + "/events", "VIEWED_EVENTS_FOR_REVIEW", "Opened the events list"),
            rule("GET", ADMIN + "/events/(?<eid>\\d+)", "VIEWED_EVENT", "Opened event #{eid}"),
            rule("GET", ADMIN + "/events/(?<eid>\\d+)/reviews", "VIEWED_EVENT_REVIEWS", "Opened the reviews of event #{eid}"),
            rule("POST", ADMIN + "/events/(?<eid>\\d+)/approve", "EVENT_APPROVED", "Approved event #{eid}"),
            rule("POST", ADMIN + "/events/(?<eid>\\d+)/reject", "EVENT_REJECTED", "Rejected event #{eid}"),
            rule("POST", ADMIN + "/events/(?<eid>\\d+)/request-revision", "EVENT_REVISION_REQUESTED", "Asked for changes on event #{eid}"),
            rule("POST", ADMIN + "/events/(?<eid>\\d+)/unpublish", "EVENT_UNPUBLISHED", "Unpublished event #{eid}"),
            rule("GET", ADMIN + "/users", "VIEWED_USERS", "Opened the users list"),
            rule("PUT", ADMIN + "/users/(?<target>\\d+)/active", "USER_ACTIVATION_CHANGED", "Activated or deactivated user #{target}"),
            rule("GET", ADMIN + "/organizers", "VIEWED_ORGANIZERS", "Opened the organizers list"),
            rule("POST", ADMIN + "/organizers", "ORGANIZER_CREATED", "Created an organizer account"),
            rule("GET", ADMIN + "/reports", "VIEWED_REPORTS", "Opened the reports")
    );

    /** Any other changing request (POST/PUT/DELETE) that has a user id in the URL is still saved as OTHER_ACTION. */
    private static final Pattern ANY_USER_URL =
            Pattern.compile("^/api/(admin|organizers|participants|users)/(?<uid>\\d+)(/.*)?$");

    private final UserHistoryService history;
    private final UserRepository users;
    private final ObjectMapper mapper;

    public UserHistoryFilter(UserHistoryService history, UserRepository users, ObjectMapper mapper) {
        this.history = history;
        this.users = users;
        this.mapper = mapper;
    }

    private static Rule rule(String method, String regex, String action, String text) {
        return new Rule(method, Pattern.compile("^" + regex + "$"), action, text);
    }

    /** Only the API, and never the history pages themselves (otherwise looking at the history would fill it). */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return !uri.startsWith("/api/") || uri.contains("/history");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = cleanPath(request.getRequestURI());
        String method = request.getMethod();
        boolean post = "POST".equals(method);
        boolean login = post && path.equals("/api/auth/login");

        // The body is only copied for POST answers (small JSON) and for the login request (to read the email).
        HttpServletRequest req = login ? new ContentCachingRequestWrapper(request, 4096) : request;
        ContentCachingResponseWrapper res = post ? new ContentCachingResponseWrapper(response) : null;
        try {
            chain.doFilter(req, res != null ? res : response);
        } finally {
            try {
                save(req, res != null ? res : response, res, path, method, login);
            } catch (Exception ex) {
                log.warn("User history was not saved for {} {}: {}", method, path, ex.getMessage());
            }
            if (res != null) {
                res.copyBodyToResponse();
            }
        }
    }

    private void save(HttpServletRequest request, HttpServletResponse response, ContentCachingResponseWrapper wrapped,
                      String path, String method, boolean login) {
        int status = response.getStatus();
        JsonNode answer = wrapped == null ? null : readJson(wrapped.getContentAsByteArray());

        if (login) {
            saveLogin(request, status, answer, path, method);
            return;
        }
        if ("POST".equals(method) && (path.equals("/api/auth/signup") || path.equals("/api/auth/register"))) {
            if (status < 400 && answer != null && answer.hasNonNull("id")) {
                store(answer.get("id").asLong(), "SIGNUP", "Created a new account", request, path, method, status);
            }
            return;
        }

        for (Rule rule : RULES) {
            if (!rule.method().equals(method)) continue;
            Matcher m = rule.pattern().matcher(path);
            if (m.matches()) {
                String text = fill(rule.text(), m);
                if (status < 400) {
                    text += detail(rule.action(), answer);
                }
                store(Long.parseLong(m.group("uid")), rule.action(), text, request, path, method, status);
                return;
            }
        }

        if (method.equals("POST") || method.equals("PUT") || method.equals("DELETE") || method.equals("PATCH")) {
            Matcher m = ANY_USER_URL.matcher(path);
            if (m.matches()) {
                store(Long.parseLong(m.group("uid")), "OTHER_ACTION", method + " " + path, request, path, method, status);
            }
        }
    }

    private void saveLogin(HttpServletRequest request, int status, JsonNode answer, String path, String method) {
        if (status < 400 && answer != null && answer.hasNonNull("id")) {
            String role = answer.path("role").asText("");
            store(answer.get("id").asLong(), "LOGIN", "Logged in" + (role.isEmpty() ? "" : " as " + role),
                    request, path, method, status);
            return;
        }
        // Wrong password (401) or deactivated account (403): only saved when the email belongs to a real user.
        if ((status == 401 || status == 403) && request instanceof ContentCachingRequestWrapper cached) {
            JsonNode body = readJson(cached.getContentAsByteArray());
            String email = body == null ? "" : body.path("email").asText("").trim();
            if (email.isEmpty()) return;
            Optional<User> user = users.findByEmailIgnoreCase(email);
            user.ifPresent(u -> store(u.getId(), "LOGIN_FAILED",
                    status == 403 ? "Login blocked: the account is deactivated" : "Failed login: wrong password",
                    request, path, method, status));
        }
    }

    /** Saves one row if the user id really exists. */
    private void store(Long userId, String action, String text, HttpServletRequest request,
                       String path, String method, int status) {
        users.findById(userId).ifPresent(user -> {
            String description = status < 400 ? text : text + " (FAILED, HTTP " + status + ")";
            history.record(user.getId(), user.getRole(), action, description, method, path, status,
                    clientIp(request), request.getHeader("User-Agent"));
        });
    }

    /** Adds the event name (when the answer has one) to the text, for example: Registered for an event - "Rock Night". */
    private String detail(String action, JsonNode answer) {
        if (answer == null) return "";
        String name = answer.path("eventName").asText("");
        if (name.isEmpty() && action.equals("EVENT_CREATED")) {
            name = answer.path("name").asText("");
        }
        String ticket = answer.path("ticketCode").asText("");
        StringBuilder sb = new StringBuilder();
        if (!name.isEmpty()) sb.append(" - \"").append(name).append("\"");
        if (!ticket.isEmpty()) sb.append(" (ticket ").append(ticket).append(")");
        return sb.toString();
    }

    private String fill(String text, Matcher m) {
        for (String name : new String[]{"eid", "rid", "target"}) {
            String value = group(m, name);
            if (value != null) {
                text = text.replace("{" + name + "}", value);
            }
        }
        return text;
    }

    private String group(Matcher m, String name) {
        try {
            return m.group(name);
        } catch (IllegalArgumentException noSuchGroup) {
            return null;
        }
    }

    private JsonNode readJson(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return null;
        try {
            return mapper.readTree(bytes);
        } catch (IOException ex) {
            return null;
        }
    }

    private String cleanPath(String uri) {
        return uri.length() > 1 && uri.endsWith("/") ? uri.substring(0, uri.length() - 1) : uri;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
