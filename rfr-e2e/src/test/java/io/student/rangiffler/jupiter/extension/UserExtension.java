package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.UserRequest;
import io.student.rangiffler.data.fixture.UserFixture;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Parameter;

public final class UserExtension implements BeforeEachCallback, ParameterResolver {
    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(UserExtension.class);

    @Override
    public void beforeEach(ExtensionContext context) {
        Parameter[] parameters = context.getRequiredTestMethod().getParameters();
        for (int index = 0; index < parameters.length; index++) {
            if (parameters[index].isAnnotationPresent(User.class)) {
                User user = parameters[index].getAnnotation(User.class);
                if (user != null) {
                    UserFixture fixture = new UserRequest(user).fixture();
                    context.getStore(NAMESPACE).put(key(index), fixture);
                    fixture.create();
                }
            }
        }
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == TestUser.class
                && parameter.isAnnotated(User.class)
                && context.getTestMethod().filter(parameter.getDeclaringExecutable()::equals).isPresent();
    }

    @Override
    public TestUser resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return user(context, parameter.getIndex());
    }

    public static TestUser user(ExtensionContext context, int index) {
        UserFixture fixture = context.getStore(NAMESPACE).get(key(index), UserFixture.class);
        if (fixture == null) {
            throw new ParameterResolutionException(
                    "No user was created for parameter " + index + " of " + context.getRequiredTestMethod());
        }
        return fixture.user();
    }

    private static String key(int index) {
        return "user-" + index;
    }
}
