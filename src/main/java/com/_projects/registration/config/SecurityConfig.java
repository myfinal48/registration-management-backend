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
import org.springframework.http.HttpMethod; // Import HttpMethod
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
import java.io.IOException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Map;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS; // For JWT

import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Enable method-level security (for @PreAuthorize)
@RequiredArgsConstructor
public class SecurityConfig {

  private final UserDetailsServiceImpl userDetailsService;
  private final JwtAuthenticationFilter jwtAuthFilter; // Inject the JWT filter

  @Autowired
  private Environment env;

  @Autowired
  private UserRepository userRepository;
  @Autowired
  private JwtService jwtService;

  @Autowired
  private OAuth2AuthorizedClientService authorizedClientService;

  // Define constants for Swagger paths
  private static final String[] SWAGGER_WHITELIST = {
      "/v3/api-docs/**",
      "/swagger-ui/**",
      "/swagger-ui.html"
  };

  @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // Enable and configure CORS
                .csrf(AbstractHttpConfigurer::disable) // Disable CSRF (common for stateless APIs)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/staff/candidate").permitAll()
                        .requestMatchers(SWAGGER_WHITELIST).permitAll()
                        .requestMatchers("/ws/**").permitAll() // Allow WebSocket handshake/SockJS endpoint
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Explicitly allow ADMIN access to user endpoints here for diagnostics (Can be removed if @PreAuthorize works)
                        .anyRequest().authenticated() // Require authentication for all other requests
                )
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS)) // Use stateless sessions for JWT
                .authenticationProvider(authenticationProvider()) // Set the custom authentication provider
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oAuth2AuthenticationSuccessHandler(passwordEncoder()))
                );

        return http.build();
    }

  @Bean
  public AuthenticationProvider authenticationProvider() {
    DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
    authProvider.setUserDetailsService(userDetailsService); // Set the custom user details service
    authProvider.setPasswordEncoder(passwordEncoder()); // Set the password encoder
    return authProvider;
  }

  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager(); // Standard way to get the AuthenticationManager
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(); // Use BCrypt for password hashing
  }

  // --- CORS Configuration Bean ---
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    // Allow requests from the Angular frontend origin
    // Read allowed origins from environment variable
    String corsAllowedOrigins = env.getProperty("CORS_ALLOWED_ORIGINS", ",");
    List<String> allowedOrigins = Arrays.stream(corsAllowedOrigins.split(",")).map(String::trim).toList();
    configuration.setAllowedOrigins(allowedOrigins);
    // Allow common HTTP methods
    configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
    // Allow common headers
    configuration.setAllowedHeaders(Arrays.asList("Authorization", "Cache-Control", "Content-Type"));
    // Allow credentials (like cookies or auth tokens)
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    // Apply this configuration to all paths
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
      // Gestion spéciale GitHub : si email est null, tente de le récupérer dans la
      // liste des emails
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
      // Récupération avancée via l'API GitHub si email toujours nullExpand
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
              // Si pas de primary, prend le premier
              if (emailHolder[0] == null && root.isArray() && root.size() > 0 && root.get(0).has("email")) {
                emailHolder[0] = root.get(0).get("email").asText();
              }
            } else {
              // Gestion explicite des erreurs non-2xx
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
      // Si toujours pas d'email, construit un faux email à partir du login GitHub
      if ((emailHolder[0] == null || emailHolder[0].isEmpty())
          && oauthToken.getAuthorizedClientRegistrationId().equals("github")) {
        String login = oauthUser.getAttribute("login");
        if (login != null && !login.isEmpty()) {
          emailHolder[0] = login + "@github.local";
        }
      }
      // Gestion d'erreur déplacée ici : on bloque seulement si aucun email (même
      // factice) n'a pu être déterminé
      if (emailHolder[0] == null || emailHolder[0].isEmpty()) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write("{\"error\":\"Email not provided by OAuth2 provider (GitHub ou autre)\"}");
        return;
      }
      // Gestion sécurisée du rôle transmis via la session (par le controller)
      Role userRole = Role.CANDIDATE; // Valeur par défaut
      HttpSession session = request.getSession(false);
      if (session != null) {
        Object roleObj = session.getAttribute("OAUTH2_ROLE");
        if (roleObj instanceof Role sessionRole) {
          if (sessionRole != Role.ADMIN) {
            userRole = sessionRole;
          }
        }
        // Supprime le rôle de la session après usage pour éviter réutilisation
        // accidentelle
        session.removeAttribute("OAUTH2_ROLE");
      }
      final Role finalUserRole = userRole;
      // Recherche ou création de l'utilisateur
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
      // Génération du JWT
      String jwtToken = jwtService.generateToken(user);
      // Réponse postMessage pour SPA (Angular)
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

// --- Bean to remove the default ROLE_ prefix for hasRole checks (optional, for
// troubleshooting) ---
// Re-commented as User model provides ROLE_ prefix correctly.
/*
 * @Bean
 * public GrantedAuthorityDefaults grantedAuthorityDefaults() {
 * return new GrantedAuthorityDefaults(""); // Remove the ROLE_ prefix
 * }
 */