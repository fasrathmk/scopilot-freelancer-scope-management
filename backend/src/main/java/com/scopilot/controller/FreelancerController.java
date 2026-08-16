package com.scopilot.controller;

import com.scopilot.dto.DashboardDtos.DashboardDto;
import com.scopilot.dto.DigitalTwinDtos.DigitalTwinDto;
import com.scopilot.dto.FreelancerDtos.FreelancerDto;
import com.scopilot.dto.FreelancerDtos.FreelancerUpdateRequest;
import com.scopilot.service.FreelancerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/freelancer")
public class FreelancerController {

    private final FreelancerService freelancerService;

    public FreelancerController(FreelancerService freelancerService) {
        this.freelancerService = freelancerService;
    }

    @GetMapping
    public FreelancerDto get() {
        return freelancerService.get();
    }

    @PutMapping
    public FreelancerDto update(@Valid @RequestBody FreelancerUpdateRequest request) {
        return freelancerService.update(request);
    }

    @GetMapping("/dashboard")
    public DashboardDto dashboard() {
        return freelancerService.dashboard();
    }

    @GetMapping("/digital-twin")
    public DigitalTwinDto digitalTwin() {
        return freelancerService.digitalTwin();
    }
}
