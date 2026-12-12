package com.gridstore.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component
public class StoreStartup implements CommandLineRunner {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public StoreStartup(DataSource dataSource, JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder,
                        Environment environment) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(String... args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            Database.initialize(connection);
        }
        createUser("client", "ROLE_CLIENT", "GRIDSTORE_CLIENT_PASSWORD");
        createUser("worker", "ROLE_WORKER", "GRIDSTORE_WORKER_PASSWORD");
        createUser("admin", "ROLE_ADMIN", "GRIDSTORE_ADMIN_PASSWORD");
    }

    private void createUser(String username, String role, String passwordVariable) {
        String password = environment.getProperty(passwordVariable);
        if (password == null || password.isBlank()) {
            return;
        }
        String lookup = "SELECT COUNT(*) FROM public.store_users WHERE username = ?";
        Integer count = jdbcTemplate.queryForObject(lookup, Integer.class, username);
        if (count != null && count > 0) {
            return;
        }
        String sql = "INSERT INTO public.store_users (username, password_hash, role) VALUES (?, ?, ?) ON CONFLICT (username) DO NOTHING";
        jdbcTemplate.update(sql, username, passwordEncoder.encode(password), role);
    }
}
