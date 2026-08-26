package com.opshub.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opshub.userservice.domain.Role;
import com.opshub.userservice.dto.UserRequest;
import com.opshub.userservice.dto.UserResponse;
import com.opshub.userservice.exception.DuplicateEmailException;
import com.opshub.userservice.exception.GlobalExceptionHandler;
import com.opshub.userservice.exception.UserNotFoundException;
import com.opshub.userservice.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(GlobalExceptionHandler.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @Test
    @DisplayName("POST /users - 201 Created on valid input")
    void createUser_Returns201() throws Exception {
        UserRequest request = UserRequest.builder()
                .name("John Doe")
                .email("john@example.com")
                .role(Role.DEVELOPER)
                .build();

        UserResponse response = UserResponse.builder()
                .id(1L)
                .name("John Doe")
                .email("john@example.com")
                .role(Role.DEVELOPER)
                .roleTitle("Software Developer")
                .build();

        when(userService.createUser(any(UserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.role").value("DEVELOPER"));
    }

    @Test
    @DisplayName("POST /users - 400 Bad Request on blank name and invalid email")
    void createUser_InvalidInput_Returns400() throws Exception {
        UserRequest invalidRequest = UserRequest.builder()
                .name("")
                .email("invalid-email")
                .role(null)
                .build();

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
    }

    @Test
    @DisplayName("POST /users - 409 Conflict on duplicate email")
    void createUser_DuplicateEmail_Returns409() throws Exception {
        UserRequest request = UserRequest.builder()
                .name("John Doe")
                .email("john@example.com")
                .role(Role.DEVELOPER)
                .build();

        when(userService.createUser(any(UserRequest.class)))
                .thenThrow(new DuplicateEmailException("john@example.com"));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("A user with email 'john@example.com' already exists."));
    }

    @Test
    @DisplayName("GET /users/{id} - 404 Not Found on non-existent ID")
    void getUserById_NotFound_Returns404() throws Exception {
        when(userService.getUserById(eq(999L))).thenThrow(new UserNotFoundException(999L));

        mockMvc.perform(get("/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("User not found with ID: 999"));
    }

    @Test
    @DisplayName("GET /users - 200 OK returns all users")
    void getAllUsers_Returns200() throws Exception {
        UserResponse u1 = UserResponse.builder().id(1L).name("User 1").email("u1@test.com").role(Role.QA).roleTitle("Quality Assurance Engineer").build();
        when(userService.getAllUsers()).thenReturn(List.of(u1));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("User 1"));
    }
}
