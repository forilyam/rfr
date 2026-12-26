package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;

import java.util.List;

public final class PatchedOperation implements GqlOperation {
    private final String operation;
    private final String path;
    private final Object value;

    public PatchedOperation(String operation, String path, Object value) {
        this.operation = operation;
        this.path = path;
        this.value = value;
    }

    @Override
    public void accept(Route route) {
        if (!new GqlRequest(route.request()).matches(operation)) {
            route.fallback();
            return;
        }
        try {
            APIResponse response = route.fetch();
            try {
                String body = response.text();
                List<String> found = JsonPath.using(Configuration.defaultConfiguration()
                                .addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
                        .parse(body).read(path);
                if (found.isEmpty()) {
                    throw new IllegalStateException("JSON path matched no values");
                }
                String patched = JsonPath.parse(body).set(path, value).jsonString();
                route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(patched));
            } finally {
                response.dispose();
            }
        } catch (RuntimeException failure) {
            try {
                route.abort();
            } catch (RuntimeException cancellation) {
                if (cancellation != failure) {
                    failure.addSuppressed(cancellation);
                }
            }
            throw new IllegalStateException("Cannot patch GraphQL operation " + operation + " at " + path, failure);
        }
    }
}
