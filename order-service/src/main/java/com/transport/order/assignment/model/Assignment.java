package com.transport.order.assignment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "assignments")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id", nullable = false, updatable = false, unique = true)
    private UUID orderId;

    @Column(name = "driver_id", nullable = false, updatable = false)
    private UUID driverId;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected Assignment() {

    }

    private Assignment(UUID orderId, UUID driverId, Instant assignedAt) {
        this.orderId = Objects.requireNonNull(orderId, "La orden es obligatoria");
        this.driverId = Objects.requireNonNull(driverId, "El conductor es obligatorio");
        this.assignedAt = Objects.requireNonNull(assignedAt, "La fecha es obligatoria");
    }

    public static Assignment create(UUID orderId, UUID driverId, Instant assignedAt) {
        return new Assignment(orderId, driverId, assignedAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public UUID getDriverId() {
        return driverId;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
