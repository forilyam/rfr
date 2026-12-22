package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.ApiProfile;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.SessionExtension;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Timeout(190)
final class SessionExtensionTest {
    @ParameterizedTest
    @ValueSource(classes = {GuestSessionCase.class, UserSessionCase.class, MixedSessionCase.class, WithoutSessionCase.class})
    void validSessionPreparationCannotPreventBody(Class<?> target) throws Exception {
        EngineExecutionResults execution = run(target);
        assertThat("A valid session cannot reach its test body", execution.testEvents().succeeded().count(), is(2L));
    }

    @ParameterizedTest
    @ValueSource(classes = {GuestSessionCase.class, UserSessionCase.class, MixedSessionCase.class,
            FailedSessionCase.class, MissingSessionUserCase.class, UnexpectedSessionUserCase.class, WithoutSessionCase.class})
    void completedScenarioDoesntLeaveAdditionalContext(Class<?> target) throws Exception {
        EngineExecutionResults execution = run(target);
        assertThat("A completed scenario retains an additional browser context", reports(execution).stream()
                .filter(entry -> entry.containsKey("remaining")).map(entry -> entry.get("remaining")).toList(),
                is(List.of("1")));
    }

    @Test
    void guestSessionDoesntReusePrimaryContext() throws Exception {
        EngineExecutionResults execution = run(GuestSessionCase.class);
        assertThat("A guest session reuses the primary context", reports(execution).stream()
                .filter(entry -> entry.containsKey("contexts")).map(entry -> entry.get("contexts")).toList(),
                is(List.of("2")));
    }

    @ParameterizedTest
    @ValueSource(classes = {UserSessionCase.class, MixedSessionCase.class, FailedSessionCase.class})
    void sessionUserExistsDuringBodyAndDoesntRemainAfterBody(Class<?> target) throws Exception {
        EngineExecutionResults execution = run(target);
        List<Map<String, String>> users = reports(execution).stream().filter(entry -> entry.containsKey("username")).toList();
        assertThat("A session user is absent during the body or remains after cleanup", users.stream().map(entry -> List.of(
                        entry.get("account"), entry.get("profile"),
                        new AuthAccount(new TestUser(entry.get("username"), "unused-59")).exist(),
                        new ApiProfile(entry.get("username")).exist())).toList(),
                is(target == MixedSessionCase.class
                        ? List.of(List.of("true", "true", false, false), List.of("true", "true", false, false))
                        : List.of(List.of("true", "true", false, false))));
    }

    @Test
    void primaryAndSessionUsersDontShareAccount() throws Exception {
        EngineExecutionResults execution = run(MixedSessionCase.class);
        assertThat("The primary user and session user share an account", reports(execution).stream()
                .filter(entry -> entry.containsKey("username")).map(entry -> entry.get("username")).distinct().count(), is(2L));
    }

