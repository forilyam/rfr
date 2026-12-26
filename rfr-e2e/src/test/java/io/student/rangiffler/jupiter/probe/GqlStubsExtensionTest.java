package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Timeout(190)
final class GqlStubsExtensionTest {
    @Test
    void twoMainStubsFailTest() throws Exception {
        EngineExecutionResults execution = run(TwoMainStubsCase.class);
        assertThat("Two main GqlStubs parameters did not fail with ParameterResolutionException",
                execution.testEvents().failed().map(event -> event.getRequiredPayload(TestExecutionResult.class)
                        .getThrowable().orElseThrow()).toList(), contains(instanceOf(ParameterResolutionException.class)));
    }

    @Test
    void twoMainStubsPointToSessionStubs() throws Exception {
        EngineExecutionResults execution = run(TwoMainStubsCase.class);
        assertThat("The duplicate GqlStubs error did not suggest @Session(useStubs = true)",
                execution.testEvents().failed().map(event -> event.getRequiredPayload(TestExecutionResult.class)
                        .getThrowable().orElseThrow().getMessage().contains("@Session(useStubs = true)")).toList(),
                is(List.of(true)));
    }

    @Test
    void sessionStubsFollowUseStubs() throws Exception {
        EngineExecutionResults execution = run(SessionStubsOptionsCase.class);
        assertThat("Guest session stubs ignored the default or enabled useStubs option",
                List.of(execution.testEvents().succeeded().count(), execution.testEvents().reportingEntryPublished()
                        .map(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs())
                        .filter(entry -> entry.containsKey("default"))
                        .map(entry -> List.of(entry.get("default"), entry.get("enabled"))).toList()),
                is(List.of(1L, List.of(List.of("false", "true")))));
    }

    @Test
    void stubsOfBothContextsCloseCleanly() throws Exception {
        EngineExecutionResults execution = run(BothContextsStubsCase.class);
        assertThat("Main or session stubs failed during automatic cleanup",
                List.of(execution.testEvents().succeeded().count(), execution.testEvents().failed().count(),
                        execution.containerEvents().failed().count()), is(List.of(1L, 0L, 0L)));
    }

    private EngineExecutionResults run(Class<?> target) throws Exception {
        FutureTask<EngineExecutionResults> execution = new FutureTask<>(() -> EngineTestKit.engine("junit-jupiter")
                .selectors(selectClass(target))
                .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
                .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
                .configurationParameter("junit.jupiter.execution.timeout.default", "40s").execute());
        Thread thread = Thread.ofPlatform().name("gql-stubs-probe-" + target.getSimpleName()).start(execution);
        try {
            return execution.get(180, TimeUnit.SECONDS);
        } finally {
            thread.interrupt();
            thread.join(5000);
            if (thread.isAlive()) {
                throw new IllegalStateException("GraphQL stubs probe did not stop for " + target.getSimpleName());
            }
        }
    }
}

@UiTest
@ProbeTarget
final class TwoMainStubsCase {
    @Test
    void scenario(GqlStubs first, GqlStubs second) {
        throw new AssertionError("Two main GqlStubs parameters reached the test body");
    }
}

@UiTest
@ProbeTarget
final class SessionStubsOptionsCase {
    @Test
    void scenario(@Session GuestSession guest, @Session(useStubs = true) GuestSession stubbed, TestReporter reporter) {
        reporter.publishEntry(Map.of("default", Boolean.toString(guest.stubs().isPresent()),
                "enabled", Boolean.toString(stubbed.stubs().isPresent())));
    }
}

@UiTest
@ProbeTarget
final class BothContextsStubsCase {
    @Test
    void scenario(Page page, GqlStubs stubs, @Session(useStubs = true) GuestSession guest) {
        stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
        guest.stubs().orElseThrow().shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
    }
}
