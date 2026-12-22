package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.component.PeopleLogin;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@UiTest
@Timeout(60)
final class PeopleLoadingTest {
    @Test
    void loadingCannotAppearAsEmptyState(Page page, @User TestUser user) {
        List<Route> requests = hold(page, "GetFriends");
        PeoplePage people = new PeopleLogin(page).open(user);
        page.waitForCondition(() -> !requests.isEmpty());
        people.table().checkThatEmptyAbsent();
    }

    @ParameterizedTest
    @CsvSource({"GetFriends,light", "GetPeople,light", "GetInvitations,light", "GetOutcomeInvitations,light",
            "GetFriends,dark", "GetPeople,dark", "GetInvitations,dark", "GetOutcomeInvitations,dark"})
    void pendingRequestCannotHideLoadingIndicator(String operation, String theme, Page page, @User TestUser user) throws Exception {
        page.addInitScript("window.localStorage.setItem('mui-mode', '" + theme + "')");
        List<Route> requests = hold(page, operation);
        PeoplePage people = new PeopleLogin(page).open(user);
        switch (operation) {
            case "GetPeople" -> people.clickAllPeople();
            case "GetInvitations" -> people.clickIncomeInvitations();
            case "GetOutcomeInvitations" -> people.clickOutcomeInvitations();
            default -> people.clickFriends();
        }
        page.waitForCondition(() -> !requests.isEmpty());
        Path screenshot = Files.createDirectories(Path.of("build", "verification", "people-loading"))
                .resolve(operation + "-" + theme + "-" + TestConfig.viewportWidth() + ".png");
        page.screenshot(new Page.ScreenshotOptions().setPath(screenshot).setFullPage(true));
        people.table().checkThatLoading();
    }

    @Test
    void completedEmptyRequestCannotKeepLoading(Page page, @User TestUser user) {
        List<Route> requests = hold(page, "GetFriends");
        PeoplePage people = new PeopleLogin(page).open(user);
        page.waitForCondition(() -> !requests.isEmpty());
        requests.forEach(Route::resume);
        people.table().checkThatEmpty();
    }

    @Test
    void completedRequestCannotLosePreparedPeople(Page page, @User(friends = 1) TestUser user) {
        List<Route> requests = hold(page, "GetFriends");
        PeoplePage people = new PeopleLogin(page).open(user);
        page.waitForCondition(() -> !requests.isEmpty());
        requests.forEach(Route::resume);
        people.table().checkThatPeople(user.friends().stream().map(TestUser::username).toList());
    }

    @Test
    void refreshCannotHideCachedPeople(Page page, @User(friends = 1) TestUser user) {
        PeoplePage people = new PeopleLogin(page).open(user);
        people.table().checkThatPeople(user.friends().stream().map(TestUser::username).toList());
        List<Route> requests = hold(page, "GetFriends");
        people.searchPeople("");
        page.waitForCondition(() -> !requests.isEmpty());
        people.table().checkThatPeople(user.friends().stream().map(TestUser::username).toList());
    }

    private List<Route> hold(Page page, String operation) {
        List<Route> requests = new ArrayList<>();
        page.route("**/graphql", route -> {
            if (Optional.ofNullable(route.request().postData()).orElse("")
                    .matches("(?s).*\\\"operationName\\\"\\s*:\\s*\\\"" + operation + "\\\".*")) {
                requests.add(route);
            } else {
                route.resume();
            }
        });
        return requests;
    }
}
