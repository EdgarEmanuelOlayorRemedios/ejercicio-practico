package com.transport.order.attachment.repository;

import com.transport.order.attachment.model.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    List<Attachment> findByAssignmentIdOrderByCreatedAtAscIdAsc(UUID assignmentId);
}
