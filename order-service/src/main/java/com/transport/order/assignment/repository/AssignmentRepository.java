package com.transport.order.assignment.repository;

import com.transport.order.assignment.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    boolean existsByOrderId(UUID orderId);

    Optional<Assignment> findByOrderId(UUID orderId);
}
