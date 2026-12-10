package com.transport.order.attachment.mapper;

import com.transport.order.attachment.dto.AttachmentResponse;
import com.transport.order.attachment.model.Attachment;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface AttachmentMapper {
    AttachmentResponse toResponse(Attachment attachment);
}
