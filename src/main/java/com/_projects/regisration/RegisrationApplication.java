package com._projects.regisration;


import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import com._projects.regisration.model.security.Role;
import com._projects.regisration.model.security.User;
import com._projects.regisration.repository.security.UserRepository;

import lombok.RequiredArgsConstructor;

@SpringBootApplication
@RequiredArgsConstructor
public class RegisrationApplication {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public static void main(String[] args) {
		SpringApplication.run(RegisrationApplication.class, args);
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
						.firstName("Alex")
						.lastName("Ken")
						.username("candidate")
						.email("candidate@candidate.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.CANDIDATE)
						.build();
				User validationAgentUser = User.builder()
						.firstName("Pepper")
						.lastName("Nyangono")
						.username("validationAgent")
						.email("validationagent@validationagent.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.VALIDATION_AGENT)
						.build();
				User financialAnalystUser = User.builder()
						.firstName("Nyangono")
						.lastName("Yannick")
						.username("financialAnalyst")
						.email("financialanalyst@financialanalyst.com")
						.password(passwordEncoder.encode("password")) // Encode the password
						.role(Role.FINANCIAL_ANALYST)
						.build();
				userRepository.save(adminUser);
				userRepository.save(candidateUser);
				userRepository.save(validationAgentUser);
				userRepository.save(financialAnalystUser);
				System.out.println(">>> Default admin user created: " + adminEmail);
			} else {
				System.out.println(">>> Admin user already exists.");
			}
		};
	}

}
