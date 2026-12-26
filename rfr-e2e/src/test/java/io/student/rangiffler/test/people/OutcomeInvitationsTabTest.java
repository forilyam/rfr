package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static io.student.rangiffler.domain.FriendStatus.INVITATION_SENT;

@UiTest
@Timeout(90)
@DisplayName("Вкладка Outcome invitations")
final class OutcomeInvitationsTabTest {
    @Test
    @DisplayName("Показан приглашённый со статусом Waiting и кнопкой Cancel, друзья и отправители не показаны")
    void outcomeTabShowsPreparedInviteeWithWaitingAndCancel(Page page,
            @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user) {
        login(page, user).clickOutcomeInvitations()
                .checkUsers(user.outcomeInvitations().stream().map(TestUser::username).toList())
                .checkNoUser(user.friends().getFirst().username())
                .checkNoUser(user.incomeInvitations().getFirst().username())
                .table().row(user.outcomeInvitations().getFirst().username()).checkThatStatus(INVITATION_SENT);
    }

    @Test
    @DisplayName("Чужое исходящее приглашение не попадает в список")
    void outcomeTabDoesntShowOtherUsersInvitation(Page page, @User TestUser user,
                                                 @User(outcomeInvitations = 1) TestUser stranger) {
        login(page, user).clickOutcomeInvitations().checkNoPeople()
                .checkNoUser(stranger.username()).checkNoUser(stranger.outcomeInvitations().getFirst().username());
    }

    @Test
    @DisplayName("Без исходящих приглашений показано пустое состояние")
    void outcomeTabShowsEmptyStateWithoutInvitations(Page page, @User TestUser user) {
        login(page, user).clickOutcomeInvitations().checkNoPeople();
    }

    private PeoplePage login(Page page, TestUser user) {
        new LandingPage(page).open().clickLogin()
                .fillLoginForm(user.username(), user.password()).clickSignIn();
        return new PeoplePage(page).open();
    }
}
