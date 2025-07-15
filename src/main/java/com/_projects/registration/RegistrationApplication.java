package com._projects.registration;


import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.retry.annotation.EnableRetry;

import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.security.UserRepository;

import lombok.RequiredArgsConstructor;

@EnableAsync
@EnableRetry
@SpringBootApplication
@RequiredArgsConstructor
public class RegistrationApplication {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public static void main(String[] args) {
		SpringApplication.run(RegistrationApplication.class, args);
	}

	@Bean
	public CommandLineRunner createDefaultUser(){
		return args -> {
			String adminEmail = "admin@admin.com";
			if (userRepository.findByEmail(adminEmail).isEmpty()) {
				User adminUser = User.builder()
						.firstName("Admin")
						.lastName("User")
						.username("admin")
						.email(adminEmail)
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.ADMIN)
						.build();
				User candidateUser = User.builder()
						.firstName("Loïc")
						.lastName("Tamo")
						.username("candidate")
						.email("candidate@candidate.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.CANDIDATE)
						.build();
				User agentUser = User.builder()
						.firstName("Vincent")
						.lastName("Onana")
						.username("Agent")
						.email("agent@agent.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.AGENT)
						.build();
				User financialUser = User.builder()
						.firstName("Yannick")
						.lastName("Homsi")
						.username("financial")
						.email("financial@financial.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.FINANCIAL)
						.build();
				userRepository.save(adminUser);
				userRepository.save(candidateUser);
				userRepository.save(agentUser);
				userRepository.save(financialUser);
				System.out.println(">>> Default admin user created: " + adminEmail);
			} else {
				System.out.println(">>> Admin user already exists.");
			}
		};
	}

}
