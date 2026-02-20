package com.finance;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class TransactionDAO {

    public void save(Transaction t) {
        String sql = "INSERT INTO transactions(user_id, amount, date, category, comment) VALUES(?,?,?,?,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            Integer userId = SessionManager.getCurrentUserId();
            if (userId != null) pstmt.setInt(1, userId);
            else pstmt.setNull(1, Types.INTEGER);
            pstmt.setDouble(2, t.getAmount());
            pstmt.setString(3, t.getDate().toString());
            pstmt.setString(4, t.getCategory());
            pstmt.setString(5, t.getComment());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void update(Transaction t) {
        String sql = "UPDATE transactions SET amount=?, date=?, category=?, comment=? WHERE id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, t.getAmount());
            pstmt.setString(2, t.getDate().toString());
            pstmt.setString(3, t.getCategory());
            pstmt.setString(4, t.getComment());
            pstmt.setInt(5, t.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Transaction> findAll() {
        List<Transaction> list = new ArrayList<>();
        Integer userId = SessionManager.getCurrentUserId();

        // Гість — нічого не завантажуємо з БД
        if (userId == null) return list;

        String sql = "SELECT * FROM transactions WHERE user_id = ? ORDER BY date DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(new Transaction(
                        rs.getInt("id"),
                        rs.getDouble("amount"),
                        LocalDate.parse(rs.getString("date")),
                        rs.getString("category"),
                        rs.getString("comment")
                ));
            }
        } catch (Exception e) {
            System.out.println("Помилка БД у findAll: " + e.getMessage());
        }
        return list;
    }

    public void delete(int id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}