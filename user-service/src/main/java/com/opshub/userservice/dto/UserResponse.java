package com.opshub.userservice.dto;

import com.opshub.userservice.domain.Role;
import com.opshub.userservice.domain.User;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private Role role;
    private String roleTitle;

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .roleTitle(user.getRole().getTitle())
                .build();
    }
}
