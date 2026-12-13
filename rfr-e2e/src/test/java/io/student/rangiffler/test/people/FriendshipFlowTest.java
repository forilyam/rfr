package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static io.student.rangiffler.ui.component.Notification.FRIEND_DELETED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_ACCEPTED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_SENT;

@UiTest
@Timeout(90)
@DisplayName("Дружба пользователей в независимых браузерных сессиях")
final class FriendshipFlowTest {
    @Test
    @DisplayName("Пользователи отправляют приглашение, становятся друзьями и удаляют дружбу в отдельных сессиях")
    void usersCanCompleteFriendshipLifecycleInIndependentSessions(Page page, @User TestUser primary,
                                                                 @Session @User UserSession secondary) {
        PeoplePage sender = new LandingPage(page).open().clickLogin()
                .fillLoginForm(primary.username(), primary.password()).clickSignIn().clickPeople();
        sender.clickAllPeople().searchPeople(secondary.user().username()).clickAdd(secondary.user().username());
        sender.snackbar().checkThatShown(INVITATION_SENT);
        PeoplePage recipient = secondary.mainPage().clickPeople().clickIncomeInvitations()
                .checkUser(primary.username()).clickAccept(primary.username());
        recipient.snackbar().checkThatShown(INVITATION_ACCEPTED);
        recipient.clickFriends().checkUser(primary.username());
        sender.reload().checkUser(secondary.user().username()).clickRemove(secondary.user().username());
        sender.snackbar().checkThatShown(FRIEND_DELETED);
        sender.checkNoPeople();
        recipient.reload().checkNoPeople();
    }
}
