package com._projects.registration.controller;

import com._projects.registration.dto.auth.CreateCandidateRequestDTO;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/staff") // New base path for staff-related info
@RequiredArgsConstructor
public class StaffController {

  private final UserService userService;

  // Endpoint specifically for getting users, accessible by multiple roles
  @GetMapping
  public ResponseEntity<List<User>> getAllStaff() {
    List<User> staff = userService.getAllUsers();
    // Consider returning a simpler DTO instead of the full User object if needed
    return ResponseEntity.ok(staff);
  }

  // Endpoint specifically for getting users, accessible by multiple roles
  @GetMapping("/{role}")
  public ResponseEntity<List<User>> getStaffByRole(@PathVariable Role role) {
    List<User> staff = userService.getUsersByRole(role);
    // Consider returning a simpler DTO instead of the full User object if needed
    return ResponseEntity.ok(staff);
  }

  @PostMapping("/candidate")
  public ResponseEntity<User> createCandidate(@RequestBody @Valid CreateCandidateRequestDTO dto) {
    return ResponseEntity.ok(userService.createCandidate(dto));
  }

  // Could add endpoints for other roles or staff lists here if needed
}