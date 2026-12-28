package com.civilprep.civilprep.config;

import com.civilprep.civilprep.security.StudentAuthenticationProvider;
import com.civilprep.civilprep.security.AdminAuthenticationProvider;
import com.civilprep.civilprep.security.PlatformAccountAuthenticationProvider;
import com.civilprep.civilprep.security.PlatformAccountSessionFilter;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import com.civilprep.civilprep.service.PlatformAccountService;
import com.civilprep.civilprep.service.StudentService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.context.annotation.Primary;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource,
            CsrfTokenRepository csrfTokenRepository,
            SecurityContextRepository securityContextRepository,
            @Qualifier("studentAuthenticationProvider") AuthenticationProvider studentAuthenticationProvider,
            @Qualifier("adminAuthenticationProvider") AuthenticationProvider adminAuthenticationProvider,
            PlatformAccountSessionFilter platformAccountSessionFilter
    ) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                )
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository)
                        .requireExplicitSave(true)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                .authenticationProvider(studentAuthenticationProvider)
                .authenticationProvider(adminAuthenticationProvider)
                .addFilterBefore(platformAccountSessionFilter, AuthorizationFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/password-reset-requests", "/api/auth/password-resets").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/platform-login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/library-owners/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/students/register", "/api/students/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/libraries/pending").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/libraries/*/seats/availability").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/libraries").hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/libraries/*/approval").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/libraries", "/api/libraries/search", "/api/libraries/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/bookings").permitAll()
                        .requestMatchers("/api/students/**").hasRole("STUDENT")
                        .requestMatchers("/api/admin/accounts/**").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/admin/libraries").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/admin/libraries/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/owner/**").hasRole("OWNER")
                        .requestMatchers("/api/staff/**").hasRole("STAFF")
                        .requestMatchers("/api/bookings/**").hasRole("STUDENT")
                        .requestMatchers("/api/study-tasks/**").hasRole("STUDENT")
                        .requestMatchers("/api/mock-tests/**").hasRole("STUDENT")
                        .requestMatchers("/api/mock-test-attempts/**").hasRole("STUDENT")
                        .requestMatchers("/api/study-materials/**").hasRole("STUDENT")
                        .requestMatchers("/api/libraries/**").hasRole("SUPER_ADMIN")
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().denyAll()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                )
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value())
                        )
                )
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy() {
        return new ChangeSessionIdAuthenticationStrategy();
    }

    @Bean
    public AuthenticationProvider studentAuthenticationProvider(StudentService studentService) {
        return new StudentAuthenticationProvider(studentService);
    }

    @Bean
    @Primary
    public AuthenticationManager studentAuthenticationManager(
            @Qualifier("studentAuthenticationProvider") AuthenticationProvider studentAuthenticationProvider
    ) {
        return new ProviderManager(List.of(studentAuthenticationProvider));
    }

    @Bean
    public AuthenticationManager adminAuthenticationManager(
            @Qualifier("adminAuthenticationProvider") AuthenticationProvider adminAuthenticationProvider
    ) {
        return new ProviderManager(List.of(adminAuthenticationProvider));
    }

    @Bean
    public AuthenticationProvider adminAuthenticationProvider(
            @Value("${civilprep.admin.email:}") String adminEmail,
            @Value("${civilprep.admin.password-hash:}") String adminPasswordHash,
            PasswordEncoder passwordEncoder
    ) {
        return new AdminAuthenticationProvider(
                adminEmail,
                adminPasswordHash,
                passwordEncoder
        );
    }

    @Bean
    public AuthenticationProvider platformAccountAuthenticationProvider(
            PlatformAccountService platformAccountService
    ) {
        return new PlatformAccountAuthenticationProvider(platformAccountService);
    }

    @Bean
    public AuthenticationManager platformAccountAuthenticationManager(
            @Qualifier("platformAccountAuthenticationProvider")
            AuthenticationProvider platformAccountAuthenticationProvider
    ) {
        return new ProviderManager(List.of(platformAccountAuthenticationProvider));
    }

    @Bean
    public PlatformAccountSessionFilter platformAccountSessionFilter(
            PlatformAccountRepository platformAccountRepository
    ) {
        return new PlatformAccountSessionFilter(platformAccountRepository);
    }

    @Bean
    public FilterRegistrationBean<PlatformAccountSessionFilter> platformAccountSessionFilterRegistration(
            PlatformAccountSessionFilter filter
    ) {
        FilterRegistrationBean<PlatformAccountSessionFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:5501",
                "http://127.0.0.1:5501"
        ));
        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of("Content-Type", "Accept", "X-XSRF-TOKEN"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
