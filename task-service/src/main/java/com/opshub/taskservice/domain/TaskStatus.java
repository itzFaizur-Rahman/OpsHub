package com.opshub.taskservice.domain;

public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE;

    public boolean canTransitionTo(TaskStatus newStatus) {
        if (this == newStatus) {
            return true;
        }
        return switch (this) {
            case TODO -> newStatus == IN_PROGRESS || newStatus == DONE;
            case IN_PROGRESS -> newStatus == DONE || newStatus == TODO;
            case DONE -> newStatus == IN_PROGRESS || newStatus == TODO;
        };
    }
}
