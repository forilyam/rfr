package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import io.student.rangiffler.config.TestConfig;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class GqlStubs implements AutoCloseable {
    private final BrowserContext context;
    private final List<GqlOperation> operations;

    public GqlStubs(BrowserContext context) {
        this(context, new ArrayList<>());
    }

    private GqlStubs(BrowserContext context, List<GqlOperation> operations) {
        this.context = context;
        this.operations = operations;
    }

    public HeldOperation hold(String operation) {
        HeldOperation held = new HeldOperation(operation);
        add(held);
        return held;
    }

    @Step("Подменить ответ GraphQL-операции {operation} файлом {resource}")
    public GqlStubs shouldReturnBody(String operation, String resource) {
        return add(new StubbedOperation(operation, resource));
    }

    @Step("Подменить в ответе GraphQL-операции {operation} значение {path} на {value}")
    public GqlStubs shouldPatchBody(String operation, String path, Object value) {
        return add(new PatchedOperation(operation, path, value));
    }

    @Step("Вернуть ошибку GraphQL-операции {operation}: тип {type}, сообщение {text}")
    public GqlStubs error(String operation, String type, String text) {
        return add(new StubbedOperation(operation, type, Objects.requireNonNull(text, "GraphQL error message must not be null")));
    }

    public GqlStubs add(GqlOperation operation) {
        operations.add(Objects.requireNonNull(operation, "GraphQL operation must not be null"));
        context.route(graphql(), operation);
        return this;
    }

    @Override
    public void close() {
        operations.forEach(operation -> context.unroute(graphql(), operation));
    }

    private static String graphql() {
        return TestConfig.apiUrl() + "/graphql";
    }
}
