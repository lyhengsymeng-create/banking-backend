package com.banking_backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableWebSecurity
@EnableMethodSecurity // អនុញ្ញាតឲ្យប្រើ @PreAuthorize នៅកម្រិត method ក្នុង Controller/Service
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // REST API ជា stateless ដូច្នេះមិនចាំបាច់ការពារ CSRF (CSRF ការពារពី Browser session)
                .csrf(AbstractHttpConfigurer::disable)

                .authorizeHttpRequests(auth -> auth
                        // ចូលប្រើដោយសេរី — មិនត្រូវការ Token
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/swagger-ui.html"
                        ).permitAll()

                        // តែ ADMIN ប៉ុណ្ណោះអាចលុប Customer
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/customers/**").hasRole("ADMIN")

                        // Endpoint ដែលនៅសល់ទាំងអស់ ត្រូវការ Login (Token valid)
                        .anyRequest().authenticated()
                )

                // Stateless — មិនប្រើ HttpSession ទាល់តែសោះ, Token ខ្លួនឯងផ្ទុកព័ត៌មានគ្រប់គ្រាន់
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authenticationProvider(authenticationProvider())

                // ដាក់ JwtAuthenticationFilter ឲ្យដំណើរការ "មុន" Filter ស្តង់ដាររបស់ Spring Security
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        // ត្រូវការសម្រាប់ AuthService (STEP 8) ហៅ authenticationManager.authenticate(...)
        // ពេល Login — Spring Security ខ្លួនឯងគ្រប់គ្រងការប្រៀបធៀប password ជាមួយ BCrypt
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt hash password ម្តងមួយផ្លូវ (one-way) — មិនអាច decrypt ត្រឡប់វិញបានទេ
        // សុវត្ថិភាពខ្ពស់ជាង MD5/SHA ធម្មតា ព្រោះមាន built-in salt ស្វ័យប្រវត្តិ
        return new BCryptPasswordEncoder();
    }
}