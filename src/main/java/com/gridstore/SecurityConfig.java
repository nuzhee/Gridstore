package com.gridstore;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import javax.sql.DataSource;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(access -> access
                .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                .requestMatchers("/worker", "/worker/**").hasRole("WORKER")
                .requestMatchers("/client", "/client/**").hasRole("CLIENT")
                .requestMatchers(HttpMethod.GET, "/catalog", "/api/products", "/css/gridstore.css").permitAll()
                .requestMatchers(HttpMethod.GET, "/images/products/**").permitAll()
                .anyRequest().authenticated());
        http.formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/", true).permitAll());
        http.logout(logout -> logout.logoutSuccessUrl("/login?logout"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JdbcUserDetailsManager users(DataSource dataSource) {
        JdbcUserDetailsManager users = new JdbcUserDetailsManager(dataSource);
        users.setUsersByUsernameQuery("SELECT username, password_hash, TRUE FROM public.store_users WHERE username = ?");
        users.setAuthoritiesByUsernameQuery("SELECT username, role FROM public.store_users WHERE username = ?");
        return users;
    }
}
