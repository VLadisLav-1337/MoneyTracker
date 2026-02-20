package com.finance;

import java.time.LocalDate;

public class Transaction {
    private int id;
    private double amount;
    private LocalDate date;
    private String category;
    private String comment;

    // Конструктор тепер має 5 параметрів, як і запит у БД
    public Transaction(int id, double amount, LocalDate date, String category, String comment) {
        this.id = id;
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.comment = comment;
    }

    // Геттери
    public int getId() { return id; }
    public double getAmount() { return amount; }
    public LocalDate getDate() { return date; }
    public String getCategory() { return category; }
    public String getComment() { return comment; }
}