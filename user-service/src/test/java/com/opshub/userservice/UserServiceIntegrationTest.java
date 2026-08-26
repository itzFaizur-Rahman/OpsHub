package com.opshub.userservice;

import com.opshub.userservice.domain.Role;
import com.opshub.userservice.domain.User;
import com.opshub.userservice.dto.UserRequest;
import com.opshub.userservice.dto.UserResponse;
import com.opshub.userservice.repository.UserRepository;
import com.opshub.userservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration: Create, Read, Update, Delete workflow in Spring Boot Context")
    void fullUserLifecycleIntegrationTest() {
        // 1. Create
        UserRequest createReq = UserRequest.builder()
                .name("Jane Developer")
                .email("jane@opshub.io")
                .role(Role.DEVELOPER)
                .build();

        UserResponse created = userService.createUser(createReq);
        assertThat(created.getId()).isNotNull();
        assertThat(created.getEmail()).isEqualTo("jane@opshub.io");

        // 2. Read by ID
        UserResponse fetched = userService.getUserById(created.getId());
        assertThat(fetched.getName()).isEqualTo("Jane Developer");

        // 3. Update
        UserRequest updateReq = UserRequest.builder()
                .name("Jane Lead Developer")
                .email("jane@opshub.io")
                .role(Role.MANAGER)
                .build();

        UserResponse updated = userService.updateUser(created.getId(), updateReq);
        assertThat(updated.getName()).isEqualTo("Jane Lead Developer");
        assertThat(updated.getRole()).isEqualTo(Role.MANAGER);

        // 4. List
        List<UserResponse> allUsers = userService.getAllUsers();
        assertThat(allUsers).hasSize(1);

        // 5. Delete
        userService.deleteUser(created.getId());
        assertThat(userRepository.findAll()).isEmpty();
    }
}
