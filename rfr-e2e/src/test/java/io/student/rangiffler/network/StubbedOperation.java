package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

public final class StubbedOperation implements GqlOperation {
    private final String operation;
    private final Resource resource;

    public StubbedOperation(String operation, String resource) {
        this(operation, new ClassPathResource(resource));
    }

    public StubbedOperation(String operation, String type, String text) {
        this(operation, new ByteArrayResource(JsonMapper.shared().writeValueAsBytes(
                Map.of("errors", List.of(Map.of("message", text, "extensions", Map.of("classification", type))))),
                "GraphQL error response"));
    }

    private StubbedOperation(String operation, Resource resource) {
        this.operation = operation;
        this.resource = resource;
    }

    @Override
    public void accept(Route route) {
        if (!new GqlRequest(route.request()).matches(operation)) {
            route.fallback();
            return;
        }
        try {
            route.fulfill(new Route.FulfillOptions()
                    .setStatus(200)
                    .setContentType("application/json")
                    .setBodyBytes(resource.getContentAsByteArray()));
        } catch (IOException failure) {
            UncheckedIOException error = new UncheckedIOException(
                    "Cannot read GraphQL response resource " + resource.getDescription() + " for " + operation, failure);
            try {
                route.abort();
            } catch (RuntimeException cancellation) {
                error.addSuppressed(cancellation);
            }
            throw error;
        }
    }
}
