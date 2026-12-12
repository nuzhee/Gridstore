package com.gridstore.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private Database() {
    }

    public static void initialize(Connection connection) throws IOException, SQLException {
        String sql;
        try (InputStream resource = Database.class.getResourceAsStream("/schema.sql")) {
            if (resource == null) {
                throw new IOException("schema.sql is missing from the application resources.");
            }
            sql = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
        }

        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
            connection.commit();
        } catch (SQLException error) {
            connection.rollback();
            throw error;
        } finally {
            connection.setAutoCommit(true);
        }
    }
}
