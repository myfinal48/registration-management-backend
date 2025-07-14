package com._projects.registration.controller.auth;

import com._projects.registration.dto.auth.AuthResponse;
import com._projects.registration.dto.auth.LoginRequest;
import com._projects.registration.dto.auth.RegisterRequest;
import com._projects.registration.model.security.Role;
import com._projects.registration.service.security.AuthService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("${api.prefix}/auth") // Base path for authentication endpoints
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @PostMapping("/register")
  public ResponseEntity<AuthResponse> register(
      @Valid @RequestBody RegisterRequest request // Validate the request body
  ) {
    try {
      return ResponseEntity.ok(authService.register(request));
    } catch (IllegalArgumentException e) {
      // Handle cases like username/email already exists
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
    } catch (Exception e) {
      // Catch other potential exceptions during registration
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Registration failed", e);
    }
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(
      @Valid @RequestBody LoginRequest request // Validate the request body
  ) {
    try {
      return ResponseEntity.ok(authService.login(request));
    } catch (Exception e) {
      // Handles AuthenticationException and others
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login failed: Invalid credentials", e);
    }
  }

  @GetMapping("/google")
  public void redirectToGoogle(@RequestParam(value = "role", required = false) Role role, HttpServletResponse response,
      HttpSession session) throws IOException {
    if (role != null)
      session.setAttribute("OAUTH2_ROLE", role);
    response.sendRedirect("/oauth2/authorization/google");
  }

  @GetMapping("/github")
  public void redirectToGithub(@RequestParam(value = "role", required = false) Role role, HttpServletResponse response,
      HttpSession session) throws IOException {
    if (role != null)
      session.setAttribute("OAUTH2_ROLE", role);
    response.sendRedirect("/oauth2/authorization/github");
  }
}