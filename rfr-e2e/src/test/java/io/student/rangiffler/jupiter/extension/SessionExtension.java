package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserExtension;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.session.fixture.GuestSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
import io.student.rangiffler.session.fixture.UserSessionFixture;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SessionExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback, ParameterResolver {
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(SessionExtension.class);

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        Parameter[] parameters = context.getRequiredTestMethod().getParameters();
        for (int index = 0; index < parameters.length; index++) {
            if (parameters[index].isAnnotationPresent(Session.class)) {
                create(context, parameters[index], index);
            }
        }
    }

    @Override
    public void afterTestExecution(ExtensionContext context) throws Exception {
        List<Exception> failures = new ArrayList<>();
        Parameter[] parameters = context.getRequiredTestMethod().getParameters();
        for (int index = 0; index < parameters.length; index++) {
            if (parameters[index].isAnnotationPresent(Session.class)) {
                Tracing tracing = context.getStore(NAMESPACE).remove("trace-" + index, Tracing.class);
                if (tracing != null) {
                    try {
                        BrowserTracingExtension.stop(tracing, "Playwright trace (session " + index + ")", context);
                    } catch (Exception failure) {
                        failures.add(failure);
                    }
                }
            }
        }
        if (!failures.isEmpty()) {
            Exception failure = failures.getFirst();
            failures.stream().skip(1).filter(exception -> exception != failure).forEach(failure::addSuppressed);
            throw failure;
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        Class<?> type = parameter.getParameter().getType();
        return (type == GuestSession.class || type == UserSession.class)
                && parameter.isAnnotated(Session.class)
                && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        SessionFixture<?> fixture = context.getStore(NAMESPACE).get(key(parameter.getIndex()), SessionFixture.class);
        if (fixture == null) {
            throw new ParameterResolutionException(
                    "No session was created for parameter " + parameter.getIndex() + " of " + context.getRequiredTestMethod());
        }
        return fixture.session();
    }

    private static void create(ExtensionContext context, Parameter parameter, int index) {
        boolean annotated = parameter.isAnnotationPresent(User.class);
        if (parameter.getType() == GuestSession.class && !annotated) {
            BrowserContext browser = browserContext(context, index);
            Optional<GqlStubs> stubs = stubs(parameter, browser);
            create(context, index, new GuestSessionFixture(browser, stubs), stubs);
            return;
        }
        if (parameter.getType() == UserSession.class && annotated) {
            TestUser user = UserExtension.user(context, index);
            BrowserContext browser = browserContext(context, index);
            Optional<GqlStubs> stubs = stubs(parameter, browser);
            create(context, index, new UserSessionFixture(browser, user, stubs), stubs);
            return;
        }
        if (parameter.getType() == UserSession.class) {
            throw new ExtensionConfigurationException(
                    "UserSession requires @User in parameter " + index + " of " + context.getRequiredTestMethod());
        }
        if (parameter.getType() == GuestSession.class) {
            throw new ExtensionConfigurationException(
                    "GuestSession cannot use @User in parameter " + index + " of " + context.getRequiredTestMethod());
        }
        throw new ExtensionConfigurationException(
                "@Session expects GuestSession without @User or UserSession with @User, got "
                        + (annotated ? "@User " : "") + parameter.getType().getSimpleName()
                        + " in parameter " + index + " of " + context.getRequiredTestMethod());
    }

    private static Optional<GqlStubs> stubs(Parameter parameter, BrowserContext browser) {
        return parameter.getAnnotation(Session.class).useStubs()
                ? Optional.of(new GqlStubs(browser)) : Optional.empty();
    }

    private static void create(ExtensionContext context, int index, SessionFixture<?> fixture, Optional<GqlStubs> stubs) {
        context.getStore(NAMESPACE).put(key(index), fixture);
        stubs.ifPresent(value -> context.getStore(NAMESPACE).put("stubs-" + index, value));
        fixture.create();
    }

    private static BrowserContext browserContext(ExtensionContext context, int index) {
        BrowserContext browser = BrowserExtension.getOrCreateBrowser(context)
                .newContext(new BrowserOptions().getOptions().contextOptions);
        try {
            BrowserTimeoutExtension.apply(browser);
            BrowserTracingExtension.start(browser.tracing());
            context.getStore(NAMESPACE).put("trace-" + index, browser.tracing());
            return browser;
        } catch (RuntimeException failure) {
            try {
                browser.close();
            } catch (RuntimeException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private static String key(int index) {
        return "session-" + index;
    }
}
