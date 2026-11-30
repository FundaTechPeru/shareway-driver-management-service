package com.fundatech.shareway.drivermanagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Starts the service on a database that still has the users table from before email verification, the way a
 * deployed database looks. Hibernate ({@code ddl-auto=update}) must add {@code email_verified} with default
 * {@code true}, so the existing accounts keep logging in.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:legacy_migration;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:legacy/users-before-email-verification.sql"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LegacyAccountsMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void existingAccountsAreVerifiedAfterTheColumnIsAdded() {
        Boolean verified = jdbcTemplate.queryForObject(
                "SELECT email_verified FROM users WHERE email = 'old.user@upc.edu.pe'", Boolean.class);

        assertThat(verified).isTrue();
    }

    @Test
    void existingAccountsCanStillLogIn() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"old.user@upc.edu.pe\",\"password\":\"Secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
