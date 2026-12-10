package com.transport.order.attachment.controller;

import com.transport.order.attachment.dto.AttachmentResponse;
import com.transport.order.attachment.exception.FileTooLargeException;
import com.transport.order.attachment.exception.InvalidFileException;
import com.transport.order.attachment.exception.OrderCancelledException;
import com.transport.order.attachment.exception.UnknownAssignmentException;
import com.transport.order.attachment.exception.UnsupportedFileTypeException;
import com.transport.order.attachment.model.AttachmentType;
import com.transport.order.attachment.service.AttachmentService;
import com.transport.order.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AttachmentController.class)
@Import(SecurityConfig.class)
class AttachmentControllerTest {

    private static final String URL = "/api/v1/assignments/{id}/attachments";
    private static final UUID ASSIGNMENT_ID = UUID.fromString("a1b2c3d4-0000-4000-8000-000000000002");

    private final MockMultipartFile file = new MockMultipartFile(
            "file", "guia.pdf", "application/pdf", "%PDF-1.7".getBytes()
    );

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttachmentService attachmentService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {

        mockMvc.perform(multipart(URL, ASSIGNMENT_ID).file(file))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(attachmentService);
    }

    @Test
    void shouldUploadFile() throws Exception {

        when(attachmentService.upload(any(), any())).thenReturn(response());

        mockMvc.perform(multipart(URL, ASSIGNMENT_ID).file(file).with(jwt()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DOCUMENT"))
                .andExpect(jsonPath("$.storageKey").doesNotExist());
    }

    @Test
    void shouldRequireFilePart() throws Exception {

        mockMvc.perform(multipart(URL, ASSIGNMENT_ID).with(jwt()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_FILE"));
    }

    @Test
    void shouldRejectNonMultipartRequest() throws Exception {

        mockMvc.perform(post(URL, ASSIGNMENT_ID)
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void shouldMapFailureToProblemDetail(
            RuntimeException failure,
            int expectedStatus,
            String expectedCode
    ) throws Exception {

        when(attachmentService.upload(any(), any())).thenThrow(failure);

        mockMvc.perform(multipart(URL, ASSIGNMENT_ID).file(file).with(jwt()))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode));
    }

    @Test
    void shouldListAttachments() throws Exception {

        when(attachmentService.findByAssignmentId(ASSIGNMENT_ID)).thenReturn(List.of(response()));

        mockMvc.perform(get(URL, ASSIGNMENT_ID).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].originalName").value("guia.pdf"));
    }

    private static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new InvalidFileException("vacío"), 400, "INVALID_FILE"),
                Arguments.of(new UnsupportedFileTypeException(), 415, "UNSUPPORTED_FILE_TYPE"),
                Arguments.of(new FileTooLargeException(), 413, "FILE_TOO_LARGE"),
                Arguments.of(new MaxUploadSizeExceededException(1), 413, "FILE_TOO_LARGE"),
                Arguments.of(new MultipartException("roto"), 400, "INVALID_MULTIPART"),
                Arguments.of(new UnknownAssignmentException(ASSIGNMENT_ID), 404, "ASSIGNMENT_NOT_FOUND"),
                Arguments.of(new OrderCancelledException(ASSIGNMENT_ID), 409, "ORDER_CANCELLED")
        );
    }

    private AttachmentResponse response() {
        return new AttachmentResponse(
                UUID.randomUUID(), ASSIGNMENT_ID, AttachmentType.DOCUMENT, "guia.pdf",
                "application/pdf", 8, Instant.parse("2026-12-10T10:00:00Z")
        );
    }
}
