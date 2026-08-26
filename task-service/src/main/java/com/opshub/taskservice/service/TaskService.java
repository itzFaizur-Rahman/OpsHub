package com.opshub.taskservice.service;

import com.opshub.taskservice.client.UserServiceClient;
import com.opshub.taskservice.client.dto.UserDto;
import com.opshub.taskservice.domain.*;
import com.opshub.taskservice.dto.TaskRequest;
import com.opshub.taskservice.dto.TaskResponse;
import com.opshub.taskservice.exception.InvalidStatusTransitionException;
import com.opshub.taskservice.exception.TaskNotFoundException;
import com.opshub.taskservice.repository.TaskRepository;
import com.opshub.taskservice.strategy.NotificationStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserServiceClient userServiceClient;
    private final Map<String, NotificationStrategy> notificationStrategies;

    @Transactional
    public TaskResponse createTask(TaskRequest request) {
        // Cross-service validation: verify assigned user exists in User Service
        UserDto assignedUser = null;
        if (request.getAssignedUserId() != null) {
            assignedUser = userServiceClient.validateAndFetchUser(request.getAssignedUserId());
        }

        TaskStatus status = request.getStatus() != null ? request.getStatus() : TaskStatus.TODO;
        Task task;

        // Polymorphic creation based on TaskType
        if (request.getTaskType() == TaskType.BUG) {
            task = BugTask.builder()
                    .title(request.getTitle().trim())
                    .description(request.getDescription())
                    .status(status)
                    .assignedUserId(request.getAssignedUserId())
                    .createdAt(Instant.now())
                    .severity(request.getSeverity() != null ? request.getSeverity() : Severity.MEDIUM)
                    .stepsToReproduce(request.getStepsToReproduce())
                    .build();
        } else if (request.getTaskType() == TaskType.FEATURE) {
            task = FeatureTask.builder()
                    .title(request.getTitle().trim())
                    .description(request.getDescription())
                    .status(status)
                    .assignedUserId(request.getAssignedUserId())
                    .createdAt(Instant.now())
                    .storyPoints(request.getStoryPoints())
                    .targetRelease(request.getTargetRelease())
                    .build();
        } else {
            throw new IllegalArgumentException("Unsupported task type: " + request.getTaskType());
        }

        Task savedTask = taskRepository.save(task);

        // Polymorphic Strategy execution for notification
        NotificationStrategy strategy = resolveStrategy(request.getNotificationChannel());
        String recipient = assignedUser != null ? assignedUser.getEmail() : "team-broadcast@opshub.io";
        String notificationMessage = String.format("New %s created: [#%d] %s (Status: %s)",
                savedTask.getTaskType(), savedTask.getId(), savedTask.getTitle(), savedTask.getStatus());
        strategy.sendNotification(recipient, notificationMessage);

        return TaskResponse.fromEntity(savedTask);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
        return TaskResponse.fromEntity(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasks(TaskStatus status) {
        List<Task> tasks;
        if (status != null) {
            tasks = taskRepository.findByStatus(status);
        } else {
            tasks = taskRepository.findAllByOrderByCreatedAtDesc();
        }
        return tasks.stream()
                .map(TaskResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public TaskResponse updateTaskStatus(Long id, TaskStatus newStatus) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

        if (!task.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot transition task #%d status from %s to %s", id, task.getStatus(), newStatus));
        }

        TaskStatus oldStatus = task.getStatus();
        task.setStatus(newStatus);
        Task updatedTask = taskRepository.save(task);

        // Notify of transition via Console strategy
        NotificationStrategy strategy = resolveStrategy("CONSOLE");
        strategy.sendNotification("task-updates@opshub.io",
                String.format("Task #%d [%s] transitioned from %s -> %s", id, task.getTitle(), oldStatus, newStatus));

        return TaskResponse.fromEntity(updatedTask);
    }

    @Transactional
    public void deleteTask(Long id) {
        if (!taskRepository.existsById(id)) {
            throw new TaskNotFoundException(id);
        }
        taskRepository.deleteById(id);
    }

    private NotificationStrategy resolveStrategy(String channel) {
        if ("EMAIL".equalsIgnoreCase(channel)) {
            return notificationStrategies.getOrDefault("emailNotificationStrategy",
                    notificationStrategies.get("consoleNotificationStrategy"));
        }
        return notificationStrategies.getOrDefault("consoleNotificationStrategy",
                notificationStrategies.values().iterator().next());
    }
}
