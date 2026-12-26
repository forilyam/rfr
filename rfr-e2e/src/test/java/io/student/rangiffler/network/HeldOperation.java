package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.qameta.allure.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class HeldOperation implements GqlOperation {
    private final String operation;
    private final List<Route> routes;
    private final AtomicBoolean released;

    public HeldOperation(String operation) {
        this(operation, new ArrayList<>(), new AtomicBoolean());
    }

    private HeldOperation(String operation, List<Route> routes, AtomicBoolean released) {
        this.operation = operation;
        this.routes = routes;
        this.released = released;
    }

    @Override
    public void accept(Route route) {
        if (released.get() || !new GqlRequest(route.request()).matches(operation)) {
            route.fallback();
        } else {
            routes.add(route);
        }
    }

    @Step("Освободить GraphQL-операцию {this.operation}")
    public void release() {
        released.set(true);
        routes.forEach(Route::fallback);
        routes.clear();
    }

    @Override
    public void close() {
        release();
    }
}
