package com.opshub.taskservice.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.opshub.taskservice.domain.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskResponse {

    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskType taskType;
    private Long assignedUserId;
    private Instant createdAt;

    // BugTask fields
    private Severity severity;
    private String stepsToReproduce;

    // FeatureTask fields
    private Integer storyPoints;
    private String targetRelease;

    public static TaskResponse fromEntity(Task task) {
        TaskResponse.TaskResponseBuilder builder = TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .taskType(task.getTaskType())
                .assignedUserId(task.getAssignedUserId())
                .createdAt(task.getCreatedAt());

        if (task instanceof BugTask bug) {
            builder.severity(bug.getSeverity())
                    .stepsToReproduce(bug.getStepsToReproduce());
        } else if (task instanceof FeatureTask feature) {
            builder.storyPoints(feature.getStoryPoints())
                    .targetRelease(feature.getTargetRelease());
        }

        return builder.build();
    }
}