    @Test
    void preparedSessionCannotHideBodyFailure() throws Exception {
        EngineExecutionResults execution = run(FailedSessionCase.class);
        assertThat("Session preparation hides the intended body failure", execution.testEvents().failed()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getMessage()).toList(),
                is(List.of("Session probe body failed")));
    }

    @Test
    void missingUserAnnotationCannotCreateUserSession() throws Exception {
        EngineExecutionResults execution = run(MissingSessionUserCase.class);
        assertThat("A user session without @User lacks a clear configuration error", execution.testEvents().failed()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getMessage()
                        .contains("requires @User")).toList(), is(List.of(true)));
    }

    @Test
    void guestSessionCannotAcceptUserAnnotation() throws Exception {
        EngineExecutionResults execution = run(UnexpectedSessionUserCase.class);
        assertThat("A guest session with @User lacks a clear configuration error", execution.testEvents().failed()
                .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getMessage()
                        .contains("cannot use @User")).toList(), is(List.of(true)));
    }

    @Test
    void invalidGuestSessionDoesntLeavePreparedUser() throws Exception {
        EngineExecutionResults execution = run(UnexpectedSessionUserCase.class);
        assertThat("An invalid guest session retains its prepared user", reports(execution).stream()
                .filter(entry -> entry.containsKey("username")).map(entry -> List.of(
                        entry.get("account"), entry.get("profile"),
                        new AuthAccount(new TestUser(entry.get("username"), "unused-71")).exist(),
                        new ApiProfile(entry.get("username")).exist())).toList(),
                is(List.of(List.of("true", "true", false, false))));
    }

    private EngineExecutionResults run(Class<?> target) throws Exception {
        FutureTask<EngineExecutionResults> execution = new FutureTask<>(() -> EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(target))
                .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
                .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
                .configurationParameter("junit.jupiter.execution.timeout.default", "40s").execute());
        Thread thread = Thread.ofPlatform().name("session-probe-" + target.getSimpleName()).start(execution);
        try {
            return execution.get(180, TimeUnit.SECONDS);
        } finally {
            thread.interrupt();
            thread.join(5000);
            if (thread.isAlive()) {
                throw new IllegalStateException("Session probe did not stop for " + target.getSimpleName());
            }
        }
    }

    private List<Map<String, String>> reports(EngineExecutionResults execution) {
        return execution.testEvents().reportingEntryPublished()
                .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs()).toList();
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class GuestSessionCase {
    @Test
    @Order(1)
    void scenario(@Session GuestSession guest, @User(friends = 1) TestUser user,
                  Page primary, Browser browser, TestReporter reporter) {
        reporter.publishEntry("contexts", Integer.toString(browser.contexts().size()));
        guest.landingPage().clickLogin().fillLoginForm(user.username(), user.password()).clickSignIn()
                .checkThatMainElementsVisible();
        new PeoplePage(browser.contexts().stream().filter(context -> context != primary.context())
                .findFirst().orElseThrow().pages().getFirst()).open().checkUser(user.friends().getFirst().username());
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class UserSessionCase {
    @Test
    @Order(1)
    void scenario(@Session @User UserSession session, TestReporter reporter) {
        reporter.publishEntry(Map.of("username", session.user().username(),
                "account", Boolean.toString(new AuthAccount(session.user()).exist()),
                "profile", Boolean.toString(new ApiProfile(session.user().username()).exist())));
        session.mainPage().checkThatMainElementsVisible().clickProfile().checkUsername(session.user().username());
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class MixedSessionCase {
    @Test
    @Order(1)
    void scenario(@User TestUser primary, @Session @User UserSession secondary, TestReporter reporter) {
        reporter.publishEntry(Map.of("username", primary.username(),
                "account", Boolean.toString(new AuthAccount(primary).exist()),
                "profile", Boolean.toString(new ApiProfile(primary.username()).exist())));
        reporter.publishEntry(Map.of("username", secondary.user().username(),
                "account", Boolean.toString(new AuthAccount(secondary.user()).exist()),
                "profile", Boolean.toString(new ApiProfile(secondary.user().username()).exist())));
        secondary.mainPage().checkThatMainElementsVisible().clickProfile().checkUsername(secondary.user().username());
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class FailedSessionCase {
    @Test
    @Order(1)
    void scenario(@Session @User UserSession session, TestReporter reporter) {
        reporter.publishEntry(Map.of("username", session.user().username(),
                "account", Boolean.toString(new AuthAccount(session.user()).exist()),
                "profile", Boolean.toString(new ApiProfile(session.user().username()).exist())));
        throw new IllegalStateException("Session probe body failed");
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class MissingSessionUserCase {
    @Test
    @Order(1)
    void scenario(@Session UserSession session) {
        throw new AssertionError("A user session without @User reached the body");
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class UnexpectedSessionUserCase {
    @Test
    @Order(1)
    @ExtendWith(UserExtensionTest.UserTakenByIndex.class)
    void scenario(@Session @User GuestSession session) {
        throw new AssertionError("A guest session with @User reached the body");
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}

@UiTest
@ProbeTarget
@ExtendWith(SessionExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class WithoutSessionCase {
    @Test
    @Order(1)
    void scenario(Browser browser, TestReporter reporter) {
        assertThat("A test without @Session creates an additional context", browser.contexts().size(), is(1));
    }

    @Test
    @Order(2)
    void released(Browser browser, TestReporter reporter) {
        reporter.publishEntry("remaining", Integer.toString(browser.contexts().size()));
    }
}
