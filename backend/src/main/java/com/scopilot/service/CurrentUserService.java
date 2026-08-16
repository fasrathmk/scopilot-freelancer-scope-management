package com.scopilot.service;

import com.scopilot.entity.Freelancer;
import com.scopilot.entity.UserAccount;
import com.scopilot.exception.ApiException;
import com.scopilot.repository.FreelancerRepository;
import com.scopilot.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;
    private final FreelancerRepository freelancerRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository, FreelancerRepository freelancerRepository) {
        this.userAccountRepository = userAccountRepository;
        this.freelancerRepository = freelancerRepository;
    }

    public String requireUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        String username = authentication.getName();
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return username;
    }

    @Transactional(readOnly = true)
    public UserAccount requireUser() {
        return userAccountRepository.findByUsername(requireUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in"));
    }

    @Transactional(readOnly = true)
    public Freelancer requireFreelancer() {
        UserAccount user = requireUser();
        return freelancerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Freelancer profile not found"));
    }
}
