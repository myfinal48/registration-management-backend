package com._projects.registration.dto.auth;


import com._projects.registration.model.security.Role;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUserRequestDTO {
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Role role;
}
