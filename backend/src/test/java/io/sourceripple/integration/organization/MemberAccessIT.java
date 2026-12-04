package io.sourceripple.integration.organization;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.sourceripple.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class MemberAccessIT extends AbstractIntegrationTest {

    private Cookie owner;
    private String organizationId;
    private String reviewerEmail;
    private Cookie reviewer;

    @BeforeEach
    void setUp() throws Exception {
        owner = registerAndLogin("MAINTAINER");
        organizationId = createOrganization(owner, "Members");

        reviewerEmail = uniqueEmail();
        register(reviewerEmail, PASSWORD, "REVIEWER").andExpect(status().isCreated());
        reviewer = sessionCookie(login(reviewerEmail, PASSWORD).andExpect(status().isOk()));
    }

    @Test
    void addedMemberAndOwnerAreListedWithTheirRoles() throws Exception {
        addMember(owner, organizationId, reviewerEmail)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(reviewerEmail))
                .andExpect(jsonPath("$.roles[0]").value("REVIEWER"))
                .andExpect(jsonPath("$.owner").value(false));

        mvc.perform(get(membersPath()).cookie(reviewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].owner").value(true))
                .andExpect(jsonPath("$.items[0].roles[0]").value("MAINTAINER"))
                .andExpect(jsonPath("$.items[1].roles[0]").value("REVIEWER"));
    }

    @Test
    void unknownAndRepeatedEmailsAreRejected() throws Exception {
        addMember(owner, organizationId, uniqueEmail())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No account exists for this email."));

        addMember(owner, organizationId, reviewerEmail).andExpect(status().isCreated());
        addMember(owner, organizationId, reviewerEmail)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This user is already a member."));
    }

    @Test
    void onlyTheOwnerManagesMembers() throws Exception {
        String maintainerEmail = uniqueEmail();
        register(maintainerEmail, PASSWORD, "MAINTAINER").andExpect(status().isCreated());
        Cookie maintainer = sessionCookie(login(maintainerEmail, PASSWORD).andExpect(status().isOk()));
        addMember(owner, organizationId, maintainerEmail).andExpect(status().isCreated());

        addMember(maintainer, organizationId, reviewerEmail)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        String reviewerId = userIdOf(addMember(owner, organizationId, reviewerEmail).andExpect(status().isCreated()));
        mvc.perform(delete(membersPath() + "/" + reviewerId).with(xsrf()).cookie(maintainer))
                .andExpect(status().isForbidden());

        Cookie outsider = registerAndLogin("MAINTAINER");
        addMember(outsider, organizationId, uniqueEmail()).andExpect(status().isNotFound());
    }

    @Test
    void ownerStaysAndRemovedMembersLoseAccess() throws Exception {
        String reviewerId = userIdOf(addMember(owner, organizationId, reviewerEmail).andExpect(status().isCreated()));
        String ownerId = JsonPath.read(
                mvc.perform(get(membersPath()).cookie(owner)).andReturn().getResponse().getContentAsString(),
                "$.items[0].userId");

        mvc.perform(delete(membersPath() + "/" + ownerId).with(xsrf()).cookie(owner))
                .andExpect(status().isConflict());

        mvc.perform(delete(membersPath() + "/" + reviewerId).with(xsrf()).cookie(owner))
                .andExpect(status().isNoContent());
        mvc.perform(get(membersPath()).cookie(reviewer)).andExpect(status().isNotFound());
    }

    private String membersPath() {
        return "/api/v1/organizations/" + organizationId + "/members";
    }

    private static String userIdOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.userId");
    }
}
