package unistay;

import javafx.beans.property.SimpleIntegerProperty;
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
import java.time.Year;
import java.util.Optional;

public class StudentsPanel extends VBox {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";

    private TableView<StudentRecord> table;
    private ObservableList<StudentRecord> masterData = FXCollections.observableArrayList();
    private FilteredList<StudentRecord> filteredData;

    private ComboBox<String> searchByCombo;
    private TextField searchField;
    private ComboBox<String> statusFilter;
    private ComboBox<String> campusFilter;
    private ComboBox<String> genderFilter;
    private Label countLabel;

    public StudentsPanel() {
        setSpacing(18);
        setPadding(new Insets(25));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        // ==========================================
        // 1. شريط البحث المحدد والفلاتر وأزرار CRUD
        // ==========================================
        HBox searchAndFilterBar = new HBox(10);
        searchAndFilterBar.setAlignment(Pos.CENTER_LEFT);

        searchByCombo = new ComboBox<>();
        searchByCombo.getItems().addAll(
                "Full Name", "Student ID", "SSN", "Phone", "Major", "City", "Guarantor Name"
        );
        searchByCombo.setValue("Full Name");
        searchByCombo.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 5 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7; -fx-background-color: #F7F9FC;");

        searchField = new TextField();
        searchField.setPromptText("Enter value to search...");
        searchField.setPrefWidth(220);
        searchField.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-padding: 8 12; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7;");

        statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("All Statuses", "REGISTERED", "LOOKING");
        statusFilter.setValue("All Statuses");
        statusFilter.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-padding: 5 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7; -fx-background-color: white;");

        campusFilter = new ComboBox<>();
        campusFilter.getItems().addAll("All Campuses", "New Campus", "Old Campus");
        campusFilter.setValue("All Campuses");
        campusFilter.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-padding: 5 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7; -fx-background-color: white;");

        genderFilter = new ComboBox<>();
        genderFilter.getItems().addAll("All Genders", "M", "F");
        genderFilter.setValue("All Genders");
        genderFilter.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-padding: 5 8; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #DCE1E7; -fx-background-color: white;");

        Button btnReset = createActionButton("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setOnAction(e -> {
            searchByCombo.setValue("Full Name");
            searchField.clear();
            statusFilter.setValue("All Statuses");
            campusFilter.setValue("All Campuses");
            genderFilter.setValue("All Genders");
        });

        searchAndFilterBar.getChildren().addAll(searchByCombo, searchField, statusFilter, campusFilter, genderFilter, btnReset);

        // صف أزرار العمليات (CRUD)
        HBox actionBar = new HBox(10);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        countLabel = new Label("Showing 0 of 0 Students");
        countLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #7F8C8D;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createActionButton("+ Add Student", NAVY_BLUE, "white");
        Button btnView = createActionButton("View Profile", "#2980B9", "white");
        Button btnEdit = createActionButton("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createActionButton("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openStudentFormDialog(null));
        btnView.setOnAction(e -> handleViewStudent());
        btnEdit.setOnAction(e -> handleEditStudent());
        btnDelete.setOnAction(e -> handleDeleteStudent());

        actionBar.getChildren().addAll(countLabel, spacer, btnAdd, btnView, btnEdit, btnDelete);

        // ==========================================
        // 2. جدول الطلاب (TableView)
        // ==========================================
        table = new TableView<>();
        table.setPrefHeight(450);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-border-color: #E6E9EF; -fx-border-radius: 8;");

