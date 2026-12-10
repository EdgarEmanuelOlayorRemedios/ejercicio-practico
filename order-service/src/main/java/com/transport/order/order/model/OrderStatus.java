package com.transport.order.order.model;

public enum OrderStatus {

    CREATED,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus target) {

        if (this == target) {
            return true;
        }

        return switch (this) {
            case CREATED -> target == IN_TRANSIT || target == CANCELLED;

            case IN_TRANSIT -> target == DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };
    }
}
