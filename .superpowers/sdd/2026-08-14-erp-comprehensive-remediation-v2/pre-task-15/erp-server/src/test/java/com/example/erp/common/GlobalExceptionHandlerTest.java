package com.example.erp.common;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class GlobalExceptionHandlerTest {
    @Test
    void recognizedDatabaseConstraintConflictsReturnHttp409() throws Exception {
        var mvc = standaloneSetup(new ConstraintController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        mvc.perform(post("/constraint-conflict"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value(409))
            .andExpect(jsonPath("$.message").value("数据冲突，请检查唯一字段或关联数据"));
    }

    @Test
    void unknownDatabaseIntegrityFailuresRemainHttp500() throws Exception {
        var mvc = standaloneSetup(new ConstraintController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        mvc.perform(post("/unknown-integrity-failure"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value(500))
            .andExpect(jsonPath("$.message").value("服务器内部错误"));

        mvc.perform(post("/integrity-failure-without-sql-cause"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value(500))
            .andExpect(jsonPath("$.message").value("服务器内部错误"));
    }

    @RestController
    private static class ConstraintController {
        @PostMapping("/constraint-conflict")
        void conflict() {
            throw new DataIntegrityViolationException("duplicate key", new SQLException("sensitive value", "23000", 1062));
        }

        @PostMapping("/unknown-integrity-failure")
        void unknownIntegrityFailure() {
            throw new DataIntegrityViolationException("unexpected integrity failure", new SQLException("sensitive value", "23000", 1048));
        }

        @PostMapping("/integrity-failure-without-sql-cause")
        void integrityFailureWithoutSqlCause() {
            throw new DataIntegrityViolationException("unexpected integrity failure");
        }
    }
}
