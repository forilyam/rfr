package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.Timeout;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Timeout(190)
final class PatchedOperationTest {
    @Test
    void missingPathCannotLeaveRequestPending() throws Exception {
        FutureTask<EngineExecutionResults> execution = new FutureTask<>(() -> EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(MissingPatchPathCase.class))
                .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
                .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
                .configurationParameter("junit.jupiter.execution.timeout.default", "40s").execute());
        Thread thread = Thread.ofPlatform().name("missing-patch-path-probe").start(execution);
        try {
            EngineExecutionResults result = execution.get(180, TimeUnit.SECONDS);
            assertThat("An unmatched JSON path did not abort the request or report its operation and path",
                    List.of(result.testEvents().failed().count(), result.testEvents().reportingEntryPublished()
                            .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
                            .filter(entry -> entry.containsKey("aborted"))
                            .map(entry -> List.of(entry.get("operation"), entry.get("path"), entry.get("aborted"))).toList()),
                    is(List.of(1L, List.of(List.of("true", "true", "true")))));
        } finally {
            thread.interrupt();
            thread.join(5000);
            if (thread.isAlive()) {
                throw new IllegalStateException("Missing JSON path probe did not stop");
            }
        }
    }
}

@UiTest
@ProbeTarget
final class MissingPatchPathCase {
    @Test
    void scenario(Page page, GqlStubs stubs, @User TestUser user, TestReporter reporter) {
        List<String> failures = new ArrayList<>();
        page.onRequestFailed(request -> {
            if (request.url().equals(TestConfig.apiUrl() + "/graphql")) {
                failures.add(request.url());
            }
        });
        String path = "$.data.feed.photos.edges[?(@.node.description == '" + user.username() + "')].node.likes.total";
        stubs.shouldPatchBody("GetFeed", path, 37);
        try {
            new LandingPage(page).open().clickLogin()
                    .fillLoginForm(user.username(), user.password()).clickSignIn();
            new MyTravelsPage(page).checkPhotoCount(4);
        } catch (RuntimeException failure) {
            page.waitForCondition(() -> !failures.isEmpty(), new Page.WaitForConditionOptions().setTimeout(5000));
            reporter.publishEntry(Map.of("operation", Boolean.toString(failure.getMessage().contains("GetFeed")),
                    "path", Boolean.toString(failure.getMessage().contains(path)),
                    "aborted", Boolean.toString(!failures.isEmpty())));
            throw failure;
        }
        throw new AssertionError("An unmatched JSON path did not fail the request");
    }
}
