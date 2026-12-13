package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

@UiTest
@Timeout(90)
@DisplayName("Изоляция выхода между браузерными контекстами")
final class LogoutIsolationTest {
    @Test
    @DisplayName("Выход в одном контексте сохраняет вход в другом")
    void logoutKeepsOtherContextSignedIn(Page page, @Session @User(friends = 1) UserSession bob) {
        TestUser friend = bob.user().friends().getFirst();
        new LandingPage(page).open().clickLogin()
                .fillLoginForm(bob.user().username(), bob.user().password()).clickSignIn()
                .clickLogout().checkThatLoginAvailable();
        bob.mainPage().clickPeople().table().checkThatPeople(List.of(friend.username(), bob.user().username()));
    }
}
