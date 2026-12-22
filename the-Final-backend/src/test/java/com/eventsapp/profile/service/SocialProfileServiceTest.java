package com.eventsapp.profile.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.organizer.service.FileStorageService;
import com.eventsapp.profile.dto.ProfileSettingsRequest;
import com.eventsapp.profile.dto.PublicProfileResponse;
import com.eventsapp.testsupport.FakeJdbc;
import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import com.eventsapp.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UNIT TEST (database faked) - the profile page: private profiles, badges,
 * and the limits of the bio and favourite categories.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SocialProfileServiceTest {

    private static final Long USER_ID = 20L;

    @Mock UserService users;
    @Mock FileStorageService storage;

    private final FakeJdbc jdbc = new FakeJdbc();
    private SocialProfileService service;

    @BeforeEach
    void setUp() {
        service = new SocialProfileService(jdbc, users, storage);
        User layla = new User("Layla Shaheen", "layla@eventhub.com", "hash", Role.PARTICIPANT, null, null);
        ReflectionTestUtils.setField(layla, "id", USER_ID);
        when(users.get(USER_ID)).thenReturn(layla);
        jdbc.answer("SELECT name FROM categories", List.of("Music", "Technology", "Sports", "Art", "Food", "Comedy"));
    }

    private void savedSettings(boolean isPrivate) {
        jdbc.answer("SELECT * FROM user_profiles",
                List.of(Map.of("bio", "I love concerts", "favorite_categories", "Music,Art", "is_private", isPrivate)));
    }

    /** Events the user went to, one for each category in the list. */
    private void attended(String... categories) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String category : categories) {
            rows.add(Map.of("id", rows.size() + 1L, "name", "Event " + (rows.size() + 1), "category", category));
        }
        jdbc.answer("r.checked_in_at IS NOT NULL", rows);
    }

    private boolean earned(String badge) {
        return service.get(USER_ID, USER_ID).badges().stream()
                .filter(b -> b.id().equals(badge)).findFirst().orElseThrow().earned();
    }

    private static ProfileSettingsRequest settings(String bio, String... categories) {
        return new ProfileSettingsRequest(bio, List.of(categories), false);
    }

    // ---------- reading ----------

    @Test
    @DisplayName("A public profile shows the bio and favourite categories to everyone")
    void publicProfile() {
        savedSettings(false);

        PublicProfileResponse profile = service.get(USER_ID, null);

        assertThat(profile.hidden()).isFalse();
        assertThat(profile.bio()).isEqualTo("I love concerts");
        assertThat(profile.favoriteCategories()).isEqualTo(List.of("Music", "Art"));
    }

    @Test
    @DisplayName("A private profile hides everything except the name from other people")
    void privateProfileForOthers() {
        savedSettings(true);
        attended("Music");

        PublicProfileResponse profile = service.get(USER_ID, 99L);

        assertThat(profile.hidden()).isTrue();
        assertThat(profile.name()).isEqualTo("Layla Shaheen");
        assertThat(profile.bio()).isNull();
        assertThat(profile.attended()).isEmpty();
        assertThat(profile.stats().attended()).isEqualTo(0);
    }

    @Test
    @DisplayName("The owner still sees her whole private profile")
    void privateProfileForOwner() {
        savedSettings(true);
        attended("Music");

        PublicProfileResponse profile = service.get(USER_ID, USER_ID);

        assertThat(profile.hidden()).isFalse();
        assertThat(profile.attended()).hasSize(1);
    }

    @Test
    @DisplayName("A new user has no badges yet")
    void noBadges() {
        assertThat(service.get(USER_ID, USER_ID).badges().stream().anyMatch(PublicProfileResponse.Badge::earned)).isFalse();
    }

    @Test
    @DisplayName("Boundary: the Regular badge needs 5 events, 4 are not enough")
    void regularBadge() {
        attended("Music", "Music", "Art", "Art");
        assertThat(earned("first-event")).isTrue();
        assertThat(earned("regular")).isFalse();

        attended("Music", "Music", "Art", "Art", "Art");
        assertThat(earned("regular")).isTrue();
    }

    @Test
    @DisplayName("Music lover needs 3 music events; Explorer needs 3 different categories")
    void categoryBadges() {
        attended("Music", "Music", "Music");
        assertThat(earned("music-lover")).isTrue();
        assertThat(earned("explorer")).isFalse();

        attended("Music", "Art", "Sports");
        assertThat(earned("music-lover")).isFalse();
        assertThat(earned("explorer")).isTrue();
    }

    // ---------- changing ----------

    @Test
    @DisplayName("Saving trims the bio and removes repeated categories")
    void saveSettings() {
        service.update(USER_ID, settings("  Hello  ", "Music", "Music", "Art"));

        assertThat(jdbc.updates("INSERT INTO user_profiles").get(0).args())
                .isEqualTo(List.of(USER_ID, "Hello", "Music,Art", false));
    }

    @Test
    @DisplayName("Boundary: a bio of 160 characters is accepted, 161 is refused")
    void bioLimit() {
        service.update(USER_ID, settings("a".repeat(160)));
        assertThat(jdbc.updates("INSERT INTO user_profiles")).hasSize(1);

        assertThatThrownBy(() -> service.update(USER_ID, settings("a".repeat(161))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("160 characters");
    }

    @Test
    @DisplayName("Boundary: 5 favourite categories are accepted, 6 are refused; unknown ones too")
    void categoryLimit() {
        service.update(USER_ID, settings(null, "Music", "Technology", "Sports", "Art", "Food"));
        assertThat(jdbc.updates("INSERT INTO user_profiles")).hasSize(1);

        assertThatThrownBy(() -> service.update(USER_ID,
                settings(null, "Music", "Technology", "Sports", "Art", "Food", "Comedy")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("at most 5");
        assertThatThrownBy(() -> service.update(USER_ID, settings(null, "Chess")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Unknown category: Chess");
    }

    @Test
    @DisplayName("Only an avatar or a banner can be uploaded; anything else is refused before the file is stored")
    void pictures() {
        when(storage.store(any())).thenReturn("/uploads/me.png");

        assertThat(service.savePicture(USER_ID, "avatar", null)).isEqualTo("/uploads/me.png");
        assertThat(jdbc.updates("(user_id, avatar_path)")).hasSize(1);
        assertThatThrownBy(() -> service.removePicture(USER_ID, "password_hash"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("An unknown picture type never reaches the file storage")
    void unknownPicture() {
        assertThatThrownBy(() -> service.savePicture(USER_ID, "cover", null)).isInstanceOf(BadRequestException.class);
        verify(storage, never()).store(any());
    }
}
