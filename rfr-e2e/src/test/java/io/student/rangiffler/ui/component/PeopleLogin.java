package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.PeoplePage;

public final class PeopleLogin {
    private final Page page;

    public PeopleLogin(Page page) {
        this.page = page;
    }

    @Step("Войти и открыть список людей: {user}")
    public PeoplePage open(TestUser user) {
        return new LandingPage(page).open().clickLogin()
                .fillLoginForm(user.username(), user.password()).clickSignIn().clickPeople();
    }
}
