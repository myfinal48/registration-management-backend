package com._projects.registration.service;

import com._projects.registration.dto.auth.CreateCandidateRequestDTO;
import com._projects.registration.dto.auth.RegisterRequest;
import com._projects.registration.dto.auth.UpdateUserRequestDTO;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;

import java.util.List;

public interface UserService {

    User createUser(RegisterRequest user);

    User updateUser(Long userId, UpdateUserRequestDTO user);

    void deleteUser(Long userId);

    User getUserById(Long userId);

    List<User> getAllUsers();

    List<User> getUsersByRole(Role role);

    User createCandidate(CreateCandidateRequestDTO dto);

    // Potentially add methods for password reset, enabling/disabling users etc.
}