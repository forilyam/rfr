package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class BrowserTracingExtension implements BeforeEachCallback, AfterTestExecutionCallback {
    @Override
    public void beforeEach(ExtensionContext context) {
        Tracing tracing = BrowserContextExtension.getOrCreateBrowserContext(context).tracing();
        start(tracing);
        context.getStore(ExtensionContext.Namespace.create(BrowserTracingExtension.class)).put("tracing", tracing);
    }

    @Override
    public void afterTestExecution(ExtensionContext context) throws IOException {
        Optional<Tracing> tracing = Optional.ofNullable(context
                .getStore(ExtensionContext.Namespace.create(BrowserTracingExtension.class))
                .remove("tracing", Tracing.class));
        if (tracing.isEmpty()) {
            return;
        }
        stop(tracing.get(), "Playwright trace", context);
    }

    static void start(Tracing tracing) {
        tracing.start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
    }

    static void stop(Tracing tracing, String attachment, ExtensionContext context) throws IOException {
        if (context.getExecutionException().filter(BrowserTracingExtension::failed).isEmpty()) {
            tracing.stop();
            return;
        }
        Path archive = Files.createTempFile(Files.createDirectories(TestConfig.traces()), "trace-", ".zip");
        try {
            tracing.stop(new Tracing.StopOptions().setPath(archive));
            try (InputStream input = Files.newInputStream(archive)) {
                Allure.getLifecycle().addAttachment(attachment, "application/zip", input,
                        AttachmentOptions.withFileExtension("zip"));
            }
        } finally {
            Files.deleteIfExists(archive);
        }
    }

    private static boolean failed(Throwable failure) {
        try {
            throw failure;
        } catch (TestAbortedException exception) {
            return false;
        } catch (Throwable exception) {
            return true;
        }
    }
}
