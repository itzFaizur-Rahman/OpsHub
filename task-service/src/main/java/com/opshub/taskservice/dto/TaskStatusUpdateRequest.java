package com.opshub.taskservice.dto;

import com.opshub.taskservice.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskStatusUpdateRequest {

    @NotNull(message = "Status cannot be null (TODO, IN_PROGRESS, DONE)")
    private TaskStatus status;
}
