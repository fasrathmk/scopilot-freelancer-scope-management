package com.scopilot.config;

import com.scopilot.entity.Freelancer;
import com.scopilot.entity.FreelancerSkill;
import com.scopilot.entity.Project;
import com.scopilot.entity.UserAccount;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;
import com.scopilot.entity.enums.SkillLevel;
import com.scopilot.repository.FreelancerRepository;
import com.scopilot.repository.ProjectRepository;
import com.scopilot.repository.UserAccountRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@Profile("!test")
public class DataSeeder implements ApplicationRunner {

    private final FreelancerRepository freelancerRepository;
    private final ProjectRepository projectRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            FreelancerRepository freelancerRepository,
            ProjectRepository projectRepository,
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.freelancerRepository = freelancerRepository;
        this.projectRepository = projectRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userAccountRepository.count() > 0) {
            return;
        }

        UserAccount user = new UserAccount();
        user.setUsername("demo");
        user.setEmail("demo@scopilot.app");
        user.setPasswordHash(passwordEncoder.encode("demo1234"));
        user = userAccountRepository.save(user);

        Freelancer freelancer = freelancerRepository.findAll().stream().findFirst().orElse(null);
        if (freelancer == null) {
            freelancer = new Freelancer();
            freelancer.setName("Demo Freelancer");
            freelancer.setEmail("demo@scopilot.app");
            freelancer.setAvailableHoursPerWeek(30.0);
            addSkill(freelancer, "Logo Design", SkillLevel.ADVANCED);
            addSkill(freelancer, "Graphic Design", SkillLevel.ADVANCED);
            addSkill(freelancer, "Web Development", SkillLevel.INTERMEDIATE);
        }
        freelancer.setUser(user);
        freelancer = freelancerRepository.save(freelancer);

        if (projectRepository.count() > 0) {
            return;
        }

        // ~16.5 committed hours / 30 = 55% workload for the Expo demo.
        createProject(
                freelancer,
                "Harvest Bakery Menu Refresh",
                "Harvest Bakery",
                ServiceType.GRAPHIC_DESIGN,
                "Refresh the existing one-page menu. Keep the current layout, update seasonal items, and export print-ready PDF plus PNG preview.",
                new BigDecimal("180"),
                LocalDate.now().plusDays(10),
                8.0,
                null,
                Complexity.MEDIUM,
                ProjectStatus.ACTIVE,
                82,
                FeasibilityRecommendation.ACCEPT,
                2,
                "PDF, PNG"
        );
        createProject(
                freelancer,
                "Northline Landing Page Tweaks",
                "Northline Studio",
                ServiceType.WEB_DEVELOPMENT,
                "Small layout and copy updates on an existing landing page. No new pages or backend work.",
                new BigDecimal("220"),
                LocalDate.now().plusDays(14),
                8.5,
                null,
                Complexity.MEDIUM,
                ProjectStatus.ACTIVE,
                76,
                FeasibilityRecommendation.NEGOTIATE,
                2,
                "Updated production page"
        );
        createProject(
                freelancer,
                "River & Stone Wordmark",
                "River & Stone",
                ServiceType.LOGO_DESIGN,
                "Simple wordmark for a ceramics studio. Black ink on cream. One concept, two revisions.",
                new BigDecimal("90"),
                LocalDate.now().minusDays(12),
                5.0,
                6.0,
                Complexity.LOW,
                ProjectStatus.COMPLETED,
                88,
                FeasibilityRecommendation.ACCEPT,
                2,
                "PNG, SVG"
        );
        createProject(
                freelancer,
                "Fitlane Gym Logo",
                "Fitlane",
                ServiceType.LOGO_DESIGN,
                "Bold gym logo with icon and wordmark. Deliver PNG, JPG and SVG.",
                new BigDecimal("120"),
                LocalDate.now().minusDays(20),
                6.0,
                7.2,
                Complexity.MEDIUM,
                ProjectStatus.COMPLETED,
                80,
                FeasibilityRecommendation.ACCEPT,
                3,
                "PNG, JPG, SVG"
        );
        createProject(
                freelancer,
                "Oak & Paper Brand Icons",
                "Oak & Paper",
                ServiceType.GRAPHIC_DESIGN,
                "Set of 8 brand icons for a stationery shop. Client asked to pause while they review direction.",
                new BigDecimal("150"),
                LocalDate.now().plusDays(21),
                7.0,
                null,
                Complexity.MEDIUM,
                ProjectStatus.NEGOTIATION,
                68,
                FeasibilityRecommendation.NEGOTIATE,
                2,
                "SVG, PNG"
        );
    }

    private void addSkill(Freelancer freelancer, String name, SkillLevel level) {
        FreelancerSkill skill = new FreelancerSkill();
        skill.setFreelancer(freelancer);
        skill.setSkillName(name);
        skill.setLevel(level);
        freelancer.getSkills().add(skill);
    }

    private void createProject(
            Freelancer freelancer,
            String title,
            String client,
            ServiceType serviceType,
            String brief,
            BigDecimal budget,
            LocalDate deadline,
            Double estimatedHours,
            Double actualHours,
            Complexity complexity,
            ProjectStatus status,
            Integer score,
            FeasibilityRecommendation recommendation,
            Integer revisionLimit,
            String deliverables
    ) {
        Project project = new Project();
        project.setFreelancer(freelancer);
        project.setTitle(title);
        project.setClientName(client);
        project.setServiceType(serviceType);
        project.setOriginalBrief(brief);
        project.setBudget(budget);
        project.setDeadline(deadline);
        project.setEstimatedHours(estimatedHours);
        project.setActualHours(actualHours);
        project.setComplexity(complexity);
        project.setProjectStatus(status);
        project.setFeasibilityScore(score);
        project.setFeasibilityRecommendation(recommendation);
        project.setRevisionLimit(revisionLimit);
        project.setUnlimitedRevisions(false);
        project.setRevisionsUsed(0);
        project.setConceptLimit(2);
        project.setExpectedDeliverables(deliverables);
        if (status == ProjectStatus.COMPLETED) {
            project.setCompletedAt(deadline.atStartOfDay().toInstant(java.time.ZoneOffset.UTC));
        }
        projectRepository.save(project);
    }
}
