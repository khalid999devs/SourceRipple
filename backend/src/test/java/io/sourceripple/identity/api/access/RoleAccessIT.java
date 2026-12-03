package io.sourceripple.identity.api.access;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class RoleAccessIT extends AbstractIntegrationTest {

    private final MockWebServer vendor = new MockWebServer();
    private Cookie maintainer;
    private Cookie reviewer;
    private String organizationId;
    private String projectId;

    @BeforeEach
    void setUp() throws Exception {
        maintainer = registerAndLogin("MAINTAINER");
        organizationId = createOrganization(maintainer, "Role access");
        projectId = createProject(maintainer, organizationId, "Checkout");
        String reviewerEmail = uniqueEmail();
        register(reviewerEmail, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        addMember(maintainer, organizationId, reviewerEmail).andExpect(status().isCreated());
        reviewer = sessionCookie(login(reviewerEmail, PASSWORD).andExpect(status().isOk()));
        vendor.setDispatcher(new VendorPage());
        vendor.start(18089);
    }

    @AfterEach
    void stop() {
        vendor.close();
    }

    @Test
    void reviewerMemberCannotCreateAWatchButAMaintainerCan() throws Exception {
        String url = vendor.url("/docs").toString();

        createWatch(reviewer, url).andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("FORBIDDEN"));
        createWatch(maintainer, url).andExpect(status().isCreated())
                .andExpect(jsonPath("$.baselineStatus").value("READY"));
    }

    @Test
    void reviewerMemberCannotCreateProjectsOrPreviewPages() throws Exception {
        createProjectRequest(reviewer, organizationId, "{\"name\": \"Billing\"}").andExpect(status().isForbidden());
        postJson("/api/v1/projects/" + projectId + "/watches/preview", reviewer,
                "{\"url\":\"" + vendor.url("/docs") + "\"}")
                .andExpect(status().isForbidden());
    }

    private ResultActions createWatch(Cookie session, String url) throws Exception {
        return postJson("/api/v1/projects/" + projectId + "/watches", session,
                "{\"url\":\"%s\",\"mode\":\"WHOLE_PAGE\",\"intervalHours\":24}".formatted(url));
    }

    private static final class VendorPage extends Dispatcher {

        @Override
        public MockResponse dispatch(RecordedRequest request) {
            if (request.getUrl().encodedPath().equals("/robots.txt")) {
                return new MockResponse.Builder().addHeader("Content-Type", "text/plain")
                        .body("User-agent: *\nDisallow: /private\n").build();
            }
            return new MockResponse.Builder().addHeader("Content-Type", "text/html")
                    .body("<html><body><main><h1>Vendor docs</h1><p>Payments</p></main></body></html>")
                    .build();
        }
    }
}
