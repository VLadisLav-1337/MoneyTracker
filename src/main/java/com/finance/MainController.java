package com.finance;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MainController {

    @FXML private TableView<Transaction> transactionTable;
    @FXML private TableColumn<Transaction, LocalDate> dateColumn;
    @FXML private TableColumn<Transaction, Double> amountColumn;
    @FXML private TableColumn<Transaction, String> categoryColumn;
    @FXML private TableColumn<Transaction, String> commentColumn;
    @FXML private Label balanceLabel;
    @FXML private Button loginButton;

    // Аналітика
    @FXML private PieChart categoryChart;
    @FXML private Label incomeLabel;
    @FXML private Label expenseLabel;
    @FXML private Label chartHintLabel;

    private final ObservableList<Transaction> transactions = FXCollections.observableArrayList();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final UserDAO userDAO = new UserDAO();

    @FXML
    private void initialize() {
        DatabaseManager.setupDatabase();
        if (transactionTable != null) {
            setupTable();
            transactionTable.setItems(transactions);
            loadData();

            transactionTable.setRowFactory(tv -> {
                TableRow<Transaction> row = new TableRow<>();
                row.setOnMouseClicked(e -> {
                    if (e.getClickCount() == 2 && !row.isEmpty())
                        showEditDialog(row.getItem());
                });
                return row;
            });
        }
        updateLoginButton();
    }

    private void setupTable() {
        dateColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDate()));
        amountColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAmount()));
        categoryColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCategory()));
        commentColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getComment()));
    }

    private void loadData() {
        transactions.clear();
        List<Transaction> data = transactionDAO.findAll();
        transactions.setAll(data);
        updateBalance();
        updateChart();
    }

    private void updateBalance() {
        if (balanceLabel == null) return;
        double total = transactions.stream().mapToDouble(Transaction::getAmount).sum();
        balanceLabel.setText(String.format("Баланс: %.2f грн", total));
        balanceLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " +
                (total >= 0 ? "#27ae60" : "#c0392b"));
    }

    private void updateChart() {
        if (categoryChart == null) return;

        double totalIncome = transactions.stream()
                .filter(t -> t.getAmount() > 0)
                .mapToDouble(Transaction::getAmount).sum();

        double totalExpense = transactions.stream()
                .filter(t -> t.getAmount() < 0)
                .mapToDouble(t -> Math.abs(t.getAmount())).sum();

        if (incomeLabel != null)
            incomeLabel.setText(String.format("%.2f грн", totalIncome));
        if (expenseLabel != null)
            expenseLabel.setText(String.format("%.2f грн", totalExpense));

        // Рахуємо витрати по категоріях
        Map<String, Double> categoryTotals = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            if (t.getAmount() < 0) {
                categoryTotals.merge(t.getCategory(), Math.abs(t.getAmount()), Double::sum);
            }
        }

        categoryChart.getData().clear();

        if (categoryTotals.isEmpty()) {
            categoryChart.setVisible(false);
            if (chartHintLabel != null) chartHintLabel.setVisible(true);
        } else {
            categoryChart.setVisible(true);
            if (chartHintLabel != null) chartHintLabel.setVisible(false);
            for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
                PieChart.Data slice = new PieChart.Data(
                        entry.getKey() + String.format(" (%.0f грн)", entry.getValue()),
                        entry.getValue()
                );
                categoryChart.getData().add(slice);
            }
        }
    }

    private void updateLoginButton() {
        if (loginButton == null) return;
        if (SessionManager.isGuest()) {
            loginButton.setText("🔑 Увійти");
            loginButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;" +
                    "-fx-font-size: 12px; -fx-background-radius: 5; -fx-padding: 5 12 5 12;");
        } else {
            loginButton.setText("👤 " + SessionManager.getCurrentUser().getUsername() + "  (вийти)");
            loginButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white;" +
                    "-fx-font-size: 12px; -fx-background-radius: 5; -fx-padding: 5 12 5 12;");
        }
    }

    // ===== ВХІД / ВИХІД =====
    @FXML
    private void handleShowLoginDialog() {
        if (!SessionManager.isGuest()) {
            SessionManager.logout();
            transactions.clear();
            updateBalance();
            updateChart();
            updateLoginButton();
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Авторизація");
        dialog.setHeaderText(null);

        ButtonType loginBtn = new ButtonType("Увійти / Зареєструватись", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(loginBtn, ButtonType.CANCEL);

        TextField userField = new TextField();
        userField.setPromptText("Логін");
        PasswordField passField = new PasswordField();
        passField.setPromptText("Пароль");

        Label statusLabel = new Label("Немає акаунту? Введіть логін і пароль — зареєструємо автоматично.");
        statusLabel.setStyle("-fx-text-fill: #555; -fx-font-size: 11px;");
        statusLabel.setWrapText(true);

        VBox content = new VBox(10, new Label("Логін:"), userField, new Label("Пароль:"), passField, statusLabel);
        content.setPrefWidth(280);
        dialog.getDialogPane().setContent(content);

        Node okButton = dialog.getDialogPane().lookupButton(loginBtn);
        okButton.setDisable(true);
        userField.textProperty().addListener((o, old, n) ->
                okButton.setDisable(n.trim().isEmpty() || passField.getText().trim().isEmpty()));
        passField.textProperty().addListener((o, old, n) ->
                okButton.setDisable(n.trim().isEmpty() || userField.getText().trim().isEmpty()));

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == loginBtn) {
            String username = userField.getText().trim();
            String password = passField.getText().trim();

            User user = userDAO.login(username, password);
            if (user == null) {
                User existing = userDAO.findByUsername(username);
                if (existing != null) {
                    showError("Неправильний пароль", "Акаунт '" + username + "' існує, але пароль неправильний.");
                    return;
                }
                user = userDAO.register(username, password);
                if (user != null) showInfo("Акаунт створено!", "Ласкаво просимо, " + username + "!");
            }

            if (user != null) {
                SessionManager.loginAs(user);
                loadData();
                updateLoginButton();
            }
        }
    }

    // ===== ДОДАВАННЯ =====
    @FXML private void handleAddIncome() { showTransactionDialog("Додати прибуток", 1.0); }
    @FXML private void handleAddExpense() { showTransactionDialog("Додати розхід", -1.0); }

    private void showTransactionDialog(String title, double multiplier) {
        Dialog<Transaction> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);

        ButtonType saveButtonType = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        TextField amountField = new TextField();
        amountField.setPromptText("Сума: 100.00");
        amountField.textProperty().addListener((o, old, n) -> {
            if (!n.matches("\\d*\\.?\\d*")) amountField.setText(old);
        });

        ComboBox<String> categoryBox = new ComboBox<>(FXCollections.observableArrayList(
                "Їжа", "Транспорт", "Зарплата", "Розваги", "Ліки", "Інше"));
        categoryBox.setPromptText("Оберіть категорію");

        TextField commentField = new TextField();
        commentField.setPromptText("Коментар");

        Label guestNote = new Label();
        if (SessionManager.isGuest()) {
            guestNote.setText("⚠️ Режим гостя — дані не збережуться після закриття.");
            guestNote.setStyle("-fx-text-fill: #e67e22; -fx-font-size: 11px;");
        }

        VBox content = new VBox(10,
                new Label("Сума:"), amountField,
                new Label("Категорія:"), categoryBox,
                new Label("Коментар:"), commentField, guestNote);
        dialog.getDialogPane().setContent(content);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.setDisable(true);
        amountField.textProperty().addListener((o, old, n) ->
                saveButton.setDisable(n.isEmpty() || categoryBox.getValue() == null));
        categoryBox.valueProperty().addListener((o, old, n) ->
                saveButton.setDisable(n == null || amountField.getText().isEmpty()));

        dialog.setResultConverter(btn -> {
            if (btn == saveButtonType)
                return new Transaction(0,
                        Double.parseDouble(amountField.getText()) * multiplier,
                        LocalDate.now(), categoryBox.getValue(), commentField.getText());
            return null;
        });

        dialog.showAndWait().ifPresent(t -> {
            if (!SessionManager.isGuest()) transactionDAO.save(t);
            transactions.add(t);
            updateBalance();
            updateChart();
        });
    }

    // ===== РЕДАГУВАННЯ =====
    private void showEditDialog(Transaction t) {
        Dialog<Transaction> dialog = new Dialog<>();
        dialog.setTitle("✏️ Редагувати транзакцію");
        dialog.setHeaderText(null);

        ButtonType saveButtonType = new ButtonType("Зберегти", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        double absAmount = Math.abs(t.getAmount());
        boolean isExpense = t.getAmount() < 0;

        TextField amountField = new TextField(Double.toString(absAmount));
        amountField.textProperty().addListener((o, old, n) -> {
            if (!n.matches("\\d*\\.?\\d*")) amountField.setText(old);
        });

        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("Дохід", "Витрата"));
        typeBox.setValue(isExpense ? "Витрата" : "Дохід");

        ComboBox<String> categoryBox = new ComboBox<>(FXCollections.observableArrayList(
                "Їжа", "Транспорт", "Зарплата", "Розваги", "Інше"));
        categoryBox.setValue(t.getCategory());

        TextField commentField = new TextField(t.getComment() != null ? t.getComment() : "");

        VBox content = new VBox(10,
                new Label("Тип:"), typeBox,
                new Label("Сума:"), amountField,
                new Label("Категорія:"), categoryBox,
                new Label("Коментар:"), commentField);
        dialog.getDialogPane().setContent(content);

        Node saveButton = dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.setDisable(false);
        amountField.textProperty().addListener((o, old, n) ->
                saveButton.setDisable(n.trim().isEmpty()));

        dialog.setResultConverter(btn -> {
            if (btn == saveButtonType && !amountField.getText().isEmpty()) {
                try {
                    double multiplier = "Витрата".equals(typeBox.getValue()) ? -1.0 : 1.0;
                    return new Transaction(t.getId(),
                            Double.parseDouble(amountField.getText()) * multiplier,
                            t.getDate(), categoryBox.getValue(), commentField.getText());
                } catch (NumberFormatException e) { return null; }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updated -> {
            if (!SessionManager.isGuest()) {
                transactionDAO.update(updated);
                loadData();
            } else {
                int idx = transactions.indexOf(t);
                if (idx >= 0) transactions.set(idx, updated);
                updateBalance();
                updateChart();
            }
        });
    }

    // ===== ВИДАЛЕННЯ =====
    @FXML
    private void handleDelete() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        if (!SessionManager.isGuest()) {
            transactionDAO.delete(selected.getId());
            loadData();
        } else {
            transactions.remove(selected);
            updateBalance();
            updateChart();
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}