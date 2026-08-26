package com.opshub.taskservice.service;

import com.opshub.taskservice.client.UserServiceClient;
import com.opshub.taskservice.client.dto.UserDto;
import com.opshub.taskservice.domain.*;
import com.opshub.taskservice.dto.TaskRequest;
import com.opshub.taskservice.dto.TaskResponse;
import com.opshub.taskservice.exception.InvalidStatusTransitionException;
import com.opshub.taskservice.exception.UserNotFoundException;
import com.opshub.taskservice.exception.UserServiceUnavailableException;
import com.opshub.taskservice.repository.TaskRepository;
import com.opshub.taskservice.strategy.ConsoleNotificationStrategy;
import com.opshub.taskservice.strategy.EmailNotificationStrategy;
import com.opshub.taskservice.strategy.NotificationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserServiceClient userServiceClient;

    @Mock
    private ConsoleNotificationStrategy consoleStrategy;

    @Mock
    private EmailNotificationStrategy emailStrategy;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        Map<String, NotificationStrategy> strategies = new HashMap<>();
        strategies.put("consoleNotificationStrategy", consoleStrategy);
        strategies.put("emailNotificationStrategy", emailStrategy);

        taskService = new TaskService(taskRepository, userServiceClient, strategies);
    }

    @Test
    @DisplayName("Should create BugTask with valid assigned user and console notification")
    void createBugTask_Success() {
        TaskRequest request = TaskRequest.builder()
                .title("NullPointerException on checkout")
                .description("Occurs when cart has expired tokens")
                .taskType(TaskType.BUG)
                .severity(Severity.HIGH)
                .stepsToReproduce("1. Add item\n2. Wait 1 hour\n3. Click Checkout")
                .assignedUserId(1L)
                .notificationChannel("CONSOLE")
                .build();

        UserDto mockUser = UserDto.builder()
                .id(1L)
                .name("Alice")
                .email("alice@opshub.io")
                .role("DEVELOPER")
                .build();

        BugTask savedBug = BugTask.builder()
                .id(10L)
                .title(request.getTitle())
                .description(request.getDescription())
                .status(TaskStatus.TODO)
                .assignedUserId(1L)
                .severity(Severity.HIGH)
                .stepsToReproduce(request.getStepsToReproduce())
                .createdAt(Instant.now())
                .build();

        when(userServiceClient.validateAndFetchUser(1L)).thenReturn(mockUser);
        when(taskRepository.save(any(BugTask.class))).thenReturn(savedBug);

        TaskResponse response = taskService.createTask(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getTaskType()).isEqualTo(TaskType.BUG);
        assertThat(response.getSeverity()).isEqualTo(Severity.HIGH);
        assertThat(response.getStatus()).isEqualTo(TaskStatus.TODO);

        verify(userServiceClient, times(1)).validateAndFetchUser(1L);
        verify(consoleStrategy, times(1)).sendNotification(eq("alice@opshub.io"), anyString());
    }

    @Test
    @DisplayName("Should create FeatureTask with email notification")
    void createFeatureTask_Success() {
        TaskRequest request = TaskRequest.builder()
                .title("Implement Dark Mode UI")
                .description("Support system theme detection")
                .taskType(TaskType.FEATURE)
                .storyPoints(5)
                .targetRelease("v2.1.0")
                .assignedUserId(2L)
                .notificationChannel("EMAIL")
                .build();

        UserDto mockUser = UserDto.builder()
                .id(2L)
                .name("Bob")
                .email("bob@opshub.io")
                .role("DEVELOPER")
                .build();

        FeatureTask savedFeature = FeatureTask.builder()
                .id(11L)
                .title(request.getTitle())
                .description(request.getDescription())
                .status(TaskStatus.TODO)
                .assignedUserId(2L)
                .storyPoints(5)
                .targetRelease("v2.1.0")
                .createdAt(Instant.now())
                .build();

        when(userServiceClient.validateAndFetchUser(2L)).thenReturn(mockUser);
        when(taskRepository.save(any(FeatureTask.class))).thenReturn(savedFeature);

        TaskResponse response = taskService.createTask(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(11L);
        assertThat(response.getTaskType()).isEqualTo(TaskType.FEATURE);
        assertThat(response.getStoryPoints()).isEqualTo(5);
        assertThat(response.getTargetRelease()).isEqualTo("v2.1.0");

        verify(emailStrategy, times(1)).sendNotification(eq("bob@opshub.io"), anyString());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when User Service returns not found")
    void createTask_UserNotFound() {
        TaskRequest request = TaskRequest.builder()
                .title("Sample Bug")
                .taskType(TaskType.BUG)
                .assignedUserId(999L)
                .build();

        when(userServiceClient.validateAndFetchUser(999L))
                .thenThrow(new UserNotFoundException(999L));

        assertThatThrownBy(() -> taskService.createTask(request))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("999");

        verify(taskRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw UserServiceUnavailableException when User Service is offline/down (503 Fallback)")
    void createTask_UserServiceUnavailable() {
        TaskRequest request = TaskRequest.builder()
                .title("Sample Feature")
                .taskType(TaskType.FEATURE)
                .assignedUserId(1L)
                .build();

        when(userServiceClient.validateAndFetchUser(1L))
                .thenThrow(new UserServiceUnavailableException("User Service is currently unavailable. Unable to validate assigned user."));

        assertThatThrownBy(() -> taskService.createTask(request))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessageContaining("User Service is currently unavailable");

        verify(taskRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update status from TODO to IN_PROGRESS successfully")
    void updateTaskStatus_Success() {
        BugTask task = BugTask.builder()
                .id(1L)
                .title("Fix Login")
                .status(TaskStatus.TODO)
                .createdAt(Instant.now())
                .build();

        when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse updated = taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

        assertThat(updated.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        verify(taskRepository, times(1)).save(task);
    }

    @Test
    @DisplayName("Should filter tasks by status")
    void getTasks_WithStatusFilter() {
        BugTask bug = BugTask.builder().id(1L).title("Bug 1").status(TaskStatus.TODO).createdAt(Instant.now()).build();
        when(taskRepository.findByStatus(TaskStatus.TODO)).thenReturn(List.of(bug));

        List<TaskResponse> responses = taskService.getTasks(TaskStatus.TODO);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getTitle()).isEqualTo("Bug 1");
    }
}
