package com.transport.order.order.mapper;

import com.transport.order.order.dto.OrderResponse;
import com.transport.order.order.model.Order;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface OrderMapper {
    OrderResponse toResponse(Order order);
}