        // فتح ملف الطالب عند النقر المزدوج على الصف
        table.setRowFactory(tv -> {
            TableRow<StudentRecord> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    handleViewStudent();
                }
            });
            return row;
        });

        TableColumn<StudentRecord, String> colId = new TableColumn<>("Student ID");
        colId.setCellValueFactory(c -> c.getValue().studentIdProperty());
        colId.setMinWidth(115);

        TableColumn<StudentRecord, String> colName = new TableColumn<>("Full Name");
        colName.setCellValueFactory(c -> c.getValue().fullNameProperty());
        colName.setMinWidth(160);

        TableColumn<StudentRecord, String> colGender = new TableColumn<>("Gender");
        colGender.setCellValueFactory(c -> c.getValue().genderProperty());
        colGender.setMaxWidth(70);

        TableColumn<StudentRecord, String> colMajor = new TableColumn<>("Major");
        colMajor.setCellValueFactory(c -> c.getValue().majorProperty());
        colMajor.setMinWidth(145);

        TableColumn<StudentRecord, Number> colYear = new TableColumn<>("Year");
        colYear.setCellValueFactory(c -> c.getValue().academicYearProperty());
        colYear.setMaxWidth(60);

        TableColumn<StudentRecord, String> colCampus = new TableColumn<>("Campus");
        colCampus.setCellValueFactory(c -> c.getValue().campusProperty());
        colCampus.setMinWidth(110);

        TableColumn<StudentRecord, String> colPhone = new TableColumn<>("Phone");
        colPhone.setCellValueFactory(c -> c.getValue().phoneProperty());
        colPhone.setMinWidth(115);

        TableColumn<StudentRecord, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(c -> c.getValue().statusProperty());
        colStatus.setMinWidth(115);
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(item);
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    if (item.equalsIgnoreCase("REGISTERED")) {
                        badge.setStyle("-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else {
                        badge.setStyle("-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        table.getColumns().addAll(colId, colName, colGender, colMajor, colYear, colCampus, colPhone, colStatus);

        // ==========================================
        // 3. ربط الفلترة الديناميكية
        // ==========================================
        filteredData = new FilteredList<>(masterData, p -> true);
        table.setItems(filteredData);

        searchByCombo.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        campusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        genderFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        getChildren().addAll(searchAndFilterBar, actionBar, table);
        loadStudentsFromDB();
    }

    // ==========================================
    // توليد رقم طالب فريد تلقائياً (STU-YYYYNNN)
    // ==========================================
    private String generateNextStudentId() {
        int currentYear = Year.now().getValue();
        String sql = "SELECT COALESCE(MAX(CAST(RIGHT(\"studentId\", 3) AS INT)), 0) + 1 " +
                     "FROM unistay.\"STUDENT\" WHERE \"studentId\" ~ '^STU-[0-9]{7}$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                int nextSeq = rs.getInt(1);
                return String.format("STU-%d%03d", currentYear, nextSeq);
            }
        } catch (Exception e) {
            System.out.println("Error generating student ID: " + e.getMessage());
        }
        return "STU-" + currentYear + "001";
    }

    // ==========================================
    // تحميل الطلاب + الكفيل + السكن النشط من PostgreSQL
    // ==========================================
    private void loadStudentsFromDB() {
        masterData.clear();
        String query = "SELECT s.\"studentId\", s.\"ssn\", s.\"firstName\", s.\"midName\", s.\"lastName\", " +
                       "s.\"gender\"::text AS gender_txt, s.\"major\", s.\"academicYear\", s.\"campus\", " +
                       "s.\"city\", s.\"area\", s.\"street\", s.\"landmark\", s.\"phone\", s.\"email\", " +
                       "s.\"status\", s.\"guarantorSsn\", s.\"guarantorRelationship\", " +
                       "g.\"firstName\" AS g_first, g.\"midName\" AS g_mid, g.\"lastName\" AS g_last, " +
                       "g.\"phone\" AS g_phone, g.\"jobTitle\" AS g_job, g.\"city\" AS g_city, " +
                       "g.\"area\" AS g_area, g.\"street\" AS g_street, g.\"landmark\" AS g_landmark, " +
                       "active_lease.\"leaseNumber\", active_lease.\"agreedRentAmount\", active_lease.\"currency\", " +
                       "active_lease.bld_name, active_lease.unit_num, active_lease.room_num " +
                       "FROM unistay.\"STUDENT\" s " +
                       "LEFT JOIN unistay.\"GUARANTOR\" g ON s.\"guarantorSsn\" = g.\"ssn\" " +
                       "LEFT JOIN LATERAL (" +
                       "    SELECT ta.\"leaseNumber\", ta.\"agreedRentAmount\", ta.\"currency\", " +
                       "           COALESCE(b_dir.\"buildingName\", b_rm.\"buildingName\") AS bld_name, " +
                       "           COALESCE(hu_dir.\"unitNumber\", hu_rm.\"unitNumber\") AS unit_num, " +
                       "           r.\"roomNumber\" AS room_num " +
                       "    FROM unistay.\"TENANCY_AGREEMENT\" ta " +
                       "    LEFT JOIN unistay.\"HOUSING_UNIT\" hu_dir ON ta.\"unitId\" = hu_dir.\"unitId\" " +
                       "    LEFT JOIN unistay.\"BUILDING\" b_dir ON hu_dir.\"buildingId\" = b_dir.\"buildingId\" " +
                       "    LEFT JOIN unistay.\"ROOM\" r ON ta.\"roomId\" = r.\"roomId\" " +
                       "    LEFT JOIN unistay.\"HOUSING_UNIT\" hu_rm ON r.\"unitId\" = hu_rm.\"unitId\" " +
                       "    LEFT JOIN unistay.\"BUILDING\" b_rm ON hu_rm.\"buildingId\" = b_rm.\"buildingId\" " +
                       "    WHERE ta.\"studentId\" = s.\"studentId\" AND ta.\"status\" = 'ACTIVE' " +
                       "    ORDER BY ta.\"startDate\" DESC LIMIT 1" +
                       ") active_lease ON TRUE " +
                       "ORDER BY s.\"studentId\"";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(query);
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                masterData.add(new StudentRecord(
                        rs.getString("studentId"),
                        rs.getString("ssn"),
                        rs.getString("firstName"),
                        rs.getString("midName"),
                        rs.getString("lastName"),
                        rs.getString("gender_txt"),
                        rs.getString("major"),
                        rs.getInt("academicYear"),
                        rs.getString("campus"),
                        rs.getString("city"),
                        rs.getString("area"),
                        rs.getString("street"),
                        rs.getString("landmark"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("status"),
                        rs.getString("guarantorSsn"),
                        rs.getString("guarantorRelationship"),
                        rs.getString("g_first"),
                        rs.getString("g_mid"),
                        rs.getString("g_last"),
                        rs.getString("g_phone"),
                        rs.getString("g_job"),
                        rs.getString("g_city"),
                        rs.getString("g_area"),
                        rs.getString("g_street"),
                        rs.getString("g_landmark"),
                        rs.getString("leaseNumber"),
                        rs.getString("bld_name"),
                        rs.getString("unit_num"),
                        rs.getString("room_num"),
                        rs.getString("agreedRentAmount"),
                        rs.getString("currency")
                ));
            }
            applyFilters();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load students: " + e.getMessage());
        }
    }

    // ==========================================
    // تطبيق البحث المحدد بالحقل + الفلاتر
    // ==========================================
    private void applyFilters() {
        String field = searchByCombo.getValue();
        String keyword = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedStatus = statusFilter.getValue();
        String selectedCampus = campusFilter.getValue();
        String selectedGender = genderFilter.getValue();

        filteredData.setPredicate(student -> {
            boolean matchesStatus = selectedStatus == null || selectedStatus.equals("All Statuses")
                    || student.getStatus().equalsIgnoreCase(selectedStatus);

            boolean matchesCampus = selectedCampus == null || selectedCampus.equals("All Campuses")
                    || student.getCampus().equalsIgnoreCase(selectedCampus);

            boolean matchesGender = selectedGender == null || selectedGender.equals("All Genders")
                    || student.getGender().equalsIgnoreCase(selectedGender);

            boolean matchesKeyword = true;
            if (!keyword.isEmpty() && field != null) {
                switch (field) {
                    case "Full Name" -> matchesKeyword = student.getFullName().toLowerCase().contains(keyword);
                    case "Student ID" -> matchesKeyword = student.getStudentId().toLowerCase().contains(keyword);
                    case "SSN" -> matchesKeyword = student.getSsn().toLowerCase().contains(keyword);
                    case "Phone" -> matchesKeyword = student.getPhone().toLowerCase().contains(keyword);
                    case "Major" -> matchesKeyword = student.getMajor().toLowerCase().contains(keyword);
                    case "City" -> matchesKeyword = student.getCity().toLowerCase().contains(keyword);
                    case "Guarantor Name" -> matchesKeyword = student.getGuarantorFullName().toLowerCase().contains(keyword);
                }
            }

            return matchesStatus && matchesCampus && matchesGender && matchesKeyword;
        });

        countLabel.setText("Showing " + filteredData.size() + " of " + masterData.size() + " Students");
    }

    // ==========================================
    // عرض ملف الطالب + الكفيل + السكن النشط (View)
    // ==========================================
    private void handleViewStudent() {
        StudentRecord selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a student from the table first.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Student Profile - " + selected.getStudentId());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(22));
        content.setPrefWidth(500);
        content.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        Label header = new Label(selected.getFullName() + " (" + selected.getStudentId() + ")");
        header.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(8);

        addDetailRow(grid, 0, "Student SSN:", selected.getSsn());
        addDetailRow(grid, 1, "Gender:", selected.getGender().equals("M") ? "Male" : "Female");
        addDetailRow(grid, 2, "Major & Year:", selected.getMajor() + " (Year " + selected.getAcademicYear() + ")");
        addDetailRow(grid, 3, "Campus:", selected.getCampus());
        addDetailRow(grid, 4, "Phone / Email:", selected.getPhone() + " | " + safe(selected.getEmail()));
        addDetailRow(grid, 5, "Home Address:", selected.getCity() + ", " + safe(selected.getArea()) + ", " + safe(selected.getStreet()));
        addDetailRow(grid, 6, "Status:", selected.getStatus());

        Separator sep1 = new Separator();
        Label gHeader = new Label("Guarantor Information");
        gHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane gGrid = new GridPane();
        gGrid.setHgap(15);
        gGrid.setVgap(8);
        String gFull = (selected.getGuarantorFirst() != null)
                ? selected.getGuarantorFullName() + " (" + safe(selected.getGuarantorRelationship()) + ")"
                : "Not Assigned";
        addDetailRow(gGrid, 0, "Guarantor:", gFull);
        addDetailRow(gGrid, 1, "Guarantor SSN:", safe(selected.getGuarantorSsn()));
        addDetailRow(gGrid, 2, "Phone / Job:", safe(selected.getGuarantorPhone()) + " | " + safe(selected.getGuarantorJob()));
        addDetailRow(gGrid, 3, "Address:", safe(selected.getGuarantorCity()) + ", " + safe(selected.getGuarantorArea()));

        Separator sep2 = new Separator();
        Label hHeader = new Label("Current Housing Assignment");
        hHeader.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane hGrid = new GridPane();
        hGrid.setHgap(15);
        hGrid.setVgap(8);
        if (selected.getActiveLeaseNumber() != null) {
            String unitInfo = "Unit " + selected.getActiveUnitNumber() +
                    (selected.getActiveRoomNumber() != null ? " (Room " + selected.getActiveRoomNumber() + ")" : " (Entire Unit)");
            addDetailRow(hGrid, 0, "Active Lease:", selected.getActiveLeaseNumber());
            addDetailRow(hGrid, 1, "Building:", selected.getActiveBuildingName());
            addDetailRow(hGrid, 2, "Unit / Room:", unitInfo);
            addDetailRow(hGrid, 3, "Agreed Rent:", selected.getActiveRentAmount() + " " + selected.getActiveCurrency());
        } else {
            addDetailRow(hGrid, 0, "Accommodation:", "No active lease assigned yet.");
        }

        content.getChildren().addAll(header, grid, sep1, gHeader, gGrid, sep2, hHeader, hGrid);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    // ==========================================
    // تعديل وحذف الطالب (Edit & Delete)
    // ==========================================
    private void handleEditStudent() {
        StudentRecord selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a student to edit.");
            return;
        }
        openStudentFormDialog(selected);
    }

    private void handleDeleteStudent() {
        StudentRecord selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a student to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Student: " + selected.getFullName() + "?");
        confirm.setContentText("Are you sure you want to delete student ID " + selected.getStudentId() + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String sql = "DELETE FROM unistay.\"STUDENT\" WHERE \"studentId\" = ?";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setString(1, selected.getStudentId());
                pst.executeUpdate();
                loadStudentsFromDB();
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Student removed successfully.");
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Student",
                        "This student is linked to an existing Tenancy Agreement or Housing Request.\nDetails: " + ex.getMessage());
            }
        }
    }

    // ==========================================
    // نموذج التسجيل والتعديل (Auto-ID + New Guarantor + Smart Validation)
    // ==========================================
    private void openStudentFormDialog(StudentRecord existing) {
        boolean isEdit = (existing != null);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Student - " + existing.getStudentId() : "Register New Student");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox mainFormBox = new VBox(16);
        mainFormBox.setPadding(new Insets(20));
        mainFormBox.setStyle("-fx-font-family: 'Montserrat'; -fx-background-color: white;");

        // --- القسم 1: بيانات الطالب ---
        Label secStudent = new Label("1. Student Information");
        secStudent.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        GridPane studentGrid = new GridPane();
        studentGrid.setHgap(14);
        studentGrid.setVgap(10);

        String generatedId = isEdit ? existing.getStudentId() : generateNextStudentId();
        TextField txtId = new TextField(generatedId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + "; -fx-border-color: #CBD5E1; -fx-border-radius: 5;");

        TextField txtSsn = new TextField(isEdit ? existing.getSsn() : "");
        txtSsn.setPromptText("National ID / SSN");

        TextField txtFirst = new TextField(isEdit ? existing.getFirstName() : "");
        TextField txtMid = new TextField(isEdit ? raw(existing.getMidName()) : "");
        TextField txtLast = new TextField(isEdit ? existing.getLastName() : "");

        ComboBox<String> cmbGender = new ComboBox<>(FXCollections.observableArrayList("M", "F"));
        cmbGender.setValue(isEdit ? existing.getGender() : "M");

        TextField txtMajor = new TextField(isEdit ? raw(existing.getMajor()) : "");
        ComboBox<Integer> cmbYear = new ComboBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6));
        cmbYear.setValue(isEdit ? existing.getAcademicYear() : 1);

        ComboBox<String> cmbCampus = new ComboBox<>(FXCollections.observableArrayList("New Campus", "Old Campus"));
        cmbCampus.setValue(isEdit && existing.getCampus() != null ? existing.getCampus() : "New Campus");

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList("LOOKING", "REGISTERED"));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "LOOKING");

        TextField txtPhone = new TextField(isEdit ? existing.getPhone() : "");
        txtPhone.setPromptText("e.g., 0599123456 / +972...");
        TextField txtEmail = new TextField(isEdit ? raw(existing.getEmail()) : "");
        TextField txtCity = new TextField(isEdit ? existing.getCity() : "Nablus");
        TextField txtArea = new TextField(isEdit ? raw(existing.getArea()) : "");
        TextField txtStreet = new TextField(isEdit ? raw(existing.getStreet()) : "");
        TextField txtLandmark = new TextField(isEdit ? raw(existing.getLandmark()) : "");

        studentGrid.addRow(0, new Label("Student ID (Auto):"), txtId, new Label("Student SSN *:"), txtSsn);
        studentGrid.addRow(1, new Label("First Name *:"), txtFirst, new Label("Middle Name:"), txtMid);
        studentGrid.addRow(2, new Label("Last Name *:"), txtLast, new Label("Gender *:"), cmbGender);
        studentGrid.addRow(3, new Label("Major:"), txtMajor, new Label("Academic Year:"), cmbYear);
        studentGrid.addRow(4, new Label("Campus:"), cmbCampus, new Label("Status *:"), cmbStatus);
        studentGrid.addRow(5, new Label("Phone *:"), txtPhone, new Label("Email:"), txtEmail);
        studentGrid.addRow(6, new Label("City *:"), txtCity, new Label("Area:"), txtArea);
        studentGrid.addRow(7, new Label("Street:"), txtStreet, new Label("Landmark:"), txtLandmark);

        // --- القسم 2: بيانات الضامن (New Guarantor افتراضياً) ---
        Separator sep = new Separator();
        HBox guarantorHeaderRow = new HBox(15);
        guarantorHeaderRow.setAlignment(Pos.CENTER_LEFT);

        Label secGuarantor = new Label("2. Guarantor Information");
        secGuarantor.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        CheckBox chkExistingGuarantor = new CheckBox("Same guarantor as an existing student (e.g., Sibling)");
        chkExistingGuarantor.setStyle("-fx-font-size: 12px; -fx-text-fill: #555555;");

        guarantorHeaderRow.getChildren().addAll(secGuarantor, chkExistingGuarantor);

        GridPane newGuarantorGrid = new GridPane();
        newGuarantorGrid.setHgap(14);
        newGuarantorGrid.setVgap(10);

        TextField txtGSsn = new TextField(isEdit ? raw(existing.getGuarantorSsn()) : "");
        txtGSsn.setPromptText("Guarantor SSN");
        if (isEdit && existing.getGuarantorSsn() != null) {
            txtGSsn.setDisable(true);
        }

        TextField txtGFirst = new TextField(isEdit ? raw(existing.getGuarantorFirst()) : "");
        TextField txtGMid = new TextField(isEdit ? raw(existing.getGuarantorMid()) : "");
        TextField txtGLast = new TextField(isEdit ? raw(existing.getGuarantorLast()) : "");
        TextField txtGPhone = new TextField(isEdit ? raw(existing.getGuarantorPhone()) : "");
        txtGPhone.setPromptText("e.g., 0598123456 / +972...");
        TextField txtGJob = new TextField(isEdit ? raw(existing.getGuarantorJob()) : "");
        TextField txtGCity = new TextField(isEdit && existing.getGuarantorCity() != null ? existing.getGuarantorCity() : "Nablus");
        TextField txtGArea = new TextField(isEdit ? raw(existing.getGuarantorArea()) : "");
        TextField txtGStreet = new TextField(isEdit ? raw(existing.getGuarantorStreet()) : "");
        TextField txtGLandmark = new TextField(isEdit ? raw(existing.getGuarantorLandmark()) : "");
        TextField txtRel = new TextField(isEdit ? raw(existing.getGuarantorRelationship()) : "");
        txtRel.setPromptText("e.g., Father, Mother, Uncle");

        newGuarantorGrid.addRow(0, new Label("Guarantor SSN *:"), txtGSsn, new Label("Relationship *:"), txtRel);
        newGuarantorGrid.addRow(1, new Label("First Name *:"), txtGFirst, new Label("Middle Name:"), txtGMid);
        newGuarantorGrid.addRow(2, new Label("Last Name *:"), txtGLast, new Label("Phone *:"), txtGPhone);
        newGuarantorGrid.addRow(3, new Label("Job Title:"), txtGJob, new Label("City *:"), txtGCity);
        newGuarantorGrid.addRow(4, new Label("Area:"), txtGArea, new Label("Street:"), txtGStreet);
        newGuarantorGrid.addRow(5, new Label("Landmark:"), txtGLandmark);

        GridPane existingGuarantorGrid = new GridPane();
        existingGuarantorGrid.setHgap(14);
        existingGuarantorGrid.setVgap(10);
        ComboBox<String> cmbExistingGuarantor = new ComboBox<>();
        loadGuarantorsIntoCombo(cmbExistingGuarantor);
        TextField txtExistingRel = new TextField(isEdit ? raw(existing.getGuarantorRelationship()) : "");
        txtExistingRel.setPromptText("e.g., Son, Daughter");
        existingGuarantorGrid.addRow(0, new Label("Select Guarantor *:"), cmbExistingGuarantor, new Label("Relationship *:"), txtExistingRel);
        existingGuarantorGrid.setVisible(false);
        existingGuarantorGrid.setManaged(false);

        chkExistingGuarantor.selectedProperty().addListener((obs, oldVal, useExisting) -> {
            newGuarantorGrid.setVisible(!useExisting);
            newGuarantorGrid.setManaged(!useExisting);
            existingGuarantorGrid.setVisible(useExisting);
            existingGuarantorGrid.setManaged(useExisting);
            dialog.getDialogPane().getScene().getWindow().sizeToScene();
        });

        mainFormBox.getChildren().addAll(secStudent, studentGrid, sep, guarantorHeaderRow, newGuarantorGrid, existingGuarantorGrid);

        ScrollPane scrollPane = new ScrollPane(mainFormBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefViewportHeight(540);
        scrollPane.setStyle("-fx-background-color: white; -fx-border-color: transparent;");

        dialog.getDialogPane().setContent(scrollPane);

        Optional<ButtonType> response = dialog.showAndWait();
        if (response.isPresent() && response.get() == ButtonType.OK) {
            String studentSsnVal = txtSsn.getText().trim();
            String studentPhoneVal = txtPhone.getText().trim();

            if (studentSsnVal.isEmpty() || txtFirst.getText().trim().isEmpty()
                    || txtLast.getText().trim().isEmpty() || txtCity.getText().trim().isEmpty()
                    || studentPhoneVal.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Required Fields", "Please fill all required Student fields marked with *.");
                return;
            }

            if (!isValidPhoneNumber(studentPhoneVal)) {
                showAlert(Alert.AlertType.WARNING, "Invalid Student Phone",
                        "Please enter a valid local or international phone number (7 to 15 digits, numbers/+/- only).");
                return;
            }

            boolean useExisting = chkExistingGuarantor.isSelected();
            String finalGuarantorSsn;
            String finalRelationship;

            if (useExisting) {
                if (cmbExistingGuarantor.getValue() == null || !cmbExistingGuarantor.getValue().contains(" - ")) {
                    showAlert(Alert.AlertType.WARNING, "Missing Guarantor", "Please select an existing guarantor from the list.");
                    return;
                }
                finalGuarantorSsn = cmbExistingGuarantor.getValue().split(" - ")[0].trim();
                finalRelationship = emptyToNull(txtExistingRel.getText());
            } else {
                String gPhoneVal = txtGPhone.getText().trim();
                if (txtGSsn.getText().trim().isEmpty() || txtGFirst.getText().trim().isEmpty()
                        || txtGLast.getText().trim().isEmpty() || gPhoneVal.isEmpty()
                        || txtGCity.getText().trim().isEmpty()) {
                    showAlert(Alert.AlertType.WARNING, "Missing Guarantor Fields", "Please fill all required Guarantor fields marked with *.");
                    return;
                }
                if (!isValidPhoneNumber(gPhoneVal)) {
                    showAlert(Alert.AlertType.WARNING, "Invalid Guarantor Phone",
                            "Please enter a valid local or international phone number for the guarantor (7 to 15 digits).");
                    return;
                }
                finalGuarantorSsn = txtGSsn.getText().trim();
                finalRelationship = emptyToNull(txtRel.getText());
            }

            // منع الطالب من كفالة نفسه
            if (studentSsnVal.equalsIgnoreCase(finalGuarantorSsn)) {
                showAlert(Alert.AlertType.WARNING, "Logical Validation Error",
                        "Student SSN and Guarantor SSN cannot be the same. A student cannot act as their own guarantor.");
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // التأكد من عدم تكرار رقم هوية الطالب
                    String checkSsnSql = isEdit
                            ? "SELECT 1 FROM unistay.\"STUDENT\" WHERE \"ssn\" = ? AND \"studentId\" <> ?"
                            : "SELECT 1 FROM unistay.\"STUDENT\" WHERE \"ssn\" = ?";
                    try (PreparedStatement chkStmt = conn.prepareStatement(checkSsnSql)) {
                        chkStmt.setString(1, studentSsnVal);
                        if (isEdit) {
                            chkStmt.setString(2, existing.getStudentId());
                        }
                        if (chkStmt.executeQuery().next()) {
                            conn.rollback();
                            showAlert(Alert.AlertType.WARNING, "Duplicate Student SSN",
                                    "Another student with SSN " + studentSsnVal + " is already registered.");
                            return;
                        }
                    }

                    if (!isEdit) {
                        if (!useExisting) {
                            String insertGuarantorSql = "INSERT INTO unistay.\"GUARANTOR\" " +
                                    "(\"ssn\", \"firstName\", \"midName\", \"lastName\", \"phone\", \"jobTitle\", \"city\", \"area\", \"street\", \"landmark\") " +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (\"ssn\") DO NOTHING";
                            try (PreparedStatement pstG = conn.prepareStatement(insertGuarantorSql)) {
                                pstG.setString(1, finalGuarantorSsn);
                                pstG.setString(2, txtGFirst.getText().trim());
                                pstG.setString(3, emptyToNull(txtGMid.getText()));
                                pstG.setString(4, txtGLast.getText().trim());
                                pstG.setString(5, txtGPhone.getText().trim());
                                pstG.setString(6, emptyToNull(txtGJob.getText()));
                                pstG.setString(7, txtGCity.getText().trim());
                                pstG.setString(8, emptyToNull(txtGArea.getText()));
                                pstG.setString(9, emptyToNull(txtGStreet.getText()));
                                pstG.setString(10, emptyToNull(txtGLandmark.getText()));
                                pstG.executeUpdate();
                            }
                        }

                        String insertStudentSql = "INSERT INTO unistay.\"STUDENT\" " +
                                "(\"studentId\", \"ssn\", \"firstName\", \"midName\", \"lastName\", \"gender\", \"major\", \"academicYear\", " +
                                "\"campus\", \"city\", \"area\", \"street\", \"landmark\", \"phone\", \"email\", \"status\", \"guarantorSsn\", \"guarantorRelationship\") " +
                                "VALUES (?, ?, ?, ?, ?, ?::unistay.\"genderType\", ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                        try (PreparedStatement pstS = conn.prepareStatement(insertStudentSql)) {
                            pstS.setString(1, generatedId);
                            pstS.setString(2, studentSsnVal);
                            pstS.setString(3, txtFirst.getText().trim());
                            pstS.setString(4, emptyToNull(txtMid.getText()));
                            pstS.setString(5, txtLast.getText().trim());
                            pstS.setString(6, cmbGender.getValue());
                            pstS.setString(7, emptyToNull(txtMajor.getText()));
                            pstS.setInt(8, cmbYear.getValue());
                            pstS.setString(9, cmbCampus.getValue());
                            pstS.setString(10, txtCity.getText().trim());
                            pstS.setString(11, emptyToNull(txtArea.getText()));
                            pstS.setString(12, emptyToNull(txtStreet.getText()));
                            pstS.setString(13, emptyToNull(txtLandmark.getText()));
                            pstS.setString(14, studentPhoneVal);
                            pstS.setString(15, emptyToNull(txtEmail.getText()));
                            pstS.setString(16, cmbStatus.getValue());
                            pstS.setString(17, finalGuarantorSsn);
                            pstS.setString(18, finalRelationship);
                            pstS.executeUpdate();
                        }
                    } else {
                        if (!useExisting) {
                            String upsertGuarantorSql = "INSERT INTO unistay.\"GUARANTOR\" " +
                                    "(\"ssn\", \"firstName\", \"midName\", \"lastName\", \"phone\", \"jobTitle\", \"city\", \"area\", \"street\", \"landmark\") " +
                                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                                    "ON CONFLICT (\"ssn\") DO UPDATE SET " +
                                    "\"firstName\"=EXCLUDED.\"firstName\", \"midName\"=EXCLUDED.\"midName\", \"lastName\"=EXCLUDED.\"lastName\", " +
                                    "\"phone\"=EXCLUDED.\"phone\", \"jobTitle\"=EXCLUDED.\"jobTitle\", \"city\"=EXCLUDED.\"city\", " +
                                    "\"area\"=EXCLUDED.\"area\", \"street\"=EXCLUDED.\"street\", \"landmark\"=EXCLUDED.\"landmark\"";
                            try (PreparedStatement pstG = conn.prepareStatement(upsertGuarantorSql)) {
                                pstG.setString(1, finalGuarantorSsn);
                                pstG.setString(2, txtGFirst.getText().trim());
                                pstG.setString(3, emptyToNull(txtGMid.getText()));
                                pstG.setString(4, txtGLast.getText().trim());
                                pstG.setString(5, txtGPhone.getText().trim());
                                pstG.setString(6, emptyToNull(txtGJob.getText()));
                                pstG.setString(7, txtGCity.getText().trim());
                                pstG.setString(8, emptyToNull(txtGArea.getText()));
                                pstG.setString(9, emptyToNull(txtGStreet.getText()));
                                pstG.setString(10, emptyToNull(txtGLandmark.getText()));
                                pstG.executeUpdate();
                            }
                        }

                        String updateStudentSql = "UPDATE unistay.\"STUDENT\" SET " +
                                "\"ssn\"=?, \"firstName\"=?, \"midName\"=?, \"lastName\"=?, \"gender\"=?::unistay.\"genderType\", " +
                                "\"major\"=?, \"academicYear\"=?, \"campus\"=?, \"city\"=?, \"area\"=?, \"street\"=?, \"landmark\"=?, " +
                                "\"phone\"=?, \"email\"=?, \"status\"=?, \"guarantorSsn\"=?, \"guarantorRelationship\"=? " +
                                "WHERE \"studentId\"=?";
                        try (PreparedStatement pstS = conn.prepareStatement(updateStudentSql)) {
                            pstS.setString(1, studentSsnVal);
                            pstS.setString(2, txtFirst.getText().trim());
                            pstS.setString(3, emptyToNull(txtMid.getText()));
                            pstS.setString(4, txtLast.getText().trim());
                            pstS.setString(5, cmbGender.getValue());
                            pstS.setString(6, emptyToNull(txtMajor.getText()));
                            pstS.setInt(7, cmbYear.getValue());
                            pstS.setString(8, cmbCampus.getValue());
                            pstS.setString(9, txtCity.getText().trim());
                            pstS.setString(10, emptyToNull(txtArea.getText()));
                            pstS.setString(11, emptyToNull(txtStreet.getText()));
                            pstS.setString(12, emptyToNull(txtLandmark.getText()));
                            pstS.setString(13, studentPhoneVal);
                            pstS.setString(14, emptyToNull(txtEmail.getText()));
                            pstS.setString(15, cmbStatus.getValue());
                            pstS.setString(16, finalGuarantorSsn);
                            pstS.setString(17, finalRelationship);
                            pstS.setString(18, existing.getStudentId());
                            pstS.executeUpdate();
                        }
                    }

                    conn.commit();
                    loadStudentsFromDB();
                } catch (SQLException innerEx) {
                    conn.rollback();
                    throw innerEx;
                }
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void loadGuarantorsIntoCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"ssn\", \"firstName\", \"lastName\" FROM unistay.\"GUARANTOR\" ORDER BY \"firstName\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("ssn") + " - " + rs.getString("firstName") + " " + rs.getString("lastName"));
            }
        } catch (Exception e) {
            System.out.println("Error loading guarantors: " + e.getMessage());
        }
    }

    // فحص مرن للأرقام المحلية والدولية (يقبل 059/056/050/+972/+962 وغيرها ويمنع الحروف والأرقام الوهمية)
    private boolean isValidPhoneNumber(String phone) {
        if (phone == null || !phone.matches("^\\+?[0-9\\s-]{7,18}$")) {
            return false;
        }
        String digitsOnly = phone.replaceAll("[^0-9]", "");
        return digitsOnly.length() >= 7 && digitsOnly.length() <= 15;
    }

    // ==========================================
    // دوال مساعدة
    // ==========================================
    private Button createActionButton(String text, String bgColor, String textColor) {
        Button btn = new Button(text);
        btn.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; " +
                     "-fx-background-color: " + bgColor + "; -fx-text-fill: " + textColor + "; " +
                     "-fx-padding: 8 15; -fx-background-radius: 8; -fx-cursor: hand;");
        return btn;
    }

    private void addDetailRow(GridPane grid, int row, String label, String value) {
        Label l = new Label(label);
        l.setStyle("-fx-font-weight: bold; -fx-text-fill: #555555;");
        Label v = new Label(value);
        v.setStyle("-fx-text-fill: #10223E;");
        grid.addRow(row, l, v);
    }

    private String emptyToNull(String val) {
        return (val == null || val.trim().isEmpty()) ? null : val.trim();
    }

    private String safe(String val) {
        return (val == null || val.isEmpty()) ? "-" : val;
    }

    private String raw(String val) {
        return val == null ? "" : val;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // ==========================================
    // كلاس تمثيل بيانات الطالب للجدول
    // ==========================================
    public static class StudentRecord {
        private final SimpleStringProperty studentId;
        private final SimpleStringProperty ssn;
        private final SimpleStringProperty firstName;
        private final SimpleStringProperty midName;
        private final SimpleStringProperty lastName;
        private final SimpleStringProperty fullName;
        private final SimpleStringProperty gender;
        private final SimpleStringProperty major;
        private final SimpleIntegerProperty academicYear;
        private final SimpleStringProperty campus;
        private final SimpleStringProperty city;
        private final SimpleStringProperty area;
        private final SimpleStringProperty street;
        private final SimpleStringProperty landmark;
        private final SimpleStringProperty phone;
        private final SimpleStringProperty email;
        private final SimpleStringProperty status;
        private final SimpleStringProperty guarantorSsn;
        private final SimpleStringProperty guarantorRelationship;
        private final String guarantorFirst;
        private final String guarantorMid;
        private final String guarantorLast;
        private final String guarantorPhone;
        private final String guarantorJob;
        private final String guarantorCity;
        private final String guarantorArea;
        private final String guarantorStreet;
        private final String guarantorLandmark;
        private final String activeLeaseNumber;
        private final String activeBuildingName;
        private final String activeUnitNumber;
        private final String activeRoomNumber;
        private final String activeRentAmount;
        private final String activeCurrency;

        public StudentRecord(String studentId, String ssn, String firstName, String midName, String lastName,
                             String gender, String major, int academicYear, String campus, String city,
                             String area, String street, String landmark, String phone, String email,
                             String status, String guarantorSsn, String guarantorRelationship,
                             String guarantorFirst, String guarantorMid, String guarantorLast,
                             String guarantorPhone, String guarantorJob, String guarantorCity,
                             String guarantorArea, String guarantorStreet, String guarantorLandmark,
                             String activeLeaseNumber, String activeBuildingName, String activeUnitNumber,
                             String activeRoomNumber, String activeRentAmount, String activeCurrency) {
            this.studentId = new SimpleStringProperty(studentId);
            this.ssn = new SimpleStringProperty(ssn);
            this.firstName = new SimpleStringProperty(firstName);
            this.midName = new SimpleStringProperty(midName);
            this.lastName = new SimpleStringProperty(lastName);
            String midPart = (midName != null && !midName.isEmpty()) ? " " + midName + " " : " ";
            this.fullName = new SimpleStringProperty(firstName + midPart + lastName);
            this.gender = new SimpleStringProperty(gender);
            this.major = new SimpleStringProperty(major != null ? major : "-");
            this.academicYear = new SimpleIntegerProperty(academicYear);
            this.campus = new SimpleStringProperty(campus != null ? campus : "-");
            this.city = new SimpleStringProperty(city);
            this.area = new SimpleStringProperty(area);
            this.street = new SimpleStringProperty(street);
            this.landmark = new SimpleStringProperty(landmark);
            this.phone = new SimpleStringProperty(phone);
            this.email = new SimpleStringProperty(email);
            this.status = new SimpleStringProperty(status);
            this.guarantorSsn = new SimpleStringProperty(guarantorSsn);
            this.guarantorRelationship = new SimpleStringProperty(guarantorRelationship);
            this.guarantorFirst = guarantorFirst;
            this.guarantorMid = guarantorMid;
            this.guarantorLast = guarantorLast;
            this.guarantorPhone = guarantorPhone;
            this.guarantorJob = guarantorJob;
            this.guarantorCity = guarantorCity;
            this.guarantorArea = guarantorArea;
            this.guarantorStreet = guarantorStreet;
            this.guarantorLandmark = guarantorLandmark;
            this.activeLeaseNumber = activeLeaseNumber;
            this.activeBuildingName = activeBuildingName;
            this.activeUnitNumber = activeUnitNumber;
            this.activeRoomNumber = activeRoomNumber;
            this.activeRentAmount = activeRentAmount;
            this.activeCurrency = activeCurrency;
        }

        public String getStudentId() { return studentId.get(); }
        public SimpleStringProperty studentIdProperty() { return studentId; }
        public String getSsn() { return ssn.get(); }
        public String getFirstName() { return firstName.get(); }
        public String getMidName() { return midName.get(); }
        public String getLastName() { return lastName.get(); }
        public String getFullName() { return fullName.get(); }
        public SimpleStringProperty fullNameProperty() { return fullName; }
        public String getGender() { return gender.get(); }
        public SimpleStringProperty genderProperty() { return gender; }
        public String getMajor() { return major.get(); }
        public SimpleStringProperty majorProperty() { return major; }
        public int getAcademicYear() { return academicYear.get(); }
        public SimpleIntegerProperty academicYearProperty() { return academicYear; }
        public String getCampus() { return campus.get(); }
        public SimpleStringProperty campusProperty() { return campus; }
        public String getCity() { return city.get(); }
        public String getArea() { return area.get(); }
        public String getStreet() { return street.get(); }
        public String getLandmark() { return landmark.get(); }
        public String getPhone() { return phone.get(); }
        public SimpleStringProperty phoneProperty() { return phone; }
        public String getEmail() { return email.get(); }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public String getGuarantorSsn() { return guarantorSsn.get(); }
        public String getGuarantorRelationship() { return guarantorRelationship.get(); }
        public String getGuarantorFirst() { return guarantorFirst; }
        public String getGuarantorMid() { return guarantorMid; }
        public String getGuarantorLast() { return guarantorLast; }
        public String getGuarantorPhone() { return guarantorPhone; }
        public String getGuarantorJob() { return guarantorJob; }
        public String getGuarantorCity() { return guarantorCity; }
        public String getGuarantorArea() { return guarantorArea; }
        public String getGuarantorStreet() { return guarantorStreet; }
        public String getGuarantorLandmark() { return guarantorLandmark; }
        public String getGuarantorFullName() {
            if (guarantorFirst == null) return "";
            return guarantorFirst + (guarantorLast != null ? " " + guarantorLast : "");
        }
        public String getActiveLeaseNumber() { return activeLeaseNumber; }
        public String getActiveBuildingName() { return activeBuildingName; }
        public String getActiveUnitNumber() { return activeUnitNumber; }
        public String getActiveRoomNumber() { return activeRoomNumber; }
        public String getActiveRentAmount() { return activeRentAmount; }
        public String getActiveCurrency() { return activeCurrency; }
    }
}