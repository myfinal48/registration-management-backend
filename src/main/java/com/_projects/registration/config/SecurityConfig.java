package com._projects.registration.config;

import com._projects.registration.model.security.Role;
import com._projects.registration.model.security.User;
import com._projects.registration.repository.security.UserRepository;
import com._projects.registration.service.security.JwtService;
import com._projects.registration.service.security.UserDetailsServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity; // Import for method security
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer; // For CSRF disabling
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import javax.servlet.http.HttpServletResponse;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Map;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS; // For JWT

import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

  private final UserDetailsServiceImpl userDetailsService;
  private final JwtAuthenticationFilter jwtAuthFilter;

  @Autowired
  private Environment env;

  @Autowired
  private UserRepository userRepository;
  @Autowired
  private JwtService jwtService;

  @Autowired
  private OAuth2AuthorizedClientService authorizedClientService;

  private static final String[] SWAGGER_WHITELIST = {
      "/v3/api-docs/**",
      "/swagger-ui/**",
      "/swagger-ui.html"
  };

  @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/staff/candidate").permitAll()
                        .requestMatchers(SWAGGER_WHITELIST).permitAll()
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/v1/steps/**").hasRole("CANDIDATE")
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oAuth2AuthenticationSuccessHandler(passwordEncoder()))
                );

        return http.build();
    }

  @Bean
  public AuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
    authProvider.setUserDetailsService(userDetailsService);
    authProvider.setPasswordEncoder(passwordEncoder());
    return authProvider;
  }

  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager();
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    String corsAllowedOrigins = env.getProperty("CORS_ALLOWED_ORIGINS", ",");
    List<String> allowedOrigins = Arrays.stream(corsAllowedOrigins.split(",")).map(String::trim).toList();
    configuration.setAllowedOrigins(allowedOrigins);
    configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
    configuration.setAllowedHeaders(Arrays.asList("Authorization", "Cache-Control", "Content-Type"));
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

  @Bean
  public AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler(PasswordEncoder passwordEncoder) {
    return (request, response, authentication) -> {
      OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
      OAuth2User oauthUser = oauthToken.getPrincipal();
      final String[] emailHolder = { oauthUser.getAttribute("email") };
      String name = oauthUser.getAttribute("name");
      if (emailHolder[0] == null) {
        Object emailsObj = oauthUser.getAttribute("emails");
        if (emailsObj instanceof List<?> emailsList && !emailsList.isEmpty()) {
          Object firstEmailObj = emailsList.get(0);
          if (firstEmailObj instanceof String) {
            emailHolder[0] = (String) firstEmailObj;
          } else if (firstEmailObj instanceof Map<?, ?> emailMap) {
            Object emailValue = emailMap.get("email");
            if (emailValue instanceof String) {
              emailHolder[0] = (String) emailValue;
            }
          }
        }
      }
      if (emailHolder[0] == null && oauthToken.getAuthorizedClientRegistrationId().equals("github")) {
        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
            oauthToken.getAuthorizedClientRegistrationId(),
            oauthToken.getName());
        if (client != null) {
          String accessToken = client.getAccessToken().getTokenValue();
          RestTemplate restTemplate = new RestTemplate();
          HttpHeaders headers = new HttpHeaders();
          headers.setBearerAuth(accessToken);
          headers.setAccept(List.of(MediaType.APPLICATION_JSON));
          HttpEntity<String> entity = new HttpEntity<>(headers);
          try {
            ResponseEntity<String> emailResponse = restTemplate.exchange(
                "https://api.github.com/user/emails",
                HttpMethod.GET,
                entity,
                String.class);
            if (emailResponse.getStatusCode().is2xxSuccessful()) {
              ObjectMapper mapper = new ObjectMapper();
              JsonNode root = mapper.readTree(emailResponse.getBody());
              for (JsonNode node : root) {
                if (node.has("email") && node.has("primary") && node.get("primary").asBoolean()) {
                  emailHolder[0] = node.get("email").asText();
                  break;
                }
              }
              if (emailHolder[0] == null && root.isArray() && root.size() > 0 && root.get(0).has("email")) {
                emailHolder[0] = root.get(0).get("email").asText();
              }
            } else {
              response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
              response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
              response.setContentType("application/json");
              response.getWriter()
                  .write(String.format("{\"error\":\"GitHub API error: %s\"}", emailResponse.getStatusCode()));
              return;
            }
          } catch (Exception ex) {
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            response.setContentType("application/json");
            response.getWriter()
                .write(String.format("{\"error\":\"Exception lors de l'appel à l'API GitHub: %s\"}", ex.getMessage()));
            return;
          }
        }
      }
      if ((emailHolder[0] == null || emailHolder[0].isEmpty())
          && oauthToken.getAuthorizedClientRegistrationId().equals("github")) {
        String login = oauthUser.getAttribute("login");
        if (login != null && !login.isEmpty()) {
          emailHolder[0] = login + "@github.local";
        }
      }
      if (emailHolder[0] == null || emailHolder[0].isEmpty()) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write("{\"error\":\"Email not provided by OAuth2 provider (GitHub ou autre)\"}");
        return;
      }
      Role userRole = Role.CANDIDATE; // Valeur par défaut
      HttpSession session = request.getSession(false);
      if (session != null) {
        Object roleObj = session.getAttribute("OAUTH2_ROLE");
        if (roleObj instanceof Role sessionRole) {
          if (sessionRole != Role.ADMIN) {
            userRole = sessionRole;
          }
        }
        session.removeAttribute("OAUTH2_ROLE");
      }
      final Role finalUserRole = userRole;
      User user = userRepository.findByEmail(emailHolder[0]).orElseGet(() -> {
        String[] names = name != null ? name.split(" ", 2) : new String[] { "OAuth2", "User" };
        String fakePassword = passwordEncoder.encode(UUID.randomUUID().toString());
        return userRepository.save(User.builder()
            .email(emailHolder[0])
            .username(emailHolder[0])
            .firstName(names[0])
            .lastName(names.length > 1 ? names[1] : "OAuth2")
            .role(finalUserRole)
            .password(fakePassword)
            .build());
      });
      String jwtToken = jwtService.generateToken(user);
      String json = String.format(
          "{\"token\":\"%s\",\"user\":{\"id\":%d,\"username\":\"%s\",\"email\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"%s\",\"role\":\"%s\"}}",
          jwtToken,
          user.getId(),
          user.getUsername(),
          user.getEmail(),
          user.getFirstName(),
          user.getLastName(),
          user.getRole().name());
      String html = "<!DOCTYPE html><html><body><script>"
          + "window.opener && window.opener.postMessage(" + json + ", '*');"
          + "window.parent && window.parent !== window && window.parent.postMessage(" + json + ", '*');"
          + "window.close();"
          + "</script></body></html>";
      response.setContentType("text/html");
      response.setCharacterEncoding("UTF-8");
      response.getWriter().write(html);
    };
  }
}