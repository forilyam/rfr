package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@UiTest
@Timeout(90)
@DisplayName("Изоляция гостя между браузерными контекстами")
final class GuestIsolationTest {
    @Test
    @DisplayName("Вход в основном контексте сохраняет гостевую сессию")
    void loginCannotSignInGuestContext(Page page, @User TestUser user, @Session GuestSession guest) {
        new LandingPage(page).open().clickLogin()
                .fillLoginForm(user.username(), user.password()).clickSignIn();
        guest.landingPage().open().checkThatLoginAvailable();
    }
}
