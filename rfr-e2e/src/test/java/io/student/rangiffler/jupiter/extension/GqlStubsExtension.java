package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.Arrays;

public final class GqlStubsExtension implements BeforeEachCallback, ParameterResolver {
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(GqlStubsExtension.class);

    @Override
    public void beforeEach(ExtensionContext context) {
        context.getTestMethod().ifPresent(method -> {
            if (Arrays.stream(method.getParameters()).filter(parameter -> parameter.getType() == GqlStubs.class).count() > 1) {
                throw new ParameterResolutionException("Only one GqlStubs parameter is allowed in " + method
                        + "; use @Session(useStubs = true) for stubs in another browser context");
            }
            if (Arrays.stream(method.getParameters()).filter(parameter -> parameter.getType() == Page.class).count() > 1) {
                throw new ExtensionConfigurationException("Only one Page parameter is allowed in " + method);
            }
        });
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == GqlStubs.class
                && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
    }

    @Override
    public GqlStubs resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return context.getStore(NAMESPACE).computeIfAbsent("stubs", key ->
                new GqlStubs(BrowserContextExtension.getOrCreateBrowserContext(context)), GqlStubs.class);
    }
}
