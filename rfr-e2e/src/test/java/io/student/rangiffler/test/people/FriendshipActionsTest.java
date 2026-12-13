package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.component.PeopleLogin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static io.student.rangiffler.ui.component.Notification.FRIEND_DELETED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_ACCEPTED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_CANCELLED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_DECLINED;
import static io.student.rangiffler.ui.component.Notification.INVITATION_SENT;

@UiTest
@Timeout(90)
@DisplayName("Атомарные действия дружбы в двух сессиях")
final class FriendshipActionsTest {
    @Test
    @DisplayName("Отправленное приглашение видно получателю во входящих")
    void sentInvitationCannotBeMissingFromRecipientInbox(Page page, @User TestUser sender,
                                                         @Session @User UserSession recipient) {
        new PeopleLogin(page).open(sender).clickAllPeople().searchPeople(recipient.user().username())
                .clickAdd(recipient.user().username()).checkThatNotification(INVITATION_SENT);
        recipient.mainPage().clickPeople().clickIncomeInvitations().table()
                .checkThatPeople(List.of(sender.username()));
    }

    @Test
    @DisplayName("Принятие приглашения добавляет получателя в друзья отправителя")
    void acceptedInvitationCannotLeaveSenderWithoutFriend(Page page,
                                                          @Session @User(outcomeInvitations = 1) UserSession sender) {
        TestUser recipient = sender.user().outcomeInvitations().getFirst();
        new PeopleLogin(page).open(recipient).clickIncomeInvitations().clickAccept(sender.user().username())
                .checkThatNotification(INVITATION_ACCEPTED);
        sender.mainPage().clickPeople().table().checkThatPeople(List.of(recipient.username()));
    }

    @Test
    @DisplayName("Отклонение приглашения очищает исходящие отправителя")
    void declinedInvitationCannotRemainInSenderOutbox(Page page,
                                                       @Session @User(outcomeInvitations = 1) UserSession sender) {
        new PeopleLogin(page).open(sender.user().outcomeInvitations().getFirst()).clickIncomeInvitations()
                .clickDecline(sender.user().username()).checkThatNotification(INVITATION_DECLINED);
        sender.mainPage().clickPeople().clickOutcomeInvitations().table().checkThatEmpty();
    }

    @Test
    @DisplayName("Отмена исходящей заявки очищает входящие приглашённого")
    void cancelledInvitationLeavesAddressee(Page page,
                                            @Session @User(outcomeInvitations = 1) UserSession alice) {
        TestUser addressee = alice.user().outcomeInvitations().getFirst();
        alice.mainPage().clickPeople().clickOutcomeInvitations().clickCancel(addressee.username())
                .checkThatNotification(INVITATION_CANCELLED);
        new PeopleLogin(page).open(addressee).clickIncomeInvitations().table()
                .checkThatPeople(List.of(alice.user().username()));
    }

    @Test
    @DisplayName("Удаление дружбы инициатором очищает друзей другой стороны")
    void requesterRemovalCannotLeaveAddresseeAsFriend(Page page,
                                                       @Session @User(friends = 1) UserSession requester) {
        TestUser addressee = requester.user().friends().getFirst();
        requester.mainPage().clickPeople().clickRemove(addressee.username()).checkThatNotification(FRIEND_DELETED);
        new PeopleLogin(page).open(addressee).table().checkThatEmpty();
    }

    @Test
    @DisplayName("Удаление дружбы второй стороной очищает друзей инициатора")
    void addresseeRemovalCannotLeaveRequesterAsFriend(Page page,
                                                       @Session @User(friends = 1) UserSession requester) {
        new PeopleLogin(page).open(requester.user().friends().getFirst()).clickRemove(requester.user().username())
                .checkThatNotification(FRIEND_DELETED);
        requester.mainPage().clickPeople().table().checkThatEmpty();
    }
}
