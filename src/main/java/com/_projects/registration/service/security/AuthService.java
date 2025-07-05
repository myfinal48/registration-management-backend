package com._projects.registration.service.security;

import com._projects.registration.dto.auth.AuthResponse;
import com._projects.registration.dto.auth.LoginRequest;
import com._projects.registration.dto.auth.RegisterRequest;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.security.UserRepository;
import lombok.RequiredArgsConstructor;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;

import java.time.LocalDateTime;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditLogService auditLogService;

    /**
     * Registers a new user.
     *
     * @param request The registration request details.
     * @return AuthResponse containing the JWT token for the newly registered user.
     * @throws IllegalArgumentException if username or email already exists.
     */
    public AuthResponse register(RegisterRequest request) {
        // Check if username or email already exists
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }

        var user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword())) // Encode password
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(request.getRole())
                .build();

        userRepository.save(user); // Save the new user

        // Generate JWT token for the new user
        var jwtToken = jwtService.generateToken(user);
        return AuthResponse.builder()
                .token(jwtToken)
                .build();
    }

    /**
     * Authenticates a user and returns a JWT token.
     *
     * @param request The login request details.
     * @return AuthResponse containing the JWT token upon successful authentication.
     * @throws AuthenticationException if authentication fails.
     */
    public AuthResponse login(LoginRequest request) {
        // Authenticate the user using Spring Security's AuthenticationManager
        // This will use our UserDetailsServiceImpl and PasswordEncoder
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(), // Use email from LoginRequest
                        request.getPassword()
                )
        );

        // If authentication is successful, find the user by email
        var user = userRepository.findByEmail(request.getEmail()) // Find by email
                .orElseThrow(() -> new IllegalStateException("User not found after successful authentication")); // Should not happen

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);
        // Connection logging - temporairement désactivé pour éviter l'erreur de contrainte
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user.getId());
            logDto.setUserRole(user.getRole().name());
            logDto.setActionType(ActionType.LOGIN);
            logDto.setTarget(null); // No specific target for a connection
            logDto.setTargetId(null);
            logDto.setSuccess(true);
            logDto.setDetails("Successful login");
            auditLogService.log(logDto);
        } catch (Exception e) {
            // Log l'erreur mais ne pas faire échouer l'authentification
            System.err.println("Erreur lors du logging d'audit: " + e.getMessage());
        }

        // Generate JWT token
        var jwtToken = jwtService.generateToken(user);
        return AuthResponse.builder()
                .token(jwtToken)
                .user(user) // Add the user object to the response
                .build();
    }
}