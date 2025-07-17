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
  private final PasswordEncoder passwordEncoder; // Needed for encoding password on create/update
  private final EmailService emailService;

  @Override
  @Transactional
  public User createUser(RegisterRequest user) {
    User newUser = new User();
    // Basic validation (more robust validation can be added)
    Objects.requireNonNull(user, "User cannot be null");
    if (!StringUtils.hasText(user.getPassword())) {
      throw new IllegalArgumentException("Password cannot be empty for new user");
    }
    if (userRepository.findByEmail(user.getEmail()).isPresent()) {
      throw new IllegalArgumentException("Email already exists: " + user.getEmail());
    }
    // Add username check if username is intended to be unique and is provided
    if (StringUtils.hasText(user.getUsername()) && userRepository.findByUsername(user.getUsername()).isPresent()) {
      throw new IllegalArgumentException("Username already exists: " + user.getUsername());
    }

    // Stocker le mot de passe en clair temporairement pour l'email
    String rawPassword = user.getPassword();
    // Encode password before saving
    newUser.setPassword(passwordEncoder.encode(rawPassword));
    newUser.setUsername(user.getUsername());
    newUser.setEmail(user.getEmail());
    newUser.setFirstName(user.getFirstName());
    newUser.setLastName(user.getLastName());
    newUser.setRole(user.getRole());
    User savedUser = userRepository.save(newUser);

    // Envoi d'un email au nouvel utilisateur avec ses credentials
    if (savedUser.getEmail() != null) {
        String subject = "Bienvenue sur la plateforme - Vos accès";
        String body = "Bonjour " + savedUser.getFirstName() + ",\n\n" +
            "Votre compte a été créé avec succès.\n" +
            "Identifiant : " + savedUser.getEmail() + "\n" +
            "Mot de passe : " + rawPassword + "\n" +
            "Merci de changer votre mot de passe à la première connexion.";
        try {
            emailService.sendEmail(savedUser.getEmail(), subject, body);
        } catch (Exception e) {
            System.err.println("Erreur lors de l'envoi de l'email de bienvenue à l'utilisateur (" + savedUser.getEmail() + ") : " + e.getMessage());
            // Optionnel : notifier un admin, loguer pour retry, etc.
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
        .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId)); // Throws exception if not
                                                                                              // found

    // Update mutable fields (prevent changing email/username for now, handle
    // password separately)
    existingUser.setFirstName(userUpdates.getFirstName());
    existingUser.setUsername(userUpdates.getUsername());
    existingUser.setEmail(userUpdates.getEmail());
    existingUser.setLastName(userUpdates.getLastName());
    existingUser.setRole(userUpdates.getRole());
    // Add other updatable fields here (e.g., enabled status)

    return userRepository.save(existingUser);
  }

  @Override
  @Transactional
  public void deleteUser(Long userId) {
    if (!userRepository.existsById(userId)) {
      throw new EntityNotFoundException("User not found with ID: " + userId);
    }
    // Consider adding checks (e.g., cannot delete the last admin)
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