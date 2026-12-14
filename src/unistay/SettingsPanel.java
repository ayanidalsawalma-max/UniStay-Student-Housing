package unistay;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class SettingsPanel extends VBox {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";

    private String loggedInUsername;

    private TableView<StaffRecord> table;
    private ObservableList<StaffRecord> masterData = FXCollections.observableArrayList();
    private FilteredList<StaffRecord> filteredData;

    private ComboBox<String> searchByCombo;
    private TextField searchField;
    private ComboBox<String> positionFilter;
    private ComboBox<String> statusFilter;
    private Label countLabel;

    public SettingsPanel() {
        this("");
    }

    public SettingsPanel(String loggedInUsername) {
        this.loggedInUsername = loggedInUsername == null ? "" : loggedInUsername;

        setSpacing(16);
        setPadding(new Insets(25));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        // =====================================================
        // 1. شريط البحث والفلاتر
        // =====================================================
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        searchByCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Full Name", "Username", "Staff ID", "Phone", "City"
        ));
        searchByCombo.setValue("Full Name");
        styleCombo(searchByCombo, true);

        searchField = new TextField();
        searchField.setPromptText("Search staff members...");
        searchField.setPrefWidth(215);
        styleTextField(searchField);

        positionFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All Positions", "Manager", "Admin", "Inspector", "Agent"
        ));
        positionFilter.setValue("All Positions");
        styleCombo(positionFilter, false);

        statusFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All Statuses", "ACTIVE", "ON_LEAVE", "INACTIVE"
        ));
        statusFilter.setValue("All Statuses");
        styleCombo(statusFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            searchByCombo.setValue("Full Name");
            searchField.clear();
            positionFilter.setValue("All Positions");
            statusFilter.setValue("All Statuses");
        });

        filterBar.getChildren().addAll(searchByCombo, searchField, positionFilter, statusFilter, btnReset);

        // =====================================================
        // 2. شريط العمليات (إضافة موظف + تعديل + تغيير كلمة المرور + حذف)
        // =====================================================
        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        countLabel = new Label("Showing 0 Staff Members");
        countLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Register New Staff", NAVY_BLUE, "white");
        Button btnEdit = createBtn("Edit Role & Info", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnPass = createBtn("Reset Password", "#2980B9", "white");
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openStaffDialog(null));
        btnEdit.setOnAction(e -> {
            StaffRecord sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a staff member to edit."); return; }
            openStaffDialog(sel);
        });
        btnPass.setOnAction(e -> handleResetPassword());
        btnDelete.setOnAction(e -> handleDeleteStaff());

        actionBar.getChildren().addAll(countLabel, spacer, btnAdd, btnEdit, btnPass, btnDelete);

        // =====================================================
        // 3. جدول الموظفين (TableView)
        // =====================================================
        table = new TableView<>();
        table.setPrefHeight(450);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<StaffRecord, String> cId = new TableColumn<>("Staff ID");
        cId.setCellValueFactory(c -> c.getValue().staffIdProperty());
        cId.setMaxWidth(95);

        TableColumn<StaffRecord, String> cUser = new TableColumn<>("Username");
        cUser.setCellValueFactory(c -> c.getValue().usernameProperty());
        cUser.setMinWidth(105);

        TableColumn<StaffRecord, String> cName = new TableColumn<>("Full Name");
        cName.setCellValueFactory(c -> c.getValue().fullNameProperty());
        cName.setMinWidth(155);

        TableColumn<StaffRecord, String> cPos = new TableColumn<>("Position / Role");
        cPos.setCellValueFactory(c -> c.getValue().positionProperty());
        cPos.setMinWidth(110);

        TableColumn<StaffRecord, String> cPhone = new TableColumn<>("Phone");
        cPhone.setCellValueFactory(c -> c.getValue().phoneProperty());
        cPhone.setMinWidth(110);

        TableColumn<StaffRecord, String> cCity = new TableColumn<>("City");
        cCity.setCellValueFactory(c -> c.getValue().cityProperty());
        cCity.setMaxWidth(95);

        TableColumn<StaffRecord, String> cHire = new TableColumn<>("Hire Date");
        cHire.setCellValueFactory(c -> c.getValue().hireDateProperty());
        cHire.setMaxWidth(100);

        TableColumn<StaffRecord, String> cLogin = new TableColumn<>("Last Login");
        cLogin.setCellValueFactory(c -> c.getValue().lastLoginProperty());
        cLogin.setMinWidth(130);

        TableColumn<StaffRecord, String> cStatus = new TableColumn<>("Status");
        cStatus.setCellValueFactory(c -> c.getValue().statusProperty());
        cStatus.setMaxWidth(100);
        cStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String st, boolean empty) {
                super.updateItem(st, empty);
                if (empty || st == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(st);
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    if (st.equalsIgnoreCase("ACTIVE")) {
                        badge.setStyle("-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else if (st.equalsIgnoreCase("ON_LEAVE")) {
                        badge.setStyle("-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else {
                        badge.setStyle("-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        table.getColumns().addAll(cId, cUser, cName, cPos, cPhone, cCity, cHire, cLogin, cStatus);

        filteredData = new FilteredList<>(masterData, p -> true);
        table.setItems(filteredData);

        searchByCombo.valueProperty().addListener((o, ov, nv) -> applyFilters());
        searchField.textProperty().addListener((o, ov, nv) -> applyFilters());
        positionFilter.valueProperty().addListener((o, ov, nv) -> applyFilters());
        statusFilter.valueProperty().addListener((o, ov, nv) -> applyFilters());

        getChildren().addAll(filterBar, actionBar, table);
        loadStaffFromDB();
    }

    // =====================================================
    // تحميل الموظفين من PostgreSQL
    // =====================================================
    private void loadStaffFromDB() {
        masterData.clear();
        String sql = "SELECT * FROM unistay.\"STAFF\" ORDER BY \"staffId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Timestamp loginTs = rs.getTimestamp("lastLoginDate");
                String lastLoginStr = loginTs != null
                        ? loginTs.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        : "Never";

                masterData.add(new StaffRecord(
                        rs.getString("staffId"),
                        rs.getString("username"),
                        rs.getString("firstName"),
                        rs.getString("midName"),
                        rs.getString("lastName"),
                        rs.getString("city"),
                        rs.getString("area"),
                        rs.getString("street"),
                        rs.getString("landmark"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("position"),
                        rs.getDate("hireDate").toLocalDate(),
                        lastLoginStr,
                        rs.getString("status")
                ));
            }
            applyFilters();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading staff accounts: " + e.getMessage());
        }
    }

    private void applyFilters() {
        String by = searchByCombo.getValue();
        String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String posF = positionFilter.getValue();
        String stF = statusFilter.getValue();

        filteredData.setPredicate(s -> {
            boolean mPos = posF == null || posF.equals("All Positions") || s.getPosition().equalsIgnoreCase(posF);
            boolean mSt = stF == null || stF.equals("All Statuses") || s.getStatus().equalsIgnoreCase(stF);
            boolean mKw = true;

            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Full Name" -> mKw = s.getFullName().toLowerCase().contains(kw);
                    case "Username" -> mKw = s.getUsername().toLowerCase().contains(kw);
                    case "Staff ID" -> mKw = s.getStaffId().toLowerCase().contains(kw);
                    case "Phone" -> mKw = safe(s.getPhone()).toLowerCase().contains(kw);
                    case "City" -> mKw = safe(s.getCity()).toLowerCase().contains(kw);
                }
            }
            return mPos && mSt && mKw;
        });

        countLabel.setText("Showing " + filteredData.size() + " of " + masterData.size() + " Staff Members");
    }

    // =====================================================
    // تسجيل موظف جديد أو تعديل بياناته وصلاحياته
    // =====================================================
    private void openStaffDialog(StaffRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Staff Member - " + existing.getStaffId() : "Register New Office Staff");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genId = isEdit ? existing.getStaffId() : generateNextStaffId();
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        TextField txtUser = new TextField(isEdit ? existing.getUsername() : "");
        txtUser.setPromptText("e.g., nidal_s");
        txtUser.setDisable(isEdit);

        PasswordField txtPass = new PasswordField();
        txtPass.setPromptText(isEdit ? "Use 'Reset Password' button" : "Initial password *");
        txtPass.setDisable(isEdit);

        TextField txtFirst = new TextField(isEdit ? existing.getFirstName() : "");
        TextField txtMid = new TextField(isEdit ? raw(existing.getMidName()) : "");
        TextField txtLast = new TextField(isEdit ? existing.getLastName() : "");

        ComboBox<String> cmbPosition = new ComboBox<>(FXCollections.observableArrayList(
                "Manager", "Admin", "Inspector", "Agent"
        ));
        cmbPosition.setValue(isEdit ? existing.getPosition() : "Agent");

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList(
                "ACTIVE", "ON_LEAVE", "INACTIVE"
        ));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "ACTIVE");

        DatePicker dpHire = new DatePicker(isEdit ? existing.getHireDate() : LocalDate.now());

        TextField txtPhone = new TextField(isEdit ? raw(existing.getPhone()) : "");
        TextField txtEmail = new TextField(isEdit ? raw(existing.getEmail()) : "");
        TextField txtCity = new TextField(isEdit && existing.getCity() != null ? existing.getCity() : "Nablus");
        TextField txtArea = new TextField(isEdit ? raw(existing.getArea()) : "");
        TextField txtStreet = new TextField(isEdit ? raw(existing.getStreet()) : "");
        TextField txtLandmark = new TextField(isEdit ? raw(existing.getLandmark()) : "");

        grid.addRow(0, new Label("Staff ID (Auto):"), txtId, new Label("Username *:"), txtUser);
        grid.addRow(1, new Label("Password *:"), txtPass, new Label("Position / Role *:"), cmbPosition);
        grid.addRow(2, new Label("First Name *:"), txtFirst, new Label("Middle Name:"), txtMid);
        grid.addRow(3, new Label("Last Name *:"), txtLast, new Label("Account Status *:"), cmbStatus);
        grid.addRow(4, new Label("Hire Date *:"), dpHire, new Label("Phone:"), txtPhone);
        grid.addRow(5, new Label("Email:"), txtEmail, new Label("City:"), txtCity);
        grid.addRow(6, new Label("Area:"), txtArea, new Label("Street:"), txtStreet);
        grid.addRow(7, new Label("Landmark:"), txtLandmark);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (txtUser.getText().trim().isEmpty() || txtFirst.getText().trim().isEmpty()
                    || txtLast.getText().trim().isEmpty() || dpHire.getValue() == null) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill Username, First Name, Last Name, and Hire Date.");
                return;
            }
            if (!isEdit && txtPass.getText().trim().length() < 4) {
                showAlert(Alert.AlertType.WARNING, "Weak Password", "Initial password must be at least 4 characters.");
                return;
            }
            if (!txtPhone.getText().trim().isEmpty() && !isValidPhoneNumber(txtPhone.getText().trim())) {
                showAlert(Alert.AlertType.WARNING, "Invalid Phone", "Please enter a valid phone number (7 to 15 digits).");
                return;
            }
            if (isEdit && existing.getUsername().equalsIgnoreCase(loggedInUsername)
                    && (!"ACTIVE".equalsIgnoreCase(cmbStatus.getValue()) || !"Manager".equalsIgnoreCase(cmbPosition.getValue()))) {
                showAlert(Alert.AlertType.WARNING, "Action Blocked",
                        "You cannot downgrade your own Manager role or deactivate your currently logged-in account.");
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    // التأكد من عدم تكرار اسم المستخدم
                    try (PreparedStatement chk = conn.prepareStatement("SELECT 1 FROM unistay.\"STAFF\" WHERE LOWER(\"username\") = LOWER(?)")) {
                        chk.setString(1, txtUser.getText().trim());
                        if (chk.executeQuery().next()) {
                            showAlert(Alert.AlertType.WARNING, "Duplicate Username", "Username '" + txtUser.getText().trim() + "' is already taken.");
                            return;
                        }
                    }

                    String sql = "INSERT INTO unistay.\"STAFF\" " +
                            "(\"staffId\", \"username\", \"passwordHash\", \"firstName\", \"midName\", \"lastName\", " +
                            "\"city\", \"area\", \"street\", \"landmark\", \"phone\", \"email\", \"position\", \"hireDate\", \"status\") " +
                            "VALUES (?, ?, md5(?), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, txtUser.getText().trim());
                        pst.setString(3, txtPass.getText().trim());
                        pst.setString(4, txtFirst.getText().trim());
                        pst.setString(5, emptyToNull(txtMid.getText()));
                        pst.setString(6, txtLast.getText().trim());
                        pst.setString(7, emptyToNull(txtCity.getText()));
                        pst.setString(8, emptyToNull(txtArea.getText()));
                        pst.setString(9, emptyToNull(txtStreet.getText()));
                        pst.setString(10, emptyToNull(txtLandmark.getText()));
                        pst.setString(11, emptyToNull(txtPhone.getText()));
                        pst.setString(12, emptyToNull(txtEmail.getText()));
                        pst.setString(13, cmbPosition.getValue());
                        pst.setDate(14, Date.valueOf(dpHire.getValue()));
                        pst.setString(15, cmbStatus.getValue());
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"STAFF\" SET " +
                            "\"firstName\"=?, \"midName\"=?, \"lastName\"=?, \"city\"=?, \"area\"=?, \"street\"=?, \"landmark\"=?, " +
                            "\"phone\"=?, \"email\"=?, \"position\"=?, \"hireDate\"=?, \"status\"=? WHERE \"staffId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtFirst.getText().trim());
                        pst.setString(2, emptyToNull(txtMid.getText()));
                        pst.setString(3, txtLast.getText().trim());
                        pst.setString(4, emptyToNull(txtCity.getText()));
                        pst.setString(5, emptyToNull(txtArea.getText()));
                        pst.setString(6, emptyToNull(txtStreet.getText()));
                        pst.setString(7, emptyToNull(txtLandmark.getText()));
                        pst.setString(8, emptyToNull(txtPhone.getText()));
                        pst.setString(9, emptyToNull(txtEmail.getText()));
                        pst.setString(10, cmbPosition.getValue());
                        pst.setDate(11, Date.valueOf(dpHire.getValue()));
                        pst.setString(12, cmbStatus.getValue());
                        pst.setString(13, existing.getStaffId());
                        pst.executeUpdate();
                    }
                }
                loadStaffFromDB();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    // =====================================================
    // إعادة تعيين كلمة المرور لموظف (Reset Password)
    // =====================================================
    private void handleResetPassword() {
        StaffRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a staff member to reset their password.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password - " + sel.getFullName());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        PasswordField pfNew = new PasswordField();
        pfNew.setPromptText("New password (min 4 chars)");
        PasswordField pfConfirm = new PasswordField();
        pfConfirm.setPromptText("Confirm new password");

        grid.addRow(0, new Label("Username:"), new Label(sel.getUsername()));
        grid.addRow(1, new Label("New Password *:"), pfNew);
        grid.addRow(2, new Label("Confirm Password *:"), pfConfirm);

        dialog.getDialogPane().setContent(grid);

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            String p1 = pfNew.getText().trim();
            String p2 = pfConfirm.getText().trim();
            if (p1.length() < 4) {
                showAlert(Alert.AlertType.WARNING, "Invalid Password", "Password must be at least 4 characters.");
                return;
            }
            if (!p1.equals(p2)) {
                showAlert(Alert.AlertType.WARNING, "Mismatch", "Passwords do not match.");
                return;
            }

            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("UPDATE unistay.\"STAFF\" SET \"passwordHash\" = md5(?) WHERE \"staffId\" = ?")) {
                pst.setString(1, p1);
                pst.setString(2, sel.getStaffId());
                pst.executeUpdate();
                showAlert(Alert.AlertType.INFORMATION, "Password Updated", "Password reset successfully for " + sel.getUsername() + ".");
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void handleDeleteStaff() {
        StaffRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a staff member to delete.");
            return;
        }
        if (sel.getUsername().equalsIgnoreCase(loggedInUsername)) {
            showAlert(Alert.AlertType.WARNING, "Action Blocked", "You cannot delete your own active Manager account.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Staff Account: " + sel.getFullName() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"STAFF\" WHERE \"staffId\" = ?")) {
                pst.setString(1, sel.getStaffId());
                pst.executeUpdate();
                loadStaffFromDB();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Staff",
                        "This staff member has logged leases, inspections, or payments. Set their status to INACTIVE instead.\nDetails: " + ex.getMessage());
            }
        }
    }

    // =====================================================
    // دوال مساعدة
    // =====================================================
    private String generateNextStaffId() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(\"staffId\" FROM 5) AS INT)), 100) + 1 " +
                     "FROM unistay.\"STAFF\" WHERE \"staffId\" ~ '^STF-[0-9]+$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) return String.format("STF-%03d", rs.getInt(1));
        } catch (Exception ignored) {}
        return "STF-106";
    }

    private boolean isValidPhoneNumber(String phone) {
        if (phone == null || !phone.matches("^\\+?[0-9\\s-]{7,18}$")) return false;
        String digits = phone.replaceAll("[^0-9]", "");
        return digits.length() >= 7 && digits.length() <= 15;
    }

    private Button createBtn(String text, String bg, String fg) {
        Button b = new Button(text);
        b.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-font-weight: bold; " +
                   "-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; " +
                   "-fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
        return b;
    }

    private void styleCombo(ComboBox<String> c, boolean isSearchSelector) {
        c.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; " +
                   (isSearchSelector ? "-fx-font-weight: bold; -fx-background-color: #F7F9FC;" : "-fx-background-color: white;") +
                   "-fx-padding: 4 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7;");
    }

    private void styleTextField(TextField tf) {
        tf.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-padding: 7 12; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7;");
    }

    private String emptyToNull(String s) { return (s == null || s.trim().isEmpty()) ? null : s.trim(); }
    private String safe(String s) { return (s == null || s.isEmpty()) ? "-" : s; }
    private String raw(String s) { return s == null ? "" : s; }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    // =====================================================
    // كلاس تمثيل بيانات الموظف
    // =====================================================
    public static class StaffRecord {
        private final SimpleStringProperty staffId, username, fullName, position, phone, city, hireDate, lastLogin, status;
        private final String firstName, midName, lastName, area, street, landmark, email;
        private final LocalDate hireDateObj;

        public StaffRecord(String staffId, String username, String firstName, String midName, String lastName,
                           String city, String area, String street, String landmark, String phone, String email,
                           String position, LocalDate hireDate, String lastLogin, String status) {
            this.staffId = new SimpleStringProperty(staffId);
            this.username = new SimpleStringProperty(username);
            this.firstName = firstName;
            this.midName = midName;
            this.lastName = lastName;
            String midPart = (midName != null && !midName.isEmpty()) ? " " + midName + " " : " ";
            this.fullName = new SimpleStringProperty(firstName + midPart + lastName);
            this.city = new SimpleStringProperty(city != null ? city : "-");
            this.area = area;
            this.street = street;
            this.landmark = landmark;
            this.phone = new SimpleStringProperty(phone != null ? phone : "-");
            this.email = email;
            this.position = new SimpleStringProperty(position);
            this.hireDateObj = hireDate;
            this.hireDate = new SimpleStringProperty(hireDate.toString());
            this.lastLogin = new SimpleStringProperty(lastLogin);
            this.status = new SimpleStringProperty(status);
        }

        public String getStaffId() { return staffId.get(); }
        public SimpleStringProperty staffIdProperty() { return staffId; }
        public String getUsername() { return username.get(); }
        public SimpleStringProperty usernameProperty() { return username; }
        public String getFullName() { return fullName.get(); }
        public SimpleStringProperty fullNameProperty() { return fullName; }
        public String getPosition() { return position.get(); }
        public SimpleStringProperty positionProperty() { return position; }
        public String getPhone() { return phone.get(); }
        public SimpleStringProperty phoneProperty() { return phone; }
        public String getCity() { return city.get(); }
        public SimpleStringProperty cityProperty() { return city; }
        public SimpleStringProperty hireDateProperty() { return hireDate; }
        public SimpleStringProperty lastLoginProperty() { return lastLogin; }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public String getFirstName() { return firstName; }
        public String getMidName() { return midName; }
        public String getLastName() { return lastName; }
        public String getArea() { return area; }
        public String getStreet() { return street; }
        public String getLandmark() { return landmark; }
        public String getEmail() { return email; }
        public LocalDate getHireDate() { return hireDateObj; }
    }
}