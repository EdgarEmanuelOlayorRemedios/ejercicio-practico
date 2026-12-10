package com.transport.order.order.repository;

import com.transport.order.order.dto.OrderFilter;
import com.transport.order.order.model.Order;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OrderSpecifications {

    private static final char ESCAPE = '\\';

    private OrderSpecifications() {
    }

    public static Specification<Order> matching(OrderFilter filter) {

        return (root, query, builder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (filter.status() != null) {
                predicates.add(
                        builder.equal(root.get("status"), filter.status())
                );
            }

            if (hasText(filter.origin())) {
                predicates.add(
                        contains(builder, root.get("origin"), filter.origin())
                );
            }

            if (hasText(filter.destination())) {
                predicates.add(
                        contains(
                                builder,
                                root.get("destination"),
                                filter.destination()
                        )
                );
            }

            if (filter.createdFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(
                        root.<Instant>get("createdAt"),
                        filter.createdFrom()
                ));
            }

            if (filter.createdTo() != null) {
                predicates.add(builder.lessThan(
                        root.<Instant>get("createdAt"),
                        filter.createdTo()
                ));
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static Predicate contains(
            CriteriaBuilder builder,
            Expression<String> field,
            String value
    ) {

        String escaped = value.strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return builder.like(
                builder.lower(field),
                "%" + escaped + "%",
                ESCAPE
        );
    }
}
