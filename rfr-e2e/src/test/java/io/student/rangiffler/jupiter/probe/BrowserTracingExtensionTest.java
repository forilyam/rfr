package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import com.sun.net.httpserver.HttpServer;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.jupiter.extension.BrowserOptions;
import io.student.rangiffler.jupiter.extension.ProbeTargetCondition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assumptions.abort;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Timeout(60)
@UsePlaywright(BrowserOptions.class)
final class BrowserTracingExtensionTest {
    @ParameterizedTest
    @ValueSource(strings = {"body", "sessions"})
    void failedTestsCannotLoseTraceOrAllureAttachment(String phase, @TempDir(cleanup = CleanupMode.NEVER) Path directory) throws Exception {
        execute(directory, phase);
        List<Path> traces = archives(directory.resolve("traces"));
        List<Path> attachments = archives(directory.resolve("allure"));
        try (ZipFile trace = new ZipFile(attachments.getFirst().toFile())) {
            assertThat("A failed test loses its trace attachment or retains a temporary archive",
                    List.of(traces.size(), attachments.size(),
                            trace.stream().anyMatch(entry -> entry.getName().endsWith(".trace")),
                            trace.stream().anyMatch(entry -> entry.getName().endsWith(".jpeg")),
                            trace.stream().anyMatch(entry -> entry.getName().startsWith("src/") && entry.getName().endsWith(".java")),
                            result(directory.resolve("allure")).contains("Playwright trace (session 1)"),
                            result(directory.resolve("allure")).contains("Playwright trace (session 2)"),
                            login(attachments)),
                    is(List.of(0, phase.equals("sessions") ? 3 : 1, true, true, true,
                            phase.equals("sessions"), phase.equals("sessions"), phase.equals("sessions"))));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"setup", "teardown"})
    void failuresOutsideTestBodyDontRetainTrace(String phase,
                                               @TempDir(cleanup = CleanupMode.NEVER) Path directory) throws Exception {
        execute(directory, phase);
        assertThat("A failure outside the test body retains a trace attachment",
                List.of(archives(directory.resolve("traces")), archives(directory.resolve("allure"))),
                is(List.of(List.of(), List.of())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"login", "missing-user", "unexpected-user"})
    void failedSessionPreparationCannotLoseTraceOrCreateInvalidSession(String phase,
                                                                      @TempDir(cleanup = CleanupMode.NEVER) Path directory) throws Exception {
        execute(directory, phase);
        assertThat("A failed session preparation loses its trace or creates an invalid session trace",
                List.of(archives(directory.resolve("traces")).size(), archives(directory.resolve("allure")).size(),
                        result(directory.resolve("allure")).contains("Playwright trace (session 0)")),
                is(List.of(0, phase.equals("login") ? 2 : 1, phase.equals("login"))));
    }

    @Test
    void successfulTestsCannotRetainTrace(@TempDir(cleanup = CleanupMode.NEVER) Path directory) throws Exception {
        execute(directory, "success");
        assertThat("A successful test retains a trace archive or Allure ZIP attachment",
                List.of(archives(directory.resolve("traces")), archives(directory.resolve("allure"))),
                is(List.of(List.of(), List.of())));
    }

    @Test
    void abortedTestsCannotRetainTrace(@TempDir(cleanup = CleanupMode.NEVER) Path directory) throws Exception {
        execute(directory, "abort");
        assertThat("An aborted test retains a trace archive or Allure ZIP attachment",
                List.of(archives(directory.resolve("traces")), archives(directory.resolve("allure"))),
                is(List.of(List.of(), List.of())));
    }

    private void execute(Path directory, String phase) throws Exception {
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", TestConfig.testClasspath(),
                "-Dallure.results.directory=" + directory.resolve("allure"),
                "-Drfr.traces=" + directory.resolve("traces"),
                "-Drfr.headless=true",
                BrowserTracingExtensionTest.class.getName(), phase
        ).redirectErrorStream(true).redirectOutput(directory.resolve("probe.log").toFile()).start();
        try {
            if (!process.waitFor(45, TimeUnit.SECONDS) || process.exitValue() != 0) {
                throw new IllegalStateException("Tracing probe did not complete: " + Files.readString(directory.resolve("probe.log")));
            }
        } finally {
            if (process.isAlive()) {
                process.destroy();
                if (!process.waitFor(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Tracing probe did not stop after termination");
                }
            }
        }
    }

    private List<Path> archives(Path directory) throws Exception {
        if (!Files.exists(directory)) {
            return List.of();
        }
        try (var files = Files.walk(directory)) {
            return files.filter(path -> path.toString().endsWith(".zip")).toList();
        }
    }

    private String result(Path directory) throws Exception {
        try (var files = Files.list(directory)) {
            return Files.readString(files.filter(path -> path.toString().endsWith("-result.json"))
                    .findFirst().orElseThrow());
        }
    }

    private boolean login(List<Path> archives) throws Exception {
        for (Path archive : archives) {
            try (ZipFile trace = new ZipFile(archive.toFile())) {
                for (var entry : trace.stream().filter(file -> file.getName().endsWith(".trace")).toList()) {
                    try (var input = trace.getInputStream(entry)) {
                        if (new String(input.readAllBytes(), StandardCharsets.UTF_8).contains("\"method\":\"fill\"")) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static void main(String[] arguments) throws Exception {
        Class<?> target = switch (arguments[0]) {
            case "body" -> FailedBody.class;
            case "sessions" -> FailedSessions.class;
            case "login" -> FailedLogin.class;
            case "missing-user" -> MissingUser.class;
            case "unexpected-user" -> UnexpectedUser.class;
            case "setup" -> FailedSetup.class;
            case "teardown" -> FailedTeardown.class;
            case "abort" -> Aborted.class;
            case "success" -> Successful.class;
            default -> throw new IllegalArgumentException("Unknown tracing probe phase: " + arguments[0]);
        };
        SummaryGeneratingListener listener = new SummaryGeneratingListener();
        HttpServer server = HttpServer.create();
        try {
            if (arguments[0].equals("login")) {
                server.bind(new InetSocketAddress("127.0.0.1", 0), 0);
                server.createContext("/", exchange -> {
                    byte[] content = "<title>Login unavailable 4719</title>".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "text/html");
                    exchange.sendResponseHeaders(200, content.length);
                    try (var output = exchange.getResponseBody()) {
                        output.write(content);
                    }
                });
                server.start();
                System.setProperty("rfr.frontUrl", "http://127.0.0.1:" + server.getAddress().getPort());
                System.setProperty("rfr.actionTimeout", "1");
            }
            LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request()
                .selectors(selectClass(target))
                .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
                .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
                .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
                .build(), listener);
        } finally {
            server.stop(0);
        }
        long failures = switch (arguments[0]) {
            case "body", "sessions", "setup", "teardown", "login", "missing-user", "unexpected-user" -> 1L;
            default -> 0L;
        };
        String message = switch (arguments[0]) {
            case "login" -> "Timeout 1000ms exceeded";
            case "missing-user" -> "UserSession requires @User";
            case "unexpected-user" -> "GuestSession cannot use @User";
            default -> "Tracing probe " + arguments[0] + " failed";
        };
        if (listener.getSummary().getTestsStartedCount() != 1
                || listener.getSummary().getTestsFailedCount() != failures
                || listener.getSummary().getFailures().stream().anyMatch(failure ->
                !failure.getException().getMessage().contains(message))
                || listener.getSummary().getTestsAbortedCount() != (arguments[0].equals("abort") ? 1 : 0)) {
            listener.getSummary().printFailuresTo(new java.io.PrintWriter(System.err, true));
            throw new IllegalStateException("Tracing probe reported unexpected test outcomes");
        }
    }

    @ProbeTarget
    @UiTest
    static final class Successful {
        @Test
        void scenario(Page page, @Session GuestSession guest) {
            page.setContent("<title>Tracing 7291</title>");
            guest.landingPage().open();
        }
    }

    @ProbeTarget
    @UiTest
    static final class FailedBody {
        @Test
        void scenario(Page page) {
            page.setContent("<title>Tracing 3187</title>");
            page.screenshot();
            throw new AssertionError("Tracing probe body failed");
        }
    }

    @ProbeTarget
    @UiTest
    static final class FailedSessions {
        @Test
        void scenario(Page page, @Session GuestSession guest, @Session @User UserSession user) {
            page.setContent("<title>Tracing 4193</title>");
            page.screenshot();
            guest.landingPage().open();
            user.mainPage().clickPeople();
            throw new AssertionError("Tracing probe sessions failed");
        }
    }

    @ProbeTarget
    @UiTest
    static final class FailedLogin {
        @Test
        void scenario(@Session @User UserSession user) {
            throw new AssertionError("A failed login reaches the test body");
        }
    }

    @ProbeTarget
    @UiTest
    static final class MissingUser {
        @Test
        void scenario(@Session UserSession user) {
            throw new AssertionError("A session without @User reaches the test body");
        }
    }

    @ProbeTarget
    @UiTest
    static final class UnexpectedUser {
        @Test
        void scenario(@Session @User GuestSession guest) {
            throw new AssertionError("A guest session with @User reaches the test body");
        }
    }

    @ProbeTarget
    @UiTest
    static final class FailedSetup {
        @BeforeEach
        void prepare(Page page) {
            page.setContent("<title>Tracing 5179</title>");
            page.screenshot();
            throw new IllegalStateException("Tracing probe setup failed");
        }

        @Test
        void scenario(Page page) {
            page.title();
        }
    }

    @ProbeTarget
    @UiTest
    static final class FailedTeardown {
        @Test
        void scenario(Page page) {
            page.setContent("<title>Tracing 6833</title>");
        }

        @AfterEach
        void finish(Page page) {
            page.screenshot();
            throw new IllegalStateException("Tracing probe teardown failed");
        }
    }

    @ProbeTarget
    @UiTest
    static final class Aborted {
        @Test
        void scenario(Page page, @Session GuestSession guest) {
            page.setContent("<title>Tracing 9311</title>");
            guest.landingPage().open();
            abort("Tracing probe was aborted");
        }
    }
}
