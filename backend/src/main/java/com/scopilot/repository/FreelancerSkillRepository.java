package com.scopilot.repository;

import com.scopilot.entity.FreelancerSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FreelancerSkillRepository extends JpaRepository<FreelancerSkill, Long> {

    List<FreelancerSkill> findByFreelancerId(Long freelancerId);
}
