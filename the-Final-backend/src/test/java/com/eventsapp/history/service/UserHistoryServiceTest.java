package com.eventsapp.history.service;

import com.eventsapp.common.exception.ForbiddenException;
import com.eventsapp.history.dto.HistoryPageResponse;
import com.eventsapp.history.model.UserHistory;
import com.eventsapp.history.repository.UserHistoryRepository;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.UserRepository;
import com.eventsapp.user.service.UserService;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UNIT TEST (database faked with Mockito) - reading the activity history: who can see what, filters and pages. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserHistoryServiceTest {

    private static final Long USER_ID = 20L;
    private static final Long ADMIN_ID = 1L;

    @Mock UserHistoryRepository history;
    @Mock UserRepository users;
    @Mock UserService userService;

    @InjectMocks UserHistoryService service;

    @BeforeEach
    void setUp() {
        Page<UserHistory> page = new PageImpl<>(List.of(new UserHistory(USER_ID, Role.PARTICIPANT, "LOGIN",
                "Logged in as PARTICIPANT", "POST", "/api/auth/login", 200, "127.0.0.1", "Chrome")));
        when(history.findByUserId(any(), any())).thenReturn(page);
        when(history.findByUserIdAndAction(any(), any(), any())).thenReturn(page);
        when(history.findByAction(any(), any())).thenReturn(page);
        when(history.findAll(any(Pageable.class))).thenReturn(page);

        User layla = new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        ReflectionTestUtils.setField(layla, "id", USER_ID);
        when(users.findAllById(any())).thenReturn(List.of(layla));
    }

    private Pageable pageAsked(int page, int size) {
        service.getOwnHistory(USER_ID, null, page, size);
        ArgumentCaptor<Pageable> asked = ArgumentCaptor.forClass(Pageable.class);
        verify(history).findByUserId(eq(USER_ID), asked.capture());
        return asked.getValue();
    }

    @Test
    @DisplayName("My activity shows only my rows, with my name")
    void ownHistory() {
        HistoryPageResponse page = service.getOwnHistory(USER_ID, null, 0, 20);

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).userName()).isEqualTo("Layla Shaheen");
        verify(history, never()).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("The action filter ignores spaces and capital letters")
    void actionFilter() {
        service.getOwnHistory(USER_ID, " login ", 0, 20);

        verify(history).findByUserIdAndAction(eq(USER_ID), eq("LOGIN"), any());
    }

    @Test
    @DisplayName("The admin sees everybody's history")
    void adminSeesAll() {
        service.getForAdmin(ADMIN_ID, null, null, 0, 20);

        verify(history).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("Someone who isn't an admin is refused (403) and nothing is read")
    void notAdmin() {
        when(userService.requireRole(USER_ID, Role.ADMIN)).thenThrow(new ForbiddenException("Admins only."));

        assertThatThrownBy(() -> service.getForAdmin(USER_ID, null, null, 0, 20)).isInstanceOf(ForbiddenException.class);
        verify(history, never()).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("Boundary: a page has at most 100 rows")
    void biggestPage() {
        assertThat(pageAsked(0, 101).getPageSize()).isEqualTo(100);
    }

    @Test
    @DisplayName("Boundary: size 0 and a negative page become size 1 and page 0")
    void smallestPage() {
        Pageable asked = pageAsked(-1, 0);

        assertThat(asked.getPageSize()).isEqualTo(1);
        assertThat(asked.getPageNumber()).isEqualTo(0);
    }

    @Test
    @DisplayName("Boundary: status 399 counts as success, 400 as failed; long texts are cut to fit the table")
    void rowRules() {
        assertThat(row(399, "ok").isSuccess()).isTrue();
        assertThat(row(400, "ok").isSuccess()).isFalse();
        assertThat(row(200, "a".repeat(501)).getDescription()).hasSize(500);
    }

    private static UserHistory row(int status, String description) {
        return new UserHistory(USER_ID, Role.PARTICIPANT, "LOGIN", description, "POST", "/api/auth/login",
                status, "127.0.0.1", "Chrome");
    }
}
