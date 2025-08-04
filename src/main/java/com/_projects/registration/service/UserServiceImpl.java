package com._projects.registration.service;

import com._projects.registration.dto.auth.CreateCandidateRequestDTO;
import com._projects.registration.dto.auth.RegisterRequest;
import com._projects.registration.dto.auth.UpdateUserRequestDTO;
import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.security.UserRepository;
import com._projects.registration.service.email.EmailService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final EmailService emailService;

  @Override
  @Transactional
  public User createUser(RegisterRequest user) {
    User newUser = new User();
    Objects.requireNonNull(user, "User cannot be null");
    if (!StringUtils.hasText(user.getPassword())) {
      throw new IllegalArgumentException("Password cannot be empty for new user");
    }
    if (userRepository.findByEmail(user.getEmail()).isPresent()) {
      throw new IllegalArgumentException("Email already exists: " + user.getEmail());
    }
    if (StringUtils.hasText(user.getUsername()) && userRepository.findByUsername(user.getUsername()).isPresent()) {
      throw new IllegalArgumentException("Username already exists: " + user.getUsername());
    }

    String rawPassword = user.getPassword();
    newUser.setPassword(passwordEncoder.encode(rawPassword));
    newUser.setUsername(user.getUsername());
    newUser.setEmail(user.getEmail());
    newUser.setFirstName(user.getFirstName());
    newUser.setLastName(user.getLastName());
    newUser.setRole(user.getRole());
    User savedUser = userRepository.save(newUser);

    if (savedUser.getEmail() != null) {
        String subject = "Welcome to the platform - Your access";
        String body = "Hello " + savedUser.getFirstName() + ",\n\n" +
            "Your account has been created successfully.\n" +
            "Username : " + savedUser.getEmail() + "\n" +
            "Password : " + rawPassword + "\n" +
            "Please change your password at first login.";
        try {
            emailService.sendEmail(savedUser.getEmail(), subject, body);
        } catch (Exception e) {
            System.err.println("Error sending welcome email to user (" + savedUser.getEmail() + ") : " + e.getMessage());
        }
    }
    return savedUser;
  }

  @Override
  @Transactional
  public User updateUser(Long userId, UpdateUserRequestDTO userUpdates) {
    Objects.requireNonNull(userId, "User ID cannot be null for update");
    Objects.requireNonNull(userUpdates, "User updates cannot be null");

    User existingUser = userRepository.findById(userId)
        .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));

    existingUser.setFirstName(userUpdates.getFirstName());
    existingUser.setUsername(userUpdates.getUsername());
    existingUser.setEmail(userUpdates.getEmail());
    existingUser.setLastName(userUpdates.getLastName());
    existingUser.setRole(userUpdates.getRole());
    return userRepository.save(existingUser);
  }

  @Override
  @Transactional
  public void deleteUser(Long userId) {
    if (!userRepository.existsById(userId)) {
      throw new EntityNotFoundException("User not found with ID: " + userId);
    }
    userRepository.deleteById(userId);
  }

  @Override
  @Transactional(readOnly = true)
  public User getUserById(Long userId) {
    return userRepository.findById(userId)
        .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));
  }

  @Override
  @Transactional(readOnly = true)
  public List<User> getAllUsers() {
    return userRepository.findAll();
  }

  @Override
  @Transactional(readOnly = true)
  public List<User> getUsersByRole(Role role) {
    Objects.requireNonNull(role, "Role cannot be null for filtering");
    return userRepository.findByRole(role);
  }

  @Override
  @Transactional
  public User createCandidate(CreateCandidateRequestDTO dto) {
    User newUser = new User();

    if (!StringUtils.hasText(dto.getPassword())) {
      throw new IllegalArgumentException("Password cannot be empty for new user");
    }
    if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
      throw new IllegalArgumentException("Email already exists: " + dto.getEmail());
    }
    if (StringUtils.hasText(dto.getUsername()) && userRepository.findByUsername(dto.getUsername()).isPresent()) {
      throw new IllegalArgumentException("Username already exists: " + dto.getUsername());
    }
    
    newUser.setUsername(dto.getUsername());
    newUser.setEmail(dto.getEmail());
    newUser.setPassword(passwordEncoder.encode(dto.getPassword()));
    newUser.setFirstName(dto.getFirstName());
    newUser.setLastName(dto.getLastName());
    newUser.setRole(Role.CANDIDATE);

    return userRepository.save(newUser);
  }
}