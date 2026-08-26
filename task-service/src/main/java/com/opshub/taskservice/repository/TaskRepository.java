package com.opshub.taskservice.repository;

import com.opshub.taskservice.domain.Task;
import com.opshub.taskservice.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByStatus(TaskStatus status);
    List<Task> findByAssignedUserId(Long assignedUserId);
    List<Task> findAllByOrderByCreatedAtDesc();
}
