package com.scopilot.repository;

import com.scopilot.entity.ClientRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientRequestRepository extends JpaRepository<ClientRequest, Long> {

    List<ClientRequest> findByProjectIdOrderByCreatedAtAsc(Long projectId);
}
