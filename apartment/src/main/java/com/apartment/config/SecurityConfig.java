package com.apartment.config;

import com.apartment.model.Owner;
import com.apartment.model.Tenant;
import com.apartment.repository.OwnerRepository;
import com.apartment.repository.TenantRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.Optional;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Owners (created on the sign-up page) and tenants (created by their owner) both
    // live in the database. Usernames are unique across both, so lookup order is safe.
    @Bean
    UserDetailsService userDetailsService(OwnerRepository ownerRepository, TenantRepository tenantRepository) {
        return username -> {
            Optional<Owner> owner = ownerRepository.findByUsernameIgnoreCase(username);
            if (owner.isPresent()) {
                return User.withUsername(owner.get().getUsername())
                        .password(owner.get().getPassword())
                        .roles("ADMIN")
                        .build();
            }

            Tenant tenant = tenantRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Invalid username: " + username));

            return User.withUsername(tenant.getUsername())
                    .password(tenant.getPassword())
                    .roles(tenant.getRole())
                    .build();
        };
    }

    @Bean
    AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            // Owners go to "/", which sends them to /setup if they have no apartment yet.
            response.sendRedirect(isAdmin ? "/" : "/tenant/status");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationSuccessHandler successHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/signup", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/tenant/status").hasRole("TENANT")
                        .requestMatchers("/", "/setup", "/admin/**", "/bills/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}
