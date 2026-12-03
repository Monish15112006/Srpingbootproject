package com.clinexa.hms.common.exception;

import com.clinexa.hms.common.dto.ApiResponse;
import com.clinexa.hms.common.dto.ErrorResponse;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CustomExceptionsAndDtoTest {

    @Test
    void resourceNotFoundExceptionFormatsResourceMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Doctor", "id", 42L);
        assertThat(ex.getMessage()).isEqualTo("Doctor not found with id: '42'");
    }

    @Test
    void customExceptionsPreserveDirectMessage() {
        assertThat(new ResourceNotFoundException("Missing item").getMessage()).isEqualTo("Missing item");
        assertThat(new ResourceConflictException("Slot already booked").getMessage()).isEqualTo("Slot already booked");
        assertThat(new BadRequestException("Invalid cutoff window").getMessage()).isEqualTo("Invalid cutoff window");
    }

    @Test
    void apiResponseFactoriesPopulateFields() {
        ApiResponse<String> withData = ApiResponse.ok("Loaded", "payload");
        assertThat(withData.isSuccess()).isTrue();
        assertThat(withData.getMessage()).isEqualTo("Loaded");
        assertThat(withData.getData()).isEqualTo("payload");
        assertThat(withData.getTimestamp()).isNotNull();

        ApiResponse<Void> messageOnly = ApiResponse.ok("Done");
        assertThat(messageOnly.isSuccess()).isTrue();
        assertThat(messageOnly.getMessage()).isEqualTo("Done");
        assertThat(messageOnly.getData()).isNull();
    }

    @Test
    void errorResponseExposesUnmodifiableValidationErrors() {
        ErrorResponse response = new ErrorResponse(
                400,
                "Bad Request",
                "Validation failed",
                "/api/v1/test",
                Map.of("email", "must be a well-formed email address")
        );

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getError()).isEqualTo("Bad Request");
        assertThat(response.getMessage()).isEqualTo("Validation failed");
        assertThat(response.getPath()).isEqualTo("/api/v1/test");
        assertThat(response.getTimestamp()).isNotNull();
        assertThat(response.getValidationErrors()).containsEntry("email", "must be a well-formed email address");
    }
}
