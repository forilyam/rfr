package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.component.PeopleLogin;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.UUID;

import static io.student.rangiffler.domain.FriendStatus.NOT_FRIEND;
import static io.student.rangiffler.domain.Notification.INVITATION_NOT_SENT;
import static org.junit.jupiter.api.Assertions.assertAll;

@UiTest
@Timeout(90)
@DisplayName("Ошибки отправки приглашения в друзья")
final class FriendshipActionErrorTest {
    @Test
    @DisplayName("BAD_REQUEST показывает текст сервера и не меняет статус пользователя")
    void badRequestShowsServerText(Page page, GqlStubs stubs, @User TestUser erin, @User TestUser frank) {
        String text = "Invitation to " + frank.username() + " refused " + UUID.randomUUID();
        stubs.error("FriendshipAction", "BAD_REQUEST", text);
        PeoplePage people = new PeopleLogin(page).open(erin).clickAllPeople().searchPeople(frank.username())
                .clickAdd(frank.username());
        assertAll("Ошибка BAD_REQUEST должна показать " + text + " и сохранить статус NOT_FRIEND для " + frank.username(),
                () -> people.checkThatNotification(text),
                () -> people.table().row(frank.username()).checkThatStatus(NOT_FRIEND));
    }

    @Test
    @DisplayName("INTERNAL_ERROR показывает общий текст фронта и не меняет статус пользователя")
    void internalErrorShowsFrontText(Page page, GqlStubs stubs, @User TestUser grace, @User TestUser heidi) {
        String text = "Invitation to " + heidi.username() + " refused " + UUID.randomUUID();
        stubs.error("FriendshipAction", "INTERNAL_ERROR", text);
        PeoplePage people = new PeopleLogin(page).open(grace).clickAllPeople().searchPeople(heidi.username())
                .clickAdd(heidi.username());
        assertAll("Ошибка INTERNAL_ERROR должна показать " + INVITATION_NOT_SENT + " и сохранить статус NOT_FRIEND для " + heidi.username(),
                () -> people.checkThatNotification(INVITATION_NOT_SENT),
                () -> people.table().row(heidi.username()).checkThatStatus(NOT_FRIEND));
    }
}
