package com.scopilot;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.Project;
import com.scopilot.entity.UserAccount;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;
import com.scopilot.repository.FreelancerRepository;
import com.scopilot.repository.ProjectRepository;
import com.scopilot.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthAndOwnershipTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserAccountRepository userAccountRepository;

    @Autowired
    FreelancerRepository freelancerRepository;

    @Autowired
    ProjectRepository projectRepository;

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotReadAnotherUsersProject() throws Exception {
        String tokenA = signup("alice", "alice@example.com", "secret12");
        String tokenB = signup("bob", "bob@example.com", "secret12");

        UserAccount alice = userAccountRepository.findByUsername("alice").orElseThrow();
        Freelancer freelancerA = freelancerRepository.findByUserId(alice.getId()).orElseThrow();

        Project project = new Project();
        project.setFreelancer(freelancerA);
        project.setTitle("Alice Project");
        project.setClientName("Client A");
        project.setServiceType(ServiceType.LOGO_DESIGN);
        project.setOriginalBrief("Brief");
        project.setBudget(new BigDecimal("50"));
        project.setDeadline(LocalDate.now().plusDays(5));
        project.setRevisionLimit(3);
        project.setUnlimitedRevisions(false);
        project.setProjectStatus(ProjectStatus.ANALYZED);
        project = projectRepository.save(project);

        mockMvc.perform(get("/api/projects/" + project.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Alice Project"));

        mockMvc.perform(get("/api/projects/" + project.getId())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    private String signup(String username, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
