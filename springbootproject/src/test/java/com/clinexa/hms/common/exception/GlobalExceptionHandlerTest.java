package com.clinexa.hms.common.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void handlesResourceNotFoundAs404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Patient not found with id: '99'"))
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void handlesResourceConflictAs409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Doctor already has an appointment at this slot"))
                .andExpect(jsonPath("$.path").value("/test/conflict"));
    }

    @Test
    void handlesBadRequestAs400() throws Exception {
        mockMvc.perform(get("/test/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Cancellation cutoff passed"))
                .andExpect(jsonPath("$.path").value("/test/bad-request"));
    }

    @Test
    void handlesMethodArgumentNotValidAs400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.name").value("Name is required"))
                .andExpect(jsonPath("$.path").value("/test/validate"));
    }

    @Test
    void handlesConstraintViolationAs400WithFieldErrors() throws Exception {
        mockMvc.perform(get("/test/constraint"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.doctorId").value("must be greater than 0"))
                .andExpect(jsonPath("$.path").value("/test/constraint"));
    }

    @Test
    void handlesAccessDeniedAs403() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("You do not have permission to perform this action"))
                .andExpect(jsonPath("$.path").value("/test/forbidden"));
    }

    @Test
    void handlesUnexpectedExceptionAs500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
                .andExpect(jsonPath("$.message", not(containsString("SELECT * FROM"))))
                .andExpect(jsonPath("$.path").value("/test/unexpected"));
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Patient", "id", 99L);
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new ResourceConflictException("Doctor already has an appointment at this slot");
        }

        @GetMapping("/bad-request")
        void badRequest() {
            throw new BadRequestException("Cancellation cutoff passed");
        }

        @PostMapping("/validate")
        void validate(@Valid @RequestBody ValidationPayload payload) {
        }

        @GetMapping("/constraint")
        void constraint() {
            @SuppressWarnings("unchecked")
            ConstraintViolation<Object> violation = Mockito.mock(ConstraintViolation.class);
            Path path = Mockito.mock(Path.class);
            Mockito.when(path.toString()).thenReturn("getSlots.doctorId");
            Mockito.when(violation.getPropertyPath()).thenReturn(path);
            Mockito.when(violation.getMessage()).thenReturn("must be greater than 0");
            throw new ConstraintViolationException(Set.of(violation));
        }

        @GetMapping("/forbidden")
        void forbidden() {
            throw new AccessDeniedException("Role mismatch");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new RuntimeException("SQL failure: SELECT * FROM users WHERE password_hash = 'secret'");
        }
    }

    static class ValidationPayload {
        @NotBlank(message = "Name is required")
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
