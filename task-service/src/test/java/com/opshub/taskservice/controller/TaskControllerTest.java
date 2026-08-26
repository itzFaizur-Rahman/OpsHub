package com.opshub.taskservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opshub.taskservice.domain.Severity;
import com.opshub.taskservice.domain.TaskStatus;
import com.opshub.taskservice.domain.TaskType;
import com.opshub.taskservice.dto.TaskRequest;
import com.opshub.taskservice.dto.TaskResponse;
import com.opshub.taskservice.dto.TaskStatusUpdateRequest;
import com.opshub.taskservice.exception.GlobalExceptionHandler;
import com.opshub.taskservice.exception.TaskNotFoundException;
import com.opshub.taskservice.exception.UserServiceUnavailableException;
import com.opshub.taskservice.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@Import(GlobalExceptionHandler.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskService taskService;

    @Test
    @DisplayName("POST /tasks - 201 Created for BugTask")
    void createTask_Bug_Returns201() throws Exception {
        TaskRequest request = TaskRequest.builder()
                .title("Memory Leak in Worker Pool")
                .description("Off-heap buffers not released")
                .taskType(TaskType.BUG)
                .severity(Severity.CRITICAL)
                .stepsToReproduce("Run 10,000 batch jobs")
                .assignedUserId(1L)
                .build();

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .title(request.getTitle())
                .description(request.getDescription())
                .status(TaskStatus.TODO)
                .taskType(TaskType.BUG)
                .severity(Severity.CRITICAL)
                .stepsToReproduce(request.getStepsToReproduce())
                .assignedUserId(1L)
                .createdAt(Instant.now())
                .build();

        when(taskService.createTask(any(TaskRequest.class))).thenReturn(response);

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Memory Leak in Worker Pool"))
                .andExpect(jsonPath("$.taskType").value("BUG"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"));
    }

    @Test
    @DisplayName("POST /tasks - 503 Service Unavailable when User Service is down")
    void createTask_UserServiceDown_Returns503() throws Exception {
        TaskRequest request = TaskRequest.builder()
                .title("New OAuth2 Provider")
                .taskType(TaskType.FEATURE)
                .assignedUserId(2L)
                .build();

        when(taskService.createTask(any(TaskRequest.class)))
                .thenThrow(new UserServiceUnavailableException("User Service is currently unavailable. Unable to validate assigned user."));

        mockMvc.perform(post("/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value("User Service is currently unavailable. Unable to validate assigned user."));
    }

    @Test
    @DisplayName("GET /tasks/{id} - 404 Not Found")
    void getTaskById_NotFound_Returns404() throws Exception {
        when(taskService.getTaskById(eq(999L))).thenThrow(new TaskNotFoundException(999L));

        mockMvc.perform(get("/tasks/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Task not found with ID: 999"));
    }

    @Test
    @DisplayName("PUT /tasks/{id}/status - 200 OK")
    void updateTaskStatus_Returns200() throws Exception {
        TaskStatusUpdateRequest updateRequest = TaskStatusUpdateRequest.builder()
                .status(TaskStatus.DONE)
                .build();

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .title("Setup CI Pipeline")
                .status(TaskStatus.DONE)
                .taskType(TaskType.FEATURE)
                .build();

        when(taskService.updateTaskStatus(eq(1L), eq(TaskStatus.DONE))).thenReturn(response);

        mockMvc.perform(put("/tasks/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }
}
