package com.scopilot.service;

import com.scopilot.dto.AuthDtos.AuthResponse;
import com.scopilot.dto.AuthDtos.LoginRequest;
import com.scopilot.dto.AuthDtos.SignupRequest;
import com.scopilot.entity.Freelancer;
import com.scopilot.entity.UserAccount;
import com.scopilot.exception.ApiException;
import com.scopilot.repository.FreelancerRepository;
import com.scopilot.repository.UserAccountRepository;
import com.scopilot.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final FreelancerRepository freelancerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserAccountRepository userAccountRepository,
            FreelancerRepository freelancerRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.freelancerRepository = freelancerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();
        if (userAccountRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is already taken");
        }
        if (userAccountRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "That email is already registered");
        }

        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user = userAccountRepository.save(user);

        Freelancer freelancer = new Freelancer();
        freelancer.setUser(user);
        freelancer.setName(username);
        freelancer.setEmail(email);
        freelancer.setAvailableHoursPerWeek(30.0);
        freelancerRepository.save(freelancer);

        return new AuthResponse(jwtService.generateToken(username), username);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return new AuthResponse(jwtService.generateToken(user.getUsername()), user.getUsername());
    }
}
