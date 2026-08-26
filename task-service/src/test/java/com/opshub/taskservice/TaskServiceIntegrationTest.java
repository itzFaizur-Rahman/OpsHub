package com.opshub.taskservice;

import com.opshub.taskservice.client.UserServiceClient;
import com.opshub.taskservice.client.dto.UserDto;
import com.opshub.taskservice.domain.Severity;
import com.opshub.taskservice.domain.TaskStatus;
import com.opshub.taskservice.domain.TaskType;
import com.opshub.taskservice.dto.TaskRequest;
import com.opshub.taskservice.dto.TaskResponse;
import com.opshub.taskservice.repository.TaskRepository;
import com.opshub.taskservice.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskServiceIntegrationTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private TaskRepository taskRepository;

    @MockBean
    private UserServiceClient userServiceClient;

    @BeforeEach
    void setUp() {
        taskRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration: Polymorphic Task Creation and Filtering in Spring Boot Context")
    void fullTaskLifecycleIntegrationTest() {
        // Mock cross-service call
        when(userServiceClient.validateAndFetchUser(1L)).thenReturn(
                UserDto.builder().id(1L).name("Tester").email("tester@opshub.io").role("DEVELOPER").build()
        );

        // 1. Create BugTask
        TaskRequest bugReq = TaskRequest.builder()
                .title("CSS Alignment Glitch")
                .description("Sidebar overlaps content on tablet")
                .taskType(TaskType.BUG)
                .severity(Severity.LOW)
                .stepsToReproduce("Resize browser to 768px")
                .assignedUserId(1L)
                .build();

        TaskResponse createdBug = taskService.createTask(bugReq);
        assertThat(createdBug.getId()).isNotNull();
        assertThat(createdBug.getTaskType()).isEqualTo(TaskType.BUG);
        assertThat(createdBug.getSeverity()).isEqualTo(Severity.LOW);

        // 2. Create FeatureTask
        TaskRequest featureReq = TaskRequest.builder()
                .title("Export Reports to CSV")
                .description("Downloadable audit trails")
                .taskType(TaskType.FEATURE)
                .storyPoints(3)
                .targetRelease("v1.5.0")
                .assignedUserId(1L)
                .build();

        TaskResponse createdFeature = taskService.createTask(featureReq);
        assertThat(createdFeature.getId()).isNotNull();
        assertThat(createdFeature.getTaskType()).isEqualTo(TaskType.FEATURE);
        assertThat(createdFeature.getStoryPoints()).isEqualTo(3);

        // 3. Query all tasks
        List<TaskResponse> allTasks = taskService.getTasks(null);
        assertThat(allTasks).hasSize(2);

        // 4. Update status
        TaskResponse updatedBug = taskService.updateTaskStatus(createdBug.getId(), TaskStatus.IN_PROGRESS);
        assertThat(updatedBug.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);

        // 5. Query with status filter
        List<TaskResponse> inProgressTasks = taskService.getTasks(TaskStatus.IN_PROGRESS);
        assertThat(inProgressTasks).hasSize(1);
        assertThat(inProgressTasks.get(0).getId()).isEqualTo(createdBug.getId());
    }
}
