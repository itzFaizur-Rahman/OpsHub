package com.opshub.userservice.domain;

public enum Role {
    DEVELOPER("Software Developer", false, true),
    MANAGER("Project / Engineering Manager", true, true),
    QA("Quality Assurance Engineer", false, true);

    private final String title;
    private final boolean canApproveTasks;
    private final boolean canBeAssignedTasks;

    Role(String title, boolean canApproveTasks, boolean canBeAssignedTasks) {
        this.title = title;
        this.canApproveTasks = canApproveTasks;
        this.canBeAssignedTasks = canBeAssignedTasks;
    }

    public String getTitle() {
        return title;
    }

    public boolean canApproveTasks() {
        return canApproveTasks;
    }

    public boolean canBeAssignedTasks() {
        return canBeAssignedTasks;
    }
}
