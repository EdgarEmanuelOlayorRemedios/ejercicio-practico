package com.transport.order.order.model;

import com.transport.order.order.exception.InvalidOrderTransitionException;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, length = 255)
    private String origin;

    @Column(nullable = false, length = 255)
    private String destination;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Order() {

    }

    private Order(String origin, String destination, Instant now) {

        if (origin == null || origin.isBlank()) {
            throw new IllegalArgumentException(
                    "El origen es obligatorio"
            );
        }

        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException(
                    "El destino es obligatorio"
            );
        }

        Objects.requireNonNull(now, "La fecha es obligatoria");

        this.origin = origin;
        this.destination = destination;
        this.status = OrderStatus.CREATED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static Order create(
            String origin,
            String destination,
            Instant now
    ) {
        return new Order(origin, destination, now);
    }

    public void changeStatus(
            OrderStatus target,
            boolean hasAssignment,
            Instant now
    ) {

        Objects.requireNonNull(target, "El estado es obligatorio");

        if (this.status == target) {
            return;
        }

        if (!this.status.canTransitionTo(target)) {
            throw new InvalidOrderTransitionException(
                    "No se permite cambiar el estado de "
                            + this.status + " a " + target
            );
        }

        if (target == OrderStatus.IN_TRANSIT && !hasAssignment) {
            throw new InvalidOrderTransitionException(
                    "La orden requiere un conductor asignado "
                            + "para iniciar el transporte"
            );
        }

        Objects.requireNonNull(now, "La fecha es obligatoria");

        this.status = target;
        this.updatedAt = now;
    }

    public boolean isAssignable() {
        return status == OrderStatus.CREATED;
    }

    public boolean acceptsAttachments() {
        return status != OrderStatus.CANCELLED;
    }

    public UUID getId() {
        return id;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getOrigin() {
        return origin;
    }

    public String getDestination() {
        return destination;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
