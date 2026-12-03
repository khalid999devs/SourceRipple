package io.sourceripple.demo.application.seed;

import io.sourceripple.demo.application.seed.DemoAccounts.Accounts;
import io.sourceripple.workspace.api.dto.organization.AddMemberRequest;
import io.sourceripple.workspace.api.dto.organization.CreateOrganizationRequest;
import io.sourceripple.workspace.api.dto.organization.OrganizationResponse;
import io.sourceripple.workspace.api.dto.project.CreateProjectRequest;
import io.sourceripple.workspace.application.organization.MembershipService;
import io.sourceripple.workspace.application.organization.OrganizationService;
import io.sourceripple.workspace.application.project.ProjectService;
import io.sourceripple.workspace.domain.OrganizationRepository;
import io.sourceripple.workspace.domain.Project;
import io.sourceripple.workspace.domain.ProjectRepository;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoWorkspace {

    private static final String ORG_NAME = "Demo Org";
    private final OrganizationService organizations;
    private final MembershipService members;
    private final ProjectService projects;
    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final JdbcTemplate jdbc;

    public DemoWorkspace(OrganizationService organizations, MembershipService members, ProjectService projects,
            OrganizationRepository organizationRepository, ProjectRepository projectRepository, JdbcTemplate jdbc) {
        this.organizations = organizations;
        this.members = members;
        this.projects = projects;
        this.organizationRepository = organizationRepository;
        this.projectRepository = projectRepository;
        this.jdbc = jdbc;
    }

    @Transactional
    public Projects prepare(Accounts accounts) {
        jdbc.queryForObject("select 1 from pg_advisory_xact_lock(198080102::bigint)", Integer.class);
        UUID maintainer = accounts.maintainer().getId();
        UUID organization = organizations.allOf(maintainer).stream()
                .filter(item -> item.owner() && ORG_NAME.equals(item.name()))
                .map(OrganizationResponse::id)
                .findFirst()
                .orElseGet(() -> organizations.create(new CreateOrganizationRequest(ORG_NAME), maintainer).id());
        if (!organizationRepository.existsByIdAndMembersId(organization, accounts.reviewerId())) {
            members.add(organization, new AddMemberRequest(DemoAccounts.REVIEWER_EMAIL));
        }
        return new Projects(project(organization, "E-commerce"), project(organization, "Mobile Checkout"),
                project(organization, "Fitness App"));
    }

    private UUID project(UUID organization, String name) {
        return projectRepository.findFirstByOrganizationIdAndNameAndArchivedAtIsNullOrderByCreatedAt(organization, name)
                .map(Project::getId)
                .orElseGet(() -> projects.create(organization, new CreateProjectRequest(name, null)).id());
    }

    public record Projects(UUID ecommerce, UUID mobileCheckout, UUID fitness) {}
}
