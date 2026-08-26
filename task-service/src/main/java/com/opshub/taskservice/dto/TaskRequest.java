package com.opshub.taskservice.dto;

import com.opshub.taskservice.domain.Severity;
import com.opshub.taskservice.domain.TaskStatus;
import com.opshub.taskservice.domain.TaskType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskRequest {

    @NotBlank(message = "Task title is required")
    @Size(min = 3, max = 200, message = "Title must be between 3 and 200 characters")
    private String title;

    private String description;

    @NotNull(message = "Task type is required (BUG or FEATURE)")
    private TaskType taskType;

    private TaskStatus status; // defaults to TODO if null

    private Long assignedUserId;

    // BugTask specific fields
    private Severity severity;
    private String stepsToReproduce;

    // FeatureTask specific fields
    private Integer storyPoints;
    private String targetRelease;

    // Notification channel preference (CONSOLE or EMAIL, optional)
    private String notificationChannel;
}
