package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.extension.BrowserOptions;
import io.student.rangiffler.jupiter.extension.GqlStubsExtension;
import io.student.rangiffler.network.GqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

@Timeout(30)
@UsePlaywright(BrowserOptions.class)
@ExtendWith(GqlStubsExtension.class)
final class GqlStubsCleanupTest {
    @Test
    void closeCannotSkipOperationsOrRepeatFailedCleanup(GqlStubs stubs) {
        List<String> operations = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        stubs.add(new ClosingOperation("close-trip-73", operations));
        stubs.add(new ClosingOperation("close-trip-91", operations));
        try {
            stubs.close();
        } catch (RuntimeException failure) {
            failures.add(failure.getMessage());
            for (Throwable suppressed : failure.getSuppressed()) {
                failures.add(suppressed.getMessage());
            }
        }
        try {
            stubs.close();
        } catch (RuntimeException failure) {
            failures.add("repeated:" + failure.getMessage());
        }
        assertThat("Closing stubs skipped operations, lost cleanup failures or repeated cleanup",
                List.of(operations, failures), is(List.of(List.of("close-trip-73", "close-trip-91"),
                        List.of("close-trip-73", "close-trip-91"))));
    }

    @Test
    void closeCannotLeaveHeldRequestPending(Page page, GqlStubs stubs) {
        page.setDefaultTimeout(5000);
        page.navigate(TestConfig.frontUrl());
        HeldOperation held = stubs.hold("ProbeHeld73");
        AtomicBoolean intercepted = new AtomicBoolean();
        stubs.add(route -> {
            if (route.request().postData() != null && route.request().postData().contains("ProbeHeld73")) {
                intercepted.set(true);
            }
            route.fallback();
        });
        page.evaluate("""
                url => {
                    window.reviewCompleted = false;
                    fetch(url, {method: 'POST', mode: 'no-cors',
                        body: JSON.stringify({operationName: 'ProbeHeld73', variables: {page: 7}})})
                        .then(() => window.reviewCompleted = true)
                        .catch(() => window.reviewCompleted = true);
                }
                """, TestConfig.apiUrl() + "/graphql");
        page.waitForCondition(intercepted::get);
        stubs.close();
        boolean completed;
        try {
            page.waitForCondition(() -> Boolean.TRUE.equals(page.evaluate("window.reviewCompleted")),
                    new Page.WaitForConditionOptions().setTimeout(1200));
            completed = true;
        } catch (TimeoutError failure) {
            completed = false;
        }
        if (!completed) {
            held.release();
            page.waitForCondition(() -> Boolean.TRUE.equals(page.evaluate("window.reviewCompleted")));
        }
        assertThat("Closing stubs left the intercepted request pending until explicit release", completed, is(true));
    }

    @Test
    void missingResourceCannotLeaveRequestPending(Page page, GqlStubs stubs) {
        page.setDefaultTimeout(5000);
        page.navigate(TestConfig.frontUrl());
        AtomicBoolean aborted = new AtomicBoolean();
        page.onRequestFailed(request -> {
            if (request.url().equals(TestConfig.apiUrl() + "/graphql")) {
                aborted.set(true);
            }
        });
        stubs.shouldReturnBody("ProbeMissing91", "gql/absent-review-response-91.json");
        try {
            page.evaluate("""
                    url => {
                        fetch(url, {method: 'POST', mode: 'no-cors',
                            body: JSON.stringify({operationName: 'ProbeMissing91', variables: {page: 13}})})
                            .catch(() => {});
                    }
                    """, TestConfig.apiUrl() + "/graphql");
            page.waitForCondition(aborted::get);
        } catch (RuntimeException failure) {
            try {
                page.waitForCondition(aborted::get, new Page.WaitForConditionOptions().setTimeout(1200));
            } catch (TimeoutError pending) {
                aborted.set(false);
            }
        }
        assertThat("An unreadable GraphQL response resource left the intercepted request pending", aborted.get(), is(true));
    }

    private static final class ClosingOperation implements GqlOperation {
        private final String name;
        private final List<String> operations;

        private ClosingOperation(String name, List<String> operations) {
            this.name = name;
            this.operations = operations;
        }

        @Override
        public void accept(Route route) {
            route.fallback();
        }

        @Override
        public void close() {
            operations.add(name);
            throw new IllegalStateException(name);
        }
    }
}
