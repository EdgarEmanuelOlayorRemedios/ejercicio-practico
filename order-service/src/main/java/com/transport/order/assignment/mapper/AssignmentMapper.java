package com.transport.order.assignment.mapper;

import com.transport.order.assignment.dto.AssignmentResponse;
import com.transport.order.assignment.model.Assignment;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AssignmentMapper {
    AssignmentResponse toResponse(Assignment assignment);
}
