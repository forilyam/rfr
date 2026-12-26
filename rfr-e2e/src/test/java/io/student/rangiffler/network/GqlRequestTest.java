package io.student.rangiffler.network;

import com.microsoft.playwright.Frame;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.HttpHeader;
import com.microsoft.playwright.options.Sizes;
import com.microsoft.playwright.options.Timing;
import io.student.rangiffler.config.TestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.JsonNodeException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(5)
final class GqlRequestTest {
    @Test
    void escapedOperationNameCannotBeReadAsJsonSyntax() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Journey\\u0053ummary73\",\"variables\":{}}"));
        assertThat("GraphQL operation name still contains JSON escape syntax", operation.operationName(), is("JourneySummary73"));
    }

    @Test
    void nestedVariablesCannotLoseJsonTypes() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Journey91\",\"variables\":{\"page\":7,\"friends\":true,\"country\":null,\"filter\":{\"codes\":[\"nz\",\"fi\"]}}}"));
        assertThat("GraphQL variables lost nested values or JSON types", operation.variables(),
                is(JsonMapper.shared().readTree("{\"page\":7,\"friends\":true,\"country\":null,\"filter\":{\"codes\":[\"nz\",\"fi\"]}}")));
    }

    @Test
    void missingVariablesCannotBeAccepted() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Trip47\"}"));
        assertThrows(JsonNodeException.class, operation::variables, "Missing GraphQL variables were accepted");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "17", "\"nz\""})
    void suppliedVariablesCannotBeReplaced(String variables) {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Journey23\",\"variables\":" + variables + "}"));
        assertThat("GraphQL variables were replaced or coerced", operation.variables(), is(JsonMapper.shared().readTree(variables)));
    }

    @Test
    void missingOperationNameCannotBeAccepted() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql", "{}"));
        assertThrows(JsonNodeException.class, operation::operationName, "Missing GraphQL operation name was accepted");
    }

    @Test
    void malformedJsonCannotBeAccepted() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql", "{"));
        assertThrows(JacksonException.class, operation::operationName, "Malformed GraphQL JSON was accepted");
    }

    @Test
    void matchingGraphqlRequestCannotBeIgnored() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Journey83\",\"variables\":{}}"));
        assertThat("A matching GraphQL request was ignored", operation.matches("Journey83"), is(true));
    }

    @Test
    void anotherOperationCannotMatch() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/graphql",
                "{\"operationName\":\"Journey61\",\"variables\":{}}"));
        assertThat("A different GraphQL operation matched", operation.matches("Trip29"), is(false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void nonPostRequestCannotMatchOrParseBody(String method) {
        GqlRequest operation = new GqlRequest(new FixedRequest(method, TestConfig.apiUrl() + "/graphql", "not JSON"));
        assertThat("A non-POST request matched or its body was parsed", operation.matches("Journey37"), is(false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/graphql/", "/another-graphql"})
    void anotherEndpointCannotMatchOrParseBody(String path) {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + path, "not JSON"));
        assertThat("Another endpoint matched or its body was parsed", operation.matches("Journey53"), is(false));
    }

    @Test
    void nonGraphqlRequestCannotExposeOperationName() {
        GqlRequest operation = new GqlRequest(new FixedRequest("GET", TestConfig.apiUrl() + "/graphql", "not JSON"));
        assertThrows(IllegalStateException.class, operation::operationName, "A non-GraphQL request exposed an operation name");
    }

    @Test
    void nonGraphqlRequestCannotExposeVariables() {
        GqlRequest operation = new GqlRequest(new FixedRequest("POST", TestConfig.apiUrl() + "/another", "not JSON"));
        assertThrows(IllegalStateException.class, operation::variables, "A non-GraphQL request exposed variables");
    }

    private static final class FixedRequest implements Request {
        private final String method;
        private final String url;
        private final String body;

        private FixedRequest(String method, String url, String body) {
            this.method = method;
            this.url = url;
            this.body = body;
        }

        @Override
        public String method() {
            return method;
        }

        @Override
        public String url() {
            return url;
        }

        @Override
        public String postData() {
            return body;
        }

        @Override
        public Map<String, String> allHeaders() {
            throw new UnsupportedOperationException("Request allHeaders is not provided by this stub");
        }

        @Override
        public String failure() {
            throw new UnsupportedOperationException("Request failure is not provided by this stub");
        }

        @Override
        public Frame frame() {
            throw new UnsupportedOperationException("Request frame is not provided by this stub");
        }

        @Override
        public Map<String, String> headers() {
            throw new UnsupportedOperationException("Request headers is not provided by this stub");
        }

        @Override
        public List<HttpHeader> headersArray() {
            throw new UnsupportedOperationException("Request headersArray is not provided by this stub");
        }

        @Override
        public String headerValue(String name) {
            throw new UnsupportedOperationException("Request headerValue is not provided by this stub");
        }

        @Override
        public boolean isNavigationRequest() {
            throw new UnsupportedOperationException("Request isNavigationRequest is not provided by this stub");
        }

        @Override
        public byte[] postDataBuffer() {
            throw new UnsupportedOperationException("Request postDataBuffer is not provided by this stub");
        }

        @Override
        public Request redirectedFrom() {
            throw new UnsupportedOperationException("Request redirectedFrom is not provided by this stub");
        }

        @Override
        public Request redirectedTo() {
            throw new UnsupportedOperationException("Request redirectedTo is not provided by this stub");
        }

        @Override
        public String resourceType() {
            throw new UnsupportedOperationException("Request resourceType is not provided by this stub");
        }

        @Override
        public Response response() {
            throw new UnsupportedOperationException("Request response is not provided by this stub");
        }

        @Override
        public Response existingResponse() {
            throw new UnsupportedOperationException("Request existingResponse is not provided by this stub");
        }

        @Override
        public Sizes sizes() {
            throw new UnsupportedOperationException("Request sizes is not provided by this stub");
        }

        @Override
        public Timing timing() {
            throw new UnsupportedOperationException("Request timing is not provided by this stub");
        }
    }
}
