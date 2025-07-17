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
	private final com._projects.registration.repository.core.SessionRepository sessionRepository;

	public static void main(String[] args) {
		SpringApplication.run(RegistrationApplication.class, args);
	}

	@Bean
	public CommandLineRunner createDefaultUser(){
		return args -> {
			// Create admin user if not exists
			String adminEmail = "admin@admin.com";
			if (userRepository.findByEmail(adminEmail).isEmpty()) {
				User adminUser = User.builder()
						.firstName("Admin")
						.lastName("User")
						.username("admin")
						.email(adminEmail)
						.password(passwordEncoder.encode("password"))
						.role(Role.ADMIN)
						.build();
				userRepository.save(adminUser);
				System.out.println(">>> Admin user created: " + adminEmail);
			} else {
				System.out.println(">>> Admin user already exists.");
			}
			
			// Create candidate user 1 if not exists
			String candidate1Email = "candidate@candidate.com";
			if (userRepository.findByEmail(candidate1Email).isEmpty()) {
				User candidateUser1 = User.builder()
						.firstName("Loïc")
						.lastName("Tamo")
						.username("candidate")
						.email(candidate1Email)
						.password(passwordEncoder.encode("password"))
						.role(Role.CANDIDATE)
						.build();
				userRepository.save(candidateUser1);
				System.out.println(">>> Candidate user created: " + candidate1Email);
			}
			
			// Create candidate user 2 if not exists
			String candidate2Email = "belvi@gmail.com";
			if (userRepository.findByEmail(candidate2Email).isEmpty()) {
				User candidateUser2 = User.builder()
						.firstName("belvi")
						.lastName("pachinco")
						.username("belvi")
						.email(candidate2Email)
						.password(passwordEncoder.encode("password"))
						.role(Role.CANDIDATE)
						.build();
				userRepository.save(candidateUser2);
				System.out.println(">>> Candidate user created: " + candidate2Email);
			}
			
			// Create candidate user 3 if not exists
			String candidate3Email = "yopo@gmail.com";
			if (userRepository.findByEmail(candidate3Email).isEmpty()) {
				User candidateUser3 = User.builder()
						.firstName("yapi")
						.lastName("yapou")
						.username("yapoyapi")
						.email(candidate3Email)
						.password(passwordEncoder.encode("password"))
						.role(Role.CANDIDATE)
						.build();
				userRepository.save(candidateUser3);
				System.out.println(">>> Candidate user created: " + candidate3Email);
			}
			
			// Create agent user if not exists
			String agentEmail = "agent@agent.com";
			if (userRepository.findByEmail(agentEmail).isEmpty()) {
				User agentUser = User.builder()
						.firstName("Vincent")
						.lastName("Onana")
						.username("Agent")
						.email(agentEmail)
						.password(passwordEncoder.encode("password"))
						.role(Role.AGENT)
						.build();
				userRepository.save(agentUser);
				System.out.println(">>> Agent user created: " + agentEmail);
			}
			
			// Create financial user if not exists
			String financialEmail = "financial@financial.com";
			if (userRepository.findByEmail(financialEmail).isEmpty()) {
				User financialUser = User.builder()
						.firstName("Yannick")
						.lastName("Homsi")
						.username("financial")
						.email(financialEmail)
						.password(passwordEncoder.encode("password"))
						.role(Role.FINANCIAL)
						.build();
				userRepository.save(financialUser);
				System.out.println(">>> Financial user created: " + financialEmail);
			}
			
			// Create default session (always check)
			if (sessionRepository.count() == 0) {
				com._projects.registration.model.core.Session defaultSession = new com._projects.registration.model.core.Session();
				defaultSession.setName("Session 2025");
				defaultSession.setYear("2025");
				defaultSession.setStartDate(java.time.LocalDate.now().minusDays(10));
				defaultSession.setEndDate(java.time.LocalDate.now().plusDays(90));
				defaultSession.setRegistrationFee(new java.math.BigDecimal("15000"));
				sessionRepository.save(defaultSession);
				System.out.println(">>> Default session created: Session 2025");
			} else {
				System.out.println(">>> Session already exists: " + sessionRepository.count() + " sessions found");
			}
		};
	}

}
