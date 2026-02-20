package com.finance;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    // Зберігає БД в home папці користувача працює і з IntelliJ і з .app хз як
    private static final String DB_PATH = System.getProperty("user.home") + File.separator + "moneytrack.db";
    private static final String URL = "jdbc:sqlite:" + DB_PATH;

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void setupDatabase() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "username TEXT UNIQUE NOT NULL," +
                    "password TEXT NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS transactions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "user_id INTEGER," +
                    "amount REAL NOT NULL," +
                    "date TEXT NOT NULL," +
                    "category TEXT NOT NULL," +
                    "comment TEXT," +
                    "FOREIGN KEY(user_id) REFERENCES users(id))");

            System.out.println("БД готова: " + DB_PATH);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void createTableIfNotExists() {
        setupDatabase();
    }
}


















