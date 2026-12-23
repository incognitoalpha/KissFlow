package com.ibpa.auth.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserSerializationTest {

    @Test
    void serializingUser_neverExposesPasswordHash() throws Exception {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setDisplayName("Test User");
        user.setPasswordHash("$2a$10$super-secret-hash");

        String json = new ObjectMapper().writeValueAsString(user);

        assertTrue(json.contains("user@example.com"));
        assertFalse(json.contains("passwordHash"));
        assertFalse(json.contains("super-secret-hash"));
    }
}
