package com.restaurant.config;

import com.restaurant.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.http.HttpMethod;

import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/users/login").permitAll()
                // Manager has full control over all admin resources
                .requestMatchers("/api/users/**").hasRole("MANAGER")
                .requestMatchers("/api/customers/**").hasRole("MANAGER")
                .requestMatchers("/api/menu-items/**").hasRole("MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/menu-items/**").hasAnyRole("MANAGER", "WAITER", "CASHIER")
                .requestMatchers("/api/locations/**").hasRole("MANAGER")
                .requestMatchers("/api/dashboard/**").hasRole("MANAGER")
                .requestMatchers("/api/employees/**").hasRole("MANAGER")
                // Operational endpoints accessible to relevant staff and manager
                .requestMatchers("/api/orders/**").hasAnyRole("MANAGER", "WAITER", "CASHIER")
                .requestMatchers("/api/receipts/**").hasAnyRole("MANAGER", "CASHIER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(List.of(authProvider));
    }
}
