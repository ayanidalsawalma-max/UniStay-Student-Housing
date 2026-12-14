package unistay;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.time.LocalDate;
import java.time.Year;
import java.util.Optional;

public class ContractsPanel extends VBox {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";

    private String loggedInUsername;

    private TabPane tabPane;
    private Tab tabTenancy;
    private Tab tabRequests;
    private Tab tabManagement;
    private Tab tabOwners;

    // --- 1. عقود الإيجار (TENANCY_AGREEMENT) ---
    private TableView<TenancyRecord> leaseTable;
    private ObservableList<TenancyRecord> leaseMaster = FXCollections.observableArrayList();
    private FilteredList<TenancyRecord> leaseFiltered;
    private ComboBox<String> leaseSearchBy;
    private TextField leaseSearchField;
    private ComboBox<String> leaseStatusFilter;
    private ComboBox<String> leaseArchiveFilter;
    private Label leaseCountLabel;

    // --- 2. طلبات السكن (HOUSING_REQUEST) ---
    private TableView<RequestRecord> reqTable;
    private ObservableList<RequestRecord> reqMaster = FXCollections.observableArrayList();
    private FilteredList<RequestRecord> reqFiltered;
    private ComboBox<String> reqSearchBy;
    private TextField reqSearchField;
    private ComboBox<String> reqStatusFilter;
    private Label reqCountLabel;

    // --- 3. عقود الإدارة مع الملاك (MANAGEMENT_AGREEMENT) ---
    private TableView<ManagementRecord> mgtTable;
    private ObservableList<ManagementRecord> mgtMaster = FXCollections.observableArrayList();
    private FilteredList<ManagementRecord> mgtFiltered;
    private ComboBox<String> mgtSearchBy;
    private TextField mgtSearchField;
    private ComboBox<String> mgtStatusFilter;
    private Label mgtCountLabel;

    // --- 4. الملاك (OWNER) ---
    private TableView<OwnerRecord> ownerTable;
    private ObservableList<OwnerRecord> ownerMaster = FXCollections.observableArrayList();
    private FilteredList<OwnerRecord> ownerFiltered;
    private ComboBox<String> ownerSearchBy;
    private TextField ownerSearchField;
    private Label ownerCountLabel;

    public ContractsPanel() {
        this("");
    }

    public ContractsPanel(String loggedInUsername) {
        this.loggedInUsername = loggedInUsername == null ? "" : loggedInUsername;

        setSpacing(15);
        setPadding(new Insets(20));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px;");

        tabTenancy = new Tab("1. Tenancy Agreements", buildTenancyTab());
        tabRequests = new Tab("2. Housing Requests", buildRequestsTab());
        tabManagement = new Tab("3. Management Agreements", buildManagementTab());
        tabOwners = new Tab("4. Property Owners", buildOwnersTab());

        tabPane.getTabs().addAll(tabTenancy, tabRequests, tabManagement, tabOwners);
        getChildren().add(tabPane);

        refreshAllData();
    }

    private void refreshAllData() {
        loadTenancyAgreements();
        loadHousingRequests();
        loadManagementAgreements();
        loadOwners();
    }

    // =========================================================================
    // التبويب الأول: عقود إيجار الطلاب + الطباعة + الأرشفة المزدوجة
    // =========================================================================
    private VBox buildTenancyTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        leaseSearchBy = new ComboBox<>(FXCollections.observableArrayList(
                "Lease Number", "Student Name", "Student ID", "Building Name", "Guarantor Name"
        ));
        leaseSearchBy.setValue("Lease Number");
        styleCombo(leaseSearchBy, true);

        leaseSearchField = new TextField();
        leaseSearchField.setPromptText("Search tenancy contracts...");
        leaseSearchField.setPrefWidth(210);
        styleTextField(leaseSearchField);

        leaseStatusFilter = new ComboBox<>(FXCollections.observableArrayList("All Statuses", "ACTIVE", "COMPLETED", "CANCELLED"));
        leaseStatusFilter.setValue("All Statuses");
        styleCombo(leaseStatusFilter, false);

        leaseArchiveFilter = new ComboBox<>(FXCollections.observableArrayList("All Archives", "Archived Only", "Pending Scan"));
        leaseArchiveFilter.setValue("All Archives");
        styleCombo(leaseArchiveFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            leaseSearchBy.setValue("Lease Number");
            leaseSearchField.clear();
            leaseStatusFilter.setValue("All Statuses");
            leaseArchiveFilter.setValue("All Archives");
        });

        filterBar.getChildren().addAll(leaseSearchBy, leaseSearchField, leaseStatusFilter, leaseArchiveFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        leaseCountLabel = new Label("Showing 0 Contracts");
        leaseCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ New Lease", NAVY_BLUE, "white");
        Button btnPrint = createBtn("Print Contract", "#34495E", "white");
        Button btnArchive = createBtn("Archive Signed Copy", "#16A085", "white");
        Button btnOpenFile = createBtn("Open Scan", "#2980B9", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openTenancyDialog(null, null));
        btnPrint.setOnAction(e -> handlePrintTenancyContract());
        btnArchive.setOnAction(e -> handleArchiveTenancyScan());
        btnOpenFile.setOnAction(e -> handleOpenTenancyScan());
        btnEdit.setOnAction(e -> {
            TenancyRecord sel = leaseTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a tenancy agreement to edit."); return; }
            openTenancyDialog(sel, null);
        });
        btnDelete.setOnAction(e -> deleteTenancyAgreement());

        actionBar.getChildren().addAll(leaseCountLabel, spacer, btnAdd, btnPrint, btnArchive, btnOpenFile, btnEdit, btnDelete);

        leaseTable = new TableView<>();
        leaseTable.setPrefHeight(430);
        leaseTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        leaseTable.setRowFactory(tv -> {
            TableRow<TenancyRecord> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) handlePrintTenancyContract(); });
            return row;
        });

        TableColumn<TenancyRecord, String> cNum = new TableColumn<>("Lease #");
        cNum.setCellValueFactory(c -> c.getValue().leaseNumberProperty());
        cNum.setMinWidth(105);

        TableColumn<TenancyRecord, String> cStu = new TableColumn<>("Student");
        cStu.setCellValueFactory(c -> c.getValue().studentNameProperty());
        cStu.setMinWidth(145);

        TableColumn<TenancyRecord, String> cProp = new TableColumn<>("Accommodation");
        cProp.setCellValueFactory(c -> c.getValue().propertyDisplayProperty());
        cProp.setMinWidth(165);

        TableColumn<TenancyRecord, String> cType = new TableColumn<>("Basis");
        cType.setCellValueFactory(c -> c.getValue().allocationTypeProperty());
        cType.setMaxWidth(75);

        TableColumn<TenancyRecord, String> cPeriod = new TableColumn<>("Lease Period");
        cPeriod.setCellValueFactory(c -> c.getValue().periodDisplayProperty());
        cPeriod.setMinWidth(165);

        TableColumn<TenancyRecord, String> cRent = new TableColumn<>("Rent");
        cRent.setCellValueFactory(c -> c.getValue().rentDisplayProperty());
        cRent.setMinWidth(95);

        TableColumn<TenancyRecord, String> cStatus = new TableColumn<>("Status");
        cStatus.setCellValueFactory(c -> c.getValue().statusProperty());
        cStatus.setMaxWidth(95);
        cStatus.setCellFactory(col -> createStatusBadgeCell());

        TableColumn<TenancyRecord, Boolean> cArch = new TableColumn<>("Signed Archive");
        cArch.setCellValueFactory(c -> c.getValue().isArchivedProperty());
        cArch.setMinWidth(115);
        cArch.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean archived, boolean empty) {
                super.updateItem(archived, empty);
                if (empty || archived == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(archived ? "Archived ✓" : "Pending Scan");
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    badge.setStyle(archived
                            ? "-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;"
                            : "-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        leaseTable.getColumns().addAll(cNum, cStu, cProp, cType, cPeriod, cRent, cStatus, cArch);

        leaseFiltered = new FilteredList<>(leaseMaster, p -> true);
        leaseTable.setItems(leaseFiltered);

        leaseSearchBy.valueProperty().addListener((o, ov, nv) -> filterTenancy());
        leaseSearchField.textProperty().addListener((o, ov, nv) -> filterTenancy());
        leaseStatusFilter.valueProperty().addListener((o, ov, nv) -> filterTenancy());
        leaseArchiveFilter.valueProperty().addListener((o, ov, nv) -> filterTenancy());

        box.getChildren().addAll(filterBar, actionBar, leaseTable);
        return box;
    }

    private void loadTenancyAgreements() {
        leaseMaster.clear();
        String sql = "SELECT ta.*, " +
                     "s.\"firstName\" AS s_first, s.\"lastName\" AS s_last, s.\"ssn\" AS s_ssn, s.\"phone\" AS s_phone, " +
                     "g.\"firstName\" AS g_first, g.\"lastName\" AS g_last, g.\"phone\" AS g_phone, " +
                     "st.\"firstName\" AS st_first, st.\"lastName\" AS st_last, " +
                     "COALESCE(b_dir.\"buildingName\", b_rm.\"buildingName\") AS bld_name, " +
                     "COALESCE(hu_dir.\"unitNumber\", hu_rm.\"unitNumber\") AS unit_num, " +
                     "r.\"roomNumber\" AS room_num " +
                     "FROM unistay.\"TENANCY_AGREEMENT\" ta " +
                     "JOIN unistay.\"STUDENT\" s ON ta.\"studentId\" = s.\"studentId\" " +
                     "JOIN unistay.\"GUARANTOR\" g ON ta.\"guarantorSsn\" = g.\"ssn\" " +
                     "JOIN unistay.\"STAFF\" st ON ta.\"staffId\" = st.\"staffId\" " +
                     "LEFT JOIN unistay.\"HOUSING_UNIT\" hu_dir ON ta.\"unitId\" = hu_dir.\"unitId\" " +
                     "LEFT JOIN unistay.\"BUILDING\" b_dir ON hu_dir.\"buildingId\" = b_dir.\"buildingId\" " +
                     "LEFT JOIN unistay.\"ROOM\" r ON ta.\"roomId\" = r.\"roomId\" " +
                     "LEFT JOIN unistay.\"HOUSING_UNIT\" hu_rm ON r.\"unitId\" = hu_rm.\"unitId\" " +
                     "LEFT JOIN unistay.\"BUILDING\" b_rm ON hu_rm.\"buildingId\" = b_rm.\"buildingId\" " +
                     "ORDER BY ta.\"leaseId\" DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                leaseMaster.add(new TenancyRecord(
                        rs.getString("leaseId"),
                        rs.getString("leaseNumber"),
                        rs.getDate("signedDate").toLocalDate(),
                        rs.getDate("startDate").toLocalDate(),
                        rs.getDate("endDate").toLocalDate(),
                        rs.getBigDecimal("agreedRentAmount"),
                        rs.getString("currency"),
                        rs.getBigDecimal("securityDepositAmount"),
                        rs.getString("paymentTerms"),
                        rs.getString("status"),
                        rs.getString("contractPdfUrl"),
                        rs.getString("allocationType"),
                        rs.getString("unitId"),
                        rs.getString("roomId"),
                        rs.getString("bld_name"),
                        rs.getString("unit_num"),
                        rs.getString("room_num"),
                        rs.getString("studentId"),
                        rs.getString("s_first") + " " + rs.getString("s_last"),
                        rs.getString("s_ssn"),
                        rs.getString("s_phone"),
                        rs.getString("guarantorSsn"),
                        rs.getString("g_first") + " " + rs.getString("g_last"),
                        rs.getString("g_phone"),
                        rs.getString("staffId"),
                        rs.getString("st_first") + " " + rs.getString("st_last")
                ));
            }
            filterTenancy();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Failed to load tenancy agreements: " + e.getMessage());
        }
    }

    private void filterTenancy() {
        String by = leaseSearchBy.getValue();
        String kw = leaseSearchField.getText() == null ? "" : leaseSearchField.getText().trim().toLowerCase();
        String stFilter = leaseStatusFilter.getValue();
        String arFilter = leaseArchiveFilter.getValue();

        leaseFiltered.setPredicate(l -> {
            boolean mStatus = stFilter == null || stFilter.equals("All Statuses") || l.getStatus().equalsIgnoreCase(stFilter);
            boolean mArch = true;
            if ("Archived Only".equals(arFilter)) mArch = l.isArchived();
            else if ("Pending Scan".equals(arFilter)) mArch = !l.isArchived();

            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Lease Number" -> mKw = l.getLeaseNumber().toLowerCase().contains(kw) || l.getLeaseId().toLowerCase().contains(kw);
                    case "Student Name" -> mKw = l.getStudentName().toLowerCase().contains(kw);
                    case "Student ID" -> mKw = l.getStudentId().toLowerCase().contains(kw);
                    case "Building Name" -> mKw = l.getPropertyDisplay().toLowerCase().contains(kw);
                    case "Guarantor Name" -> mKw = l.getGuarantorName().toLowerCase().contains(kw);
                }
            }
            return mStatus && mArch && mKw;
        });
        leaseCountLabel.setText("Showing " + leaseFiltered.size() + " of " + leaseMaster.size() + " Tenancy Contracts");
    }

    // --- طباعة العقد الرسمي (Print Contract + Signature & Stamp Blocks) ---
    private void handlePrintTenancyContract() {
        TenancyRecord sel = leaseTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a tenancy agreement to preview and print.");
            return;
        }

        VBox printableSheet = new VBox(14);
        printableSheet.setPadding(new Insets(30));
        printableSheet.setPrefWidth(540);
        printableSheet.setStyle("-fx-background-color: white; -fx-border-color: #10223E; -fx-border-width: 2; -fx-font-family: 'Montserrat';");

        Label orgTitle = new Label("UNISTAY - AN-NAJAH STUDENT HOUSING OFFICE");
        orgTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #10223E;");

        Label docTitle = new Label("OFFICIAL STUDENT TENANCY AGREEMENT (" + sel.getLeaseNumber() + ")");
        docTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #B7950B;");

        Separator sepTop = new Separator();

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(18);
        infoGrid.setVgap(8);
        addRow(infoGrid, 0, "Contract ID / Number:", sel.getLeaseId() + " / " + sel.getLeaseNumber());
        addRow(infoGrid, 1, "Signed Date:", sel.getSignedDate().toString());
        addRow(infoGrid, 2, "Tenancy Period:", sel.getStartDate() + "  to  " + sel.getEndDate());
        addRow(infoGrid, 3, "Tenant (Student):", sel.getStudentName() + " (ID: " + sel.getStudentId() + " | SSN: " + sel.getStudentSsn() + ")");
        addRow(infoGrid, 4, "Student Phone:", sel.getStudentPhone());
        addRow(infoGrid, 5, "Financial Guarantor:", sel.getGuarantorName() + " (SSN: " + sel.getGuarantorSsn() + " | Tel: " + sel.getGuarantorPhone() + ")");
        addRow(infoGrid, 6, "Allocated Property:", sel.getPropertyDisplay() + " [" + sel.getAllocationType() + "]");
        addRow(infoGrid, 7, "Agreed Rent:", sel.getAgreedRentAmount() + " " + sel.getCurrency() + " (" + safe(sel.getPaymentTerms()) + ")");
        addRow(infoGrid, 8, "Security Deposit:", sel.getSecurityDepositAmount() + " " + sel.getCurrency());
        addRow(infoGrid, 9, "Issued By Officer:", sel.getStaffName() + " (" + sel.getStaffId() + ")");

        Label termsNote = new Label("Declaration: Both parties agree to abide by all building rules, maintenance policies, and payment schedules registered in UniStay.");
        termsNote.setWrapText(true);
        termsNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #444444; -fx-padding: 8 0 12 0;");

        HBox signaturesBox = new HBox(25);
        signaturesBox.setAlignment(Pos.CENTER);
        signaturesBox.setPadding(new Insets(12, 0, 5, 0));

        VBox sigStudent = createSignatureBox("Student Signature");
        VBox sigGuarantor = createSignatureBox("Guarantor Signature");
        VBox sigStamp = createSignatureBox("Official Office Stamp");

        signaturesBox.getChildren().addAll(sigStudent, sigGuarantor, sigStamp);
        printableSheet.getChildren().addAll(orgTitle, docTitle, sepTop, infoGrid, termsNote, signaturesBox);

        Dialog<ButtonType> previewDialog = new Dialog<>();
        previewDialog.setTitle("Printable Contract Preview - " + sel.getLeaseNumber());
        ButtonType printBtnType = new ButtonType("Send to Printer / Save PDF", ButtonBar.ButtonData.OK_DONE);
        previewDialog.getDialogPane().getButtonTypes().addAll(printBtnType, ButtonType.CLOSE);
        previewDialog.getDialogPane().setContent(printableSheet);

        Optional<ButtonType> choice = previewDialog.showAndWait();
        if (choice.isPresent() && choice.get() == printBtnType) {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(this.getScene().getWindow())) {
                boolean success = job.printPage(printableSheet);
                if (success) {
                    job.endJob();
                    showAlert(Alert.AlertType.INFORMATION, "Printed",
                            "Contract sent to printer! After signing & stamping, use 'Archive Signed Copy' to attach the scanned file.");
                }
            }
        }
    }

    private VBox createSignatureBox(String title) {
        VBox box = new VBox(28);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPrefSize(155, 80);
        box.setPadding(new Insets(8));
        box.setStyle("-fx-border-color: #95A5A6; -fx-border-style: dashed; -fx-border-radius: 6;");
        Label lbl = new Label(title);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        Label line = new Label("___________________");
        line.setStyle("-fx-text-fill: #7F8C8D;");
        box.getChildren().addAll(lbl, line);
        return box;
    }

    // --- أرشفة النسخة الموقعة والمختومة (Digital Archive Upload) ---
    private void handleArchiveTenancyScan() {
        TenancyRecord sel = leaseTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a tenancy agreement to attach its signed scan.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Signed & Stamped Contract File (" + sel.getLeaseNumber() + ")");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PDF & Scanned Images", "*.pdf", "*.png", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );

        File chosenFile = chooser.showOpenDialog(this.getScene().getWindow());
        if (chosenFile != null) {
            try {
                Path archiveDir = Paths.get("archived_contracts", "tenancy");
                Files.createDirectories(archiveDir);
                String ext = "";
                int dotIdx = chosenFile.getName().lastIndexOf('.');
                if (dotIdx > 0) ext = chosenFile.getName().substring(dotIdx);

                Path targetPath = archiveDir.resolve(sel.getLeaseNumber() + "_SIGNED" + ext);
                Files.copy(chosenFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

                String storedPath = targetPath.toString().replace("\\", "/");
                String sql = "UPDATE unistay.\"TENANCY_AGREEMENT\" SET \"contractPdfUrl\" = ? WHERE \"leaseId\" = ?";
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement pst = conn.prepareStatement(sql)) {
                    pst.setString(1, storedPath);
                    pst.setString(2, sel.getLeaseId());
                    pst.executeUpdate();
                }

                loadTenancyAgreements();
                showAlert(Alert.AlertType.INFORMATION, "Archived Successfully",
                        "Signed contract archived to:\n" + storedPath);
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Archive Error", "Failed to archive file: " + ex.getMessage());
            }
        }
    }

    private void handleOpenTenancyScan() {
        TenancyRecord sel = leaseTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a tenancy agreement first.");
            return;
        }
        openArchivedDocument(sel.getContractPdfUrl(), sel.getLeaseNumber());
    }

    private void openArchivedDocument(String urlOrPath, String docTitle) {
        if (urlOrPath == null || urlOrPath.trim().isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Not Archived Yet",
                    "No scanned copy is attached to " + docTitle + " yet. Click 'Archive Signed Copy' after scanning.");
            return;
        }
        File f = new File(urlOrPath);
        if (f.exists() && Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(f);
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Open File", ex.getMessage());
            }
        } else {
            showAlert(Alert.AlertType.INFORMATION, "Archive Reference",
                    "Stored Archive Path in Database:\n" + urlOrPath + "\n\n(Note: Sample seed URLs are placeholders; attach a real local PDF/image via 'Archive Signed Copy' to open directly.)");
        }
    }

    // --- إنشاء وتعديل عقد الإيجار (مع تفعيل الـ Trigger وتحديث حالة التوفر) ---
    private void openTenancyDialog(TenancyRecord existing, RequestRecord fromRequest) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Tenancy Agreement - " + existing.getLeaseNumber() : "Create New Tenancy Agreement");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genId = isEdit ? existing.getLeaseId() : generateNextId("unistay.\"TENANCY_AGREEMENT\"", "leaseId", "LSE-", 3, 900);
        String genNum = isEdit ? existing.getLeaseNumber() : generateNextLeaseNumber();

        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        TextField txtNum = new TextField(genNum);
        txtNum.setEditable(false);
        txtNum.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbStudent = new ComboBox<>();
        loadStudentsCombo(cmbStudent);
        if (isEdit) selectComboByPrefix(cmbStudent, existing.getStudentId());
        else if (fromRequest != null) selectComboByPrefix(cmbStudent, fromRequest.getStudentId());

        ComboBox<String> cmbGuarantor = new ComboBox<>();
        loadGuarantorsCombo(cmbGuarantor);
        if (isEdit) selectComboByPrefix(cmbGuarantor, existing.getGuarantorSsn());

        cmbStudent.valueProperty().addListener((o, ov, nv) -> {
            if (nv != null && nv.contains(" - ")) {
                String stuId = nv.split(" - ")[0].trim();
                String gSsn = fetchStudentGuarantorSsn(stuId);
                if (gSsn != null) selectComboByPrefix(cmbGuarantor, gSsn);
            }
        });
        if (!isEdit && cmbStudent.getValue() != null) {
            String initStu = cmbStudent.getValue().split(" - ")[0].trim();
            String gSsn = fetchStudentGuarantorSsn(initStu);
            if (gSsn != null) selectComboByPrefix(cmbGuarantor, gSsn);
        }

        ComboBox<String> cmbAllocType = new ComboBox<>(FXCollections.observableArrayList("PLACE", "ROOM", "UNIT"));
        cmbAllocType.setValue(isEdit ? existing.getAllocationType() : (fromRequest != null && fromRequest.getPreferredRentalBasis() != null ? fromRequest.getPreferredRentalBasis() : "PLACE"));

        ComboBox<String> cmbUnit = new ComboBox<>();
        loadAvailableUnitsCombo(cmbUnit, isEdit ? existing.getUnitId() : null);

        ComboBox<String> cmbRoom = new ComboBox<>();
        loadAvailableRoomsCombo(cmbRoom, isEdit ? existing.getRoomId() : null);

        if (isEdit) {
            if (existing.getUnitId() != null) selectComboByPrefix(cmbUnit, existing.getUnitId());
            if (existing.getRoomId() != null) selectComboByPrefix(cmbRoom, existing.getRoomId());
        }

        Runnable toggleTargetField = () -> {
            boolean isWholeUnit = "UNIT".equals(cmbAllocType.getValue());
            cmbUnit.setDisable(!isWholeUnit);
            cmbRoom.setDisable(isWholeUnit);
        };
        toggleTargetField.run();
        cmbAllocType.valueProperty().addListener((o, ov, nv) -> toggleTargetField.run());

        DatePicker dpSigned = new DatePicker(isEdit ? existing.getSignedDate() : LocalDate.now());
        DatePicker dpStart = new DatePicker(isEdit ? existing.getStartDate() : (fromRequest != null ? fromRequest.getMoveInDate() : LocalDate.now()));
        DatePicker dpEnd = new DatePicker(isEdit ? existing.getEndDate() : (fromRequest != null && fromRequest.getMoveOutDate() != null ? fromRequest.getMoveOutDate() : LocalDate.now().plusMonths(10)));

        TextField txtRent = new TextField(isEdit ? existing.getAgreedRentAmount().toPlainString() : "300.00");
        ComboBox<String> cmbCurr = new ComboBox<>(FXCollections.observableArrayList("ILS", "JOD", "USD"));
        cmbCurr.setValue(isEdit ? existing.getCurrency() : (fromRequest != null ? fromRequest.getCurrency() : "ILS"));

        TextField txtDeposit = new TextField(isEdit ? existing.getSecurityDepositAmount().toPlainString() : "300.00");
        TextField txtTerms = new TextField(isEdit ? raw(existing.getPaymentTerms()) : "Monthly Cash");

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList("ACTIVE", "COMPLETED", "CANCELLED"));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "ACTIVE");

        ComboBox<String> cmbStaff = new ComboBox<>();
        loadStaffCombo(cmbStaff);
        if (isEdit) selectComboByPrefix(cmbStaff, existing.getStaffId());

        grid.addRow(0, new Label("Lease ID (Auto):"), txtId, new Label("Lease Number (Auto):"), txtNum);
        grid.addRow(1, new Label("Student *:"), cmbStudent, new Label("Guarantor *:"), cmbGuarantor);
        grid.addRow(2, new Label("Allocation Basis *:"), cmbAllocType, new Label("Status *:"), cmbStatus);
        grid.addRow(3, new Label("Target Unit (if UNIT):"), cmbUnit, new Label("Target Room (if ROOM/PLACE):"), cmbRoom);
        grid.addRow(4, new Label("Signed Date *:"), dpSigned, new Label("Start Date *:"), dpStart);
        grid.addRow(5, new Label("End Date *:"), dpEnd, new Label("Payment Terms:"), txtTerms);
        grid.addRow(6, new Label("Agreed Rent *:"), txtRent, new Label("Currency *:"), cmbCurr);
        grid.addRow(7, new Label("Security Deposit *:"), txtDeposit, new Label("Issuing Officer *:"), cmbStaff);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbStudent.getValue() == null || cmbGuarantor.getValue() == null || cmbStaff.getValue() == null
                    || dpSigned.getValue() == null || dpStart.getValue() == null || dpEnd.getValue() == null) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill all required contract fields.");
                return;
            }
            if (!dpEnd.getValue().isAfter(dpStart.getValue())) {
                showAlert(Alert.AlertType.WARNING, "Invalid Dates", "End Date must be strictly after Start Date.");
                return;
            }

            boolean isWholeUnit = "UNIT".equals(cmbAllocType.getValue());
            String unitId = isWholeUnit && cmbUnit.getValue() != null ? cmbUnit.getValue().split(" - ")[0].trim() : null;
            String roomId = !isWholeUnit && cmbRoom.getValue() != null ? cmbRoom.getValue().split(" - ")[0].trim() : null;

            if ((isWholeUnit && unitId == null) || (!isWholeUnit && roomId == null)) {
                showAlert(Alert.AlertType.WARNING, "Missing Property",
                        isWholeUnit ? "Please select a Housing Unit for UNIT allocation." : "Please select a Room for ROOM/PLACE allocation.");
                return;
            }

            BigDecimal rentVal, depVal;
            try {
                rentVal = new BigDecimal(txtRent.getText().trim());
                depVal = new BigDecimal(txtDeposit.getText().trim());
                if (rentVal.compareTo(BigDecimal.ZERO) <= 0 || depVal.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Amounts", "Rent must be positive and Deposit must be >= 0.");
                return;
            }

            String stuId = cmbStudent.getValue().split(" - ")[0].trim();
            String gSsn = cmbGuarantor.getValue().split(" - ")[0].trim();
            String stfId = cmbStaff.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    if (!isEdit) {
                        String sql = "INSERT INTO unistay.\"TENANCY_AGREEMENT\" " +
                                "(\"leaseId\", \"leaseNumber\", \"signedDate\", \"startDate\", \"endDate\", \"agreedRentAmount\", " +
                                "\"currency\", \"securityDepositAmount\", \"paymentTerms\", \"status\", \"allocationType\", " +
                                "\"unitId\", \"roomId\", \"studentId\", \"guarantorSsn\", \"staffId\") " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::unistay.\"allocationType\", ?, ?, ?, ?, ?)";
                        try (PreparedStatement pst = conn.prepareStatement(sql)) {
                            pst.setString(1, genId);
                            pst.setString(2, genNum);
                            pst.setDate(3, Date.valueOf(dpSigned.getValue()));
                            pst.setDate(4, Date.valueOf(dpStart.getValue()));
                            pst.setDate(5, Date.valueOf(dpEnd.getValue()));
                            pst.setBigDecimal(6, rentVal);
                            pst.setString(7, cmbCurr.getValue());
                            pst.setBigDecimal(8, depVal);
                            pst.setString(9, emptyToNull(txtTerms.getText()));
                            pst.setString(10, cmbStatus.getValue());
                            pst.setString(11, cmbAllocType.getValue());
                            pst.setString(12, unitId);
                            pst.setString(13, roomId);
                            pst.setString(14, stuId);
                            pst.setString(15, gSsn);
                            pst.setString(16, stfId);
                            pst.executeUpdate();
                        }

                        if ("ACTIVE".equalsIgnoreCase(cmbStatus.getValue())) {
                            try (PreparedStatement pstStu = conn.prepareStatement("UPDATE unistay.\"STUDENT\" SET \"status\"='REGISTERED' WHERE \"studentId\"=?")) {
                                pstStu.setString(1, stuId);
                                pstStu.executeUpdate();
                            }
                            if (unitId != null) {
                                try (PreparedStatement pstU = conn.prepareStatement("UPDATE unistay.\"HOUSING_UNIT\" SET \"isAvailable\"=FALSE, \"readinessStatus\"='RENTED' WHERE \"unitId\"=?")) {
                                    pstU.setString(1, unitId);
                                    pstU.executeUpdate();
                                }
                            }
                            if (roomId != null) {
                                String syncRoomSql = "UPDATE unistay.\"ROOM\" SET " +
                                        "\"isAvailable\" = (\"currentOccupants\" < \"approvedCapacity\"), " +
                                        "\"readinessStatus\" = CASE WHEN \"currentOccupants\" >= \"approvedCapacity\" THEN 'RENTED' ELSE 'READY' END " +
                                        "WHERE \"roomId\" = ?";
                                try (PreparedStatement pstR = conn.prepareStatement(syncRoomSql)) {
                                    pstR.setString(1, roomId);
                                    pstR.executeUpdate();
                                }
                            }
                        }

                        if (fromRequest != null) {
                            try (PreparedStatement pstReq = conn.prepareStatement("UPDATE unistay.\"HOUSING_REQUEST\" SET \"status\"='FULFILLED' WHERE \"requestId\"=?")) {
                                pstReq.setString(1, fromRequest.getRequestId());
                                pstReq.executeUpdate();
                            }
                        }
                    } else {
                        String sql = "UPDATE unistay.\"TENANCY_AGREEMENT\" SET " +
                                "\"signedDate\"=?, \"startDate\"=?, \"endDate\"=?, \"agreedRentAmount\"=?, \"currency\"=?, " +
                                "\"securityDepositAmount\"=?, \"paymentTerms\"=?, \"status\"=?, \"allocationType\"=?::unistay.\"allocationType\", " +
                                "\"unitId\"=?, \"roomId\"=?, \"studentId\"=?, \"guarantorSsn\"=?, \"staffId\"=? WHERE \"leaseId\"=?";
                        try (PreparedStatement pst = conn.prepareStatement(sql)) {
                            pst.setDate(1, Date.valueOf(dpSigned.getValue()));
                            pst.setDate(2, Date.valueOf(dpStart.getValue()));
                            pst.setDate(3, Date.valueOf(dpEnd.getValue()));
                            pst.setBigDecimal(4, rentVal);
                            pst.setString(5, cmbCurr.getValue());
                            pst.setBigDecimal(6, depVal);
                            pst.setString(7, emptyToNull(txtTerms.getText()));
                            pst.setString(8, cmbStatus.getValue());
                            pst.setString(9, cmbAllocType.getValue());
                            pst.setString(10, unitId);
                            pst.setString(11, roomId);
                            pst.setString(12, stuId);
                            pst.setString(13, gSsn);
                            pst.setString(14, stfId);
                            pst.setString(15, existing.getLeaseId());
                            pst.executeUpdate();
                        }
                    }

                    conn.commit();
                    refreshAllData();
                } catch (SQLException inner) {
                    conn.rollback();
                    throw inner;
                }
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteTenancyAgreement() {
        TenancyRecord sel = leaseTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a contract to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Tenancy Agreement " + sel.getLeaseNumber() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"TENANCY_AGREEMENT\" WHERE \"leaseId\"=?")) {
                pst.setString(1, sel.getLeaseId());
                pst.executeUpdate();
                refreshAllData();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Contract", "This lease has linked payment transactions.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الثاني: طلبات السكن + المطابقة الذكية (HOUSING_REQUEST)
    // =========================================================================
    private VBox buildRequestsTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        reqSearchBy = new ComboBox<>(FXCollections.observableArrayList("Student Name", "Request ID", "Preferred Campus", "Preferred Area"));
        reqSearchBy.setValue("Student Name");
        styleCombo(reqSearchBy, true);

        reqSearchField = new TextField();
        reqSearchField.setPromptText("Search housing requests...");
        reqSearchField.setPrefWidth(210);
        styleTextField(reqSearchField);

        reqStatusFilter = new ComboBox<>(FXCollections.observableArrayList("All Statuses", "SEARCHING", "FULFILLED", "CANCELLED"));
        reqStatusFilter.setValue("All Statuses");
        styleCombo(reqStatusFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            reqSearchBy.setValue("Student Name");
            reqSearchField.clear();
            reqStatusFilter.setValue("All Statuses");
        });

        filterBar.getChildren().addAll(reqSearchBy, reqSearchField, reqStatusFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        reqCountLabel = new Label("Showing 0 Requests");
        reqCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ New Request", NAVY_BLUE, "white");
        Button btnMatch = createBtn("Smart Match & Assign", "#16A085", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openRequestDialog(null));
        btnMatch.setOnAction(e -> handleSmartMatchRequest());
        btnEdit.setOnAction(e -> {
            RequestRecord sel = reqTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a request to edit."); return; }
            openRequestDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteRequest());

        actionBar.getChildren().addAll(reqCountLabel, spacer, btnAdd, btnMatch, btnEdit, btnDelete);

        reqTable = new TableView<>();
        reqTable.setPrefHeight(430);
        reqTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<RequestRecord, String> cId = new TableColumn<>("Req ID");
        cId.setCellValueFactory(c -> c.getValue().requestIdProperty());
        cId.setMaxWidth(95);

        TableColumn<RequestRecord, String> cStu = new TableColumn<>("Student");
        cStu.setCellValueFactory(c -> c.getValue().studentNameProperty());

        TableColumn<RequestRecord, String> cCamp = new TableColumn<>("Campus / Area");
        cCamp.setCellValueFactory(c -> c.getValue().locationPrefProperty());

        TableColumn<RequestRecord, String> cBasis = new TableColumn<>("Basis / Type");
        cBasis.setCellValueFactory(c -> c.getValue().typePrefProperty());

        TableColumn<RequestRecord, String> cBud = new TableColumn<>("Max Budget");
        cBud.setCellValueFactory(c -> c.getValue().budgetDisplayProperty());

        TableColumn<RequestRecord, String> cMove = new TableColumn<>("Move-In");
        cMove.setCellValueFactory(c -> c.getValue().moveInDisplayProperty());
        cMove.setMaxWidth(105);

        TableColumn<RequestRecord, String> cStat = new TableColumn<>("Status");
        cStat.setCellValueFactory(c -> c.getValue().statusProperty());
        cStat.setMaxWidth(105);
        cStat.setCellFactory(col -> createStatusBadgeCell());

        reqTable.getColumns().addAll(cId, cStu, cCamp, cBasis, cBud, cMove, cStat);

        reqFiltered = new FilteredList<>(reqMaster, p -> true);
        reqTable.setItems(reqFiltered);

        reqSearchBy.valueProperty().addListener((o, ov, nv) -> filterRequests());
        reqSearchField.textProperty().addListener((o, ov, nv) -> filterRequests());
        reqStatusFilter.valueProperty().addListener((o, ov, nv) -> filterRequests());

        box.getChildren().addAll(filterBar, actionBar, reqTable);
        return box;
    }

    private void loadHousingRequests() {
        reqMaster.clear();
        String sql = "SELECT hr.*, s.\"firstName\", s.\"lastName\", s.\"gender\"::text AS s_gender " +
                     "FROM unistay.\"HOUSING_REQUEST\" hr " +
                     "JOIN unistay.\"STUDENT\" s ON hr.\"studentId\" = s.\"studentId\" " +
                     "ORDER BY hr.\"requestId\" DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Date moveOut = rs.getDate("moveOutDate");
                reqMaster.add(new RequestRecord(
                        rs.getString("requestId"),
                        rs.getString("preferredCampus"),
                        rs.getString("preferredArea"),
                        (Integer) rs.getObject("maxWalkMinutes"),
                        rs.getString("preferredRentalBasis"),
                        rs.getString("preferredRoomType"),
                        rs.getBigDecimal("maxBudget"),
                        rs.getString("currency"),
                        rs.getString("paymentPeriod"),
                        (Boolean) rs.getObject("requiresElevator"),
                        (Boolean) rs.getObject("requiresParking"),
                        (Boolean) rs.getObject("allowsSmoking"),
                        (Boolean) rs.getObject("allowsPets"),
                        rs.getString("preferredRoommateMajor"),
                        rs.getDate("moveInDate").toLocalDate(),
                        moveOut != null ? moveOut.toLocalDate() : null,
                        rs.getString("notes"),
                        rs.getString("status"),
                        rs.getString("studentId"),
                        rs.getString("firstName") + " " + rs.getString("lastName"),
                        rs.getString("s_gender")
                ));
            }
            filterRequests();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading housing requests: " + e.getMessage());
        }
    }

    private void filterRequests() {
        String by = reqSearchBy.getValue();
        String kw = reqSearchField.getText() == null ? "" : reqSearchField.getText().trim().toLowerCase();
        String st = reqStatusFilter.getValue();

        reqFiltered.setPredicate(r -> {
            boolean mSt = st == null || st.equals("All Statuses") || r.getStatus().equalsIgnoreCase(st);
            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Student Name" -> mKw = r.getStudentName().toLowerCase().contains(kw);
                    case "Request ID" -> mKw = r.getRequestId().toLowerCase().contains(kw);
                    case "Preferred Campus" -> mKw = safe(r.getPreferredCampus()).toLowerCase().contains(kw);
                    case "Preferred Area" -> mKw = safe(r.getPreferredArea()).toLowerCase().contains(kw);
                }
            }
            return mSt && mKw;
        });
        reqCountLabel.setText("Showing " + reqFiltered.size() + " of " + reqMaster.size() + " Housing Requests");
    }

    private void handleSmartMatchRequest() {
        RequestRecord sel = reqTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a student's housing request first.");
            return;
        }

        String genderCategory = "M".equalsIgnoreCase(sel.getStudentGender()) ? "Male" : "Female";
        StringBuilder info = new StringBuilder();
        info.append("Student: ").append(sel.getStudentName()).append(" (").append(genderCategory).append(")\n");
        info.append("Preferences: ").append(safe(sel.getPreferredCampus())).append(" | Max Budget: ")
            .append(sel.getMaxBudget()).append(" ").append(sel.getCurrency()).append("\n\n");
        info.append("Matching Available Units in Database:\n--------------------------------------------------\n");

        String sql = "SELECT hu.\"unitId\", hu.\"unitNumber\", hu.\"rentAmount\", hu.\"currency\", b.\"buildingName\", b.\"area\", b.\"walkMinutesToCampus\" " +
                     "FROM unistay.\"HOUSING_UNIT\" hu " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "WHERE hu.\"isAvailable\" = TRUE AND b.\"studentCategory\" = ? " +
                     "ORDER BY hu.\"rentAmount\" ASC";

        int matchCount = 0;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, genderCategory);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                matchCount++;
                info.append(String.format("• %s - Unit %s (%s) | Rent: %s %s | %d min walk\n",
                        rs.getString("buildingName"), rs.getString("unitNumber"), rs.getString("area"),
                        rs.getBigDecimal("rentAmount"), rs.getString("currency"), rs.getInt("walkMinutesToCampus")));
            }
        } catch (Exception e) {
            info.append("Error querying matches: ").append(e.getMessage());
        }

        if (matchCount == 0) {
            info.append("No exact available units found for ").append(genderCategory).append(" category right now.");
        }

        Alert matchAlert = new Alert(Alert.AlertType.CONFIRMATION);
        matchAlert.setTitle("Smart Accommodation Matcher - " + sel.getRequestId());
        matchAlert.setHeaderText("Found " + matchCount + " Available Property Option(s)");
        matchAlert.setContentText(info.toString() + "\nProceed to create a Tenancy Agreement for this student?");
        ButtonType proceedBtn = new ButtonType("Create Lease Now", ButtonBar.ButtonData.OK_DONE);
        matchAlert.getButtonTypes().setAll(proceedBtn, ButtonType.CANCEL);

        if (matchAlert.showAndWait().orElse(ButtonType.CANCEL) == proceedBtn) {
            openTenancyDialog(null, sel);
        }
    }

    private void openRequestDialog(RequestRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Housing Request - " + existing.getRequestId() : "New Student Housing Request");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genId = isEdit ? existing.getRequestId() : generateNextId("unistay.\"HOUSING_REQUEST\"", "requestId", "REQ-", 3, 800);
        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbStudent = new ComboBox<>();
        loadStudentsCombo(cmbStudent);
        if (isEdit) selectComboByPrefix(cmbStudent, existing.getStudentId());

        ComboBox<String> cmbCampus = new ComboBox<>(FXCollections.observableArrayList("New Campus", "Old Campus"));
        cmbCampus.setValue(isEdit && existing.getPreferredCampus() != null ? existing.getPreferredCampus() : "New Campus");

        TextField txtArea = new TextField(isEdit ? raw(existing.getPreferredArea()) : "");
        TextField txtWalk = new TextField(isEdit && existing.getMaxWalkMinutes() != null ? existing.getMaxWalkMinutes().toString() : "10");

        ComboBox<String> cmbBasis = new ComboBox<>(FXCollections.observableArrayList("PLACE", "ROOM", "UNIT"));
        cmbBasis.setValue(isEdit && existing.getPreferredRentalBasis() != null ? existing.getPreferredRentalBasis() : "PLACE");

        ComboBox<String> cmbRoomType = new ComboBox<>(FXCollections.observableArrayList("Shared", "Single", "Studio"));
        cmbRoomType.setValue(isEdit && existing.getPreferredRoomType() != null ? existing.getPreferredRoomType() : "Shared");

        TextField txtBudget = new TextField(isEdit ? existing.getMaxBudget().toPlainString() : "350.00");
        ComboBox<String> cmbCurr = new ComboBox<>(FXCollections.observableArrayList("ILS", "JOD", "USD"));
        cmbCurr.setValue(isEdit ? existing.getCurrency() : "ILS");

        ComboBox<String> cmbPeriod = new ComboBox<>(FXCollections.observableArrayList("Monthly", "Semester", "Annual"));
        cmbPeriod.setValue(isEdit ? existing.getPaymentPeriod() : "Monthly");

        DatePicker dpMoveIn = new DatePicker(isEdit ? existing.getMoveInDate() : LocalDate.now().plusDays(7));
        DatePicker dpMoveOut = new DatePicker(isEdit && existing.getMoveOutDate() != null ? existing.getMoveOutDate() : LocalDate.now().plusMonths(10));

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList("SEARCHING", "FULFILLED", "CANCELLED"));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "SEARCHING");

        CheckBox chkElev = new CheckBox("Requires Elevator");
        chkElev.setSelected(isEdit && Boolean.TRUE.equals(existing.getRequiresElevator()));
        CheckBox chkPark = new CheckBox("Requires Parking");
        chkPark.setSelected(isEdit && Boolean.TRUE.equals(existing.getRequiresParking()));
        CheckBox chkSmoke = new CheckBox("Allows Smoking");
        chkSmoke.setSelected(isEdit && Boolean.TRUE.equals(existing.getAllowsSmoking()));
        CheckBox chkPets = new CheckBox("Allows Pets");
        chkPets.setSelected(isEdit && Boolean.TRUE.equals(existing.getAllowsPets()));

        TextField txtMajorPref = new TextField(isEdit ? raw(existing.getPreferredRoommateMajor()) : "");
        TextField txtNotes = new TextField(isEdit ? raw(existing.getNotes()) : "");

        grid.addRow(0, new Label("Request ID (Auto):"), txtId, new Label("Student *:"), cmbStudent);
        grid.addRow(1, new Label("Preferred Campus:"), cmbCampus, new Label("Preferred Area:"), txtArea);
        grid.addRow(2, new Label("Rental Basis:"), cmbBasis, new Label("Room Type:"), cmbRoomType);
        grid.addRow(3, new Label("Max Budget *:"), txtBudget, new Label("Currency *:"), cmbCurr);
        grid.addRow(4, new Label("Payment Period *:"), cmbPeriod, new Label("Max Walk (min):"), txtWalk);
        grid.addRow(5, new Label("Move-In Date *:"), dpMoveIn, new Label("Move-Out Date:"), dpMoveOut);
        grid.addRow(6, new Label("Roommate Major:"), txtMajorPref, new Label("Status *:"), cmbStatus);
        grid.addRow(7, new Label("Notes:"), txtNotes, chkElev, chkPark);
        grid.addRow(8, chkSmoke, chkPets);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbStudent.getValue() == null || dpMoveIn.getValue() == null || txtBudget.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill Student, Max Budget, and Move-In Date.");
                return;
            }
            if (dpMoveOut.getValue() != null && !dpMoveOut.getValue().isAfter(dpMoveIn.getValue())) {
                showAlert(Alert.AlertType.WARNING, "Invalid Dates", "Move-Out Date must be after Move-In Date.");
                return;
            }
            BigDecimal budVal;
            Integer walkVal = null;
            try {
                budVal = new BigDecimal(txtBudget.getText().trim());
                if (!txtWalk.getText().trim().isEmpty()) walkVal = Integer.parseInt(txtWalk.getText().trim());
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Numbers", "Budget and Walk Minutes must be valid numbers.");
                return;
            }

            String stuId = cmbStudent.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"HOUSING_REQUEST\" " +
                            "(\"requestId\", \"preferredCampus\", \"preferredArea\", \"maxWalkMinutes\", \"preferredRentalBasis\", " +
                            "\"preferredRoomType\", \"maxBudget\", \"currency\", \"paymentPeriod\", \"requiresElevator\", " +
                            "\"requiresParking\", \"allowsSmoking\", \"allowsPets\", \"preferredRoommateMajor\", \"moveInDate\", " +
                            "\"moveOutDate\", \"notes\", \"status\", \"studentId\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, cmbCampus.getValue());
                        pst.setString(3, emptyToNull(txtArea.getText()));
                        pst.setObject(4, walkVal);
                        pst.setString(5, cmbBasis.getValue());
                        pst.setString(6, cmbRoomType.getValue());
                        pst.setBigDecimal(7, budVal);
                        pst.setString(8, cmbCurr.getValue());
                        pst.setString(9, cmbPeriod.getValue());
                        pst.setBoolean(10, chkElev.isSelected());
                        pst.setBoolean(11, chkPark.isSelected());
                        pst.setBoolean(12, chkSmoke.isSelected());
                        pst.setBoolean(13, chkPets.isSelected());
                        pst.setString(14, emptyToNull(txtMajorPref.getText()));
                        pst.setDate(15, Date.valueOf(dpMoveIn.getValue()));
                        pst.setDate(16, dpMoveOut.getValue() != null ? Date.valueOf(dpMoveOut.getValue()) : null);
                        pst.setString(17, emptyToNull(txtNotes.getText()));
                        pst.setString(18, cmbStatus.getValue());
                        pst.setString(19, stuId);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"HOUSING_REQUEST\" SET " +
                            "\"preferredCampus\"=?, \"preferredArea\"=?, \"maxWalkMinutes\"=?, \"preferredRentalBasis\"=?, " +
                            "\"preferredRoomType\"=?, \"maxBudget\"=?, \"currency\"=?, \"paymentPeriod\"=?, \"requiresElevator\"=?, " +
                            "\"requiresParking\"=?, \"allowsSmoking\"=?, \"allowsPets\"=?, \"preferredRoommateMajor\"=?, \"moveInDate\"=?, " +
                            "\"moveOutDate\"=?, \"notes\"=?, \"status\"=?, \"studentId\"=? WHERE \"requestId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, cmbCampus.getValue());
                        pst.setString(2, emptyToNull(txtArea.getText()));
                        pst.setObject(3, walkVal);
                        pst.setString(4, cmbBasis.getValue());
                        pst.setString(5, cmbRoomType.getValue());
                        pst.setBigDecimal(6, budVal);
                        pst.setString(7, cmbCurr.getValue());
                        pst.setString(8, cmbPeriod.getValue());
                        pst.setBoolean(9, chkElev.isSelected());
                        pst.setBoolean(10, chkPark.isSelected());
                        pst.setBoolean(11, chkSmoke.isSelected());
                        pst.setBoolean(12, chkPets.isSelected());
                        pst.setString(13, emptyToNull(txtMajorPref.getText()));
                        pst.setDate(14, Date.valueOf(dpMoveIn.getValue()));
                        pst.setDate(15, dpMoveOut.getValue() != null ? Date.valueOf(dpMoveOut.getValue()) : null);
                        pst.setString(16, emptyToNull(txtNotes.getText()));
                        pst.setString(17, cmbStatus.getValue());
                        pst.setString(18, stuId);
                        pst.setString(19, existing.getRequestId());
                        pst.executeUpdate();
                    }
                }
                loadHousingRequests();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteRequest() {
        RequestRecord sel = reqTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a request to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Request " + sel.getRequestId() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"HOUSING_REQUEST\" WHERE \"requestId\"=?")) {
                pst.setString(1, sel.getRequestId());
                pst.executeUpdate();
                loadHousingRequests();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الثالث: عقود الإدارة مع الملاك (MANAGEMENT_AGREEMENT) + الأرشفة
    // =========================================================================
    private VBox buildManagementTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        mgtSearchBy = new ComboBox<>(FXCollections.observableArrayList("Agreement Number", "Owner Name", "Owner SSN", "Payout Terms"));
        mgtSearchBy.setValue("Agreement Number");
        styleCombo(mgtSearchBy, true);

        mgtSearchField = new TextField();
        mgtSearchField.setPromptText("Search management agreements...");
        mgtSearchField.setPrefWidth(220);
        styleTextField(mgtSearchField);

        mgtStatusFilter = new ComboBox<>(FXCollections.observableArrayList("All Statuses", "ACTIVE", "EXPIRED", "TERMINATED"));
        mgtStatusFilter.setValue("All Statuses");
        styleCombo(mgtStatusFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            mgtSearchBy.setValue("Agreement Number");
            mgtSearchField.clear();
            mgtStatusFilter.setValue("All Statuses");
        });

        filterBar.getChildren().addAll(mgtSearchBy, mgtSearchField, mgtStatusFilter, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        mgtCountLabel = new Label("Showing 0 Agreements");
        mgtCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ New Agreement", NAVY_BLUE, "white");
        Button btnArchive = createBtn("Archive Signed Copy", "#16A085", "white");
        Button btnOpenFile = createBtn("Open Scan", "#2980B9", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openManagementDialog(null));
        btnArchive.setOnAction(e -> handleArchiveMgtScan());
        btnOpenFile.setOnAction(e -> {
            ManagementRecord sel = mgtTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an agreement first."); return; }
            openArchivedDocument(sel.getContractPdfUrl(), sel.getAgreementNumber());
        });
        btnEdit.setOnAction(e -> {
            ManagementRecord sel = mgtTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an agreement to edit."); return; }
            openManagementDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteManagementAgreement());

        actionBar.getChildren().addAll(mgtCountLabel, spacer, btnAdd, btnArchive, btnOpenFile, btnEdit, btnDelete);

        mgtTable = new TableView<>();
        mgtTable.setPrefHeight(430);
        mgtTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<ManagementRecord, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(c -> c.getValue().agreementIdProperty());
        cId.setMaxWidth(95);

        TableColumn<ManagementRecord, String> cNum = new TableColumn<>("Agreement #");
        cNum.setCellValueFactory(c -> c.getValue().agreementNumberProperty());

        TableColumn<ManagementRecord, String> cOwner = new TableColumn<>("Property Owner");
        cOwner.setCellValueFactory(c -> c.getValue().ownerNameProperty());

        TableColumn<ManagementRecord, String> cPeriod = new TableColumn<>("Contract Period");
        cPeriod.setCellValueFactory(c -> c.getValue().periodDisplayProperty());

        TableColumn<ManagementRecord, String> cComm = new TableColumn<>("Commission");
        cComm.setCellValueFactory(c -> c.getValue().commissionDisplayProperty());
        cComm.setMaxWidth(95);

        TableColumn<ManagementRecord, String> cPay = new TableColumn<>("Payout Terms");
        cPay.setCellValueFactory(c -> c.getValue().payoutTermsProperty());

        TableColumn<ManagementRecord, String> cStat = new TableColumn<>("Status");
        cStat.setCellValueFactory(c -> c.getValue().statusProperty());
        cStat.setMaxWidth(95);
        cStat.setCellFactory(col -> createStatusBadgeCell());

        TableColumn<ManagementRecord, Boolean> cArch = new TableColumn<>("Archive");
        cArch.setCellValueFactory(c -> c.getValue().isArchivedProperty());
        cArch.setMaxWidth(110);
        cArch.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean archived, boolean empty) {
                super.updateItem(archived, empty);
                if (empty || archived == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(archived ? "Archived ✓" : "Pending");
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    badge.setStyle(archived
                            ? "-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;"
                            : "-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        mgtTable.getColumns().addAll(cId, cNum, cOwner, cPeriod, cComm, cPay, cStat, cArch);

        mgtFiltered = new FilteredList<>(mgtMaster, p -> true);
        mgtTable.setItems(mgtFiltered);

        mgtSearchBy.valueProperty().addListener((o, ov, nv) -> filterManagement());
        mgtSearchField.textProperty().addListener((o, ov, nv) -> filterManagement());
        mgtStatusFilter.valueProperty().addListener((o, ov, nv) -> filterManagement());

        box.getChildren().addAll(filterBar, actionBar, mgtTable);
        return box;
    }

    private void loadManagementAgreements() {
        mgtMaster.clear();
        String sql = "SELECT ma.*, o.\"firstName\", o.\"lastName\" " +
                     "FROM unistay.\"MANAGEMENT_AGREEMENT\" ma " +
                     "JOIN unistay.\"OWNER\" o ON ma.\"ownerSsn\" = o.\"ssn\" " +
                     "ORDER BY ma.\"agreementId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                mgtMaster.add(new ManagementRecord(
                        rs.getString("agreementId"),
                        rs.getString("agreementNumber"),
                        rs.getDate("startDate").toLocalDate(),
                        rs.getDate("endDate").toLocalDate(),
                        rs.getBigDecimal("commissionPercentage"),
                        rs.getString("payoutTerms"),
                        rs.getString("status"),
                        rs.getBoolean("autoRenewal"),
                        rs.getString("contractPdfUrl"),
                        rs.getString("termsAndConditions"),
                        rs.getString("ownerSsn"),
                        rs.getString("firstName") + " " + rs.getString("lastName")
                ));
            }
            filterManagement();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading management agreements: " + e.getMessage());
        }
    }

    private void filterManagement() {
        String by = mgtSearchBy.getValue();
        String kw = mgtSearchField.getText() == null ? "" : mgtSearchField.getText().trim().toLowerCase();
        String st = mgtStatusFilter.getValue();

        mgtFiltered.setPredicate(m -> {
            boolean mSt = st == null || st.equals("All Statuses") || m.getStatus().equalsIgnoreCase(st);
            boolean mKw = true;
            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Agreement Number" -> mKw = m.getAgreementNumber().toLowerCase().contains(kw) || m.getAgreementId().toLowerCase().contains(kw);
                    case "Owner Name" -> mKw = m.getOwnerName().toLowerCase().contains(kw);
                    case "Owner SSN" -> mKw = m.getOwnerSsn().toLowerCase().contains(kw);
                    case "Payout Terms" -> mKw = safe(m.getPayoutTerms()).toLowerCase().contains(kw);
                }
            }
            return mSt && mKw;
        });
        mgtCountLabel.setText("Showing " + mgtFiltered.size() + " of " + mgtMaster.size() + " Management Agreements");
    }

    private void handleArchiveMgtScan() {
        ManagementRecord sel = mgtTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a management agreement first."); return; }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Signed Management Agreement (" + sel.getAgreementNumber() + ")");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF & Scanned Images", "*.pdf", "*.png", "*.jpg", "*.jpeg"));

        File chosenFile = chooser.showOpenDialog(this.getScene().getWindow());
        if (chosenFile != null) {
            try {
                Path archiveDir = Paths.get("archived_contracts", "management");
                Files.createDirectories(archiveDir);
                String ext = "";
                int dotIdx = chosenFile.getName().lastIndexOf('.');
                if (dotIdx > 0) ext = chosenFile.getName().substring(dotIdx);

                Path targetPath = archiveDir.resolve(sel.getAgreementNumber() + "_SIGNED" + ext);
                Files.copy(chosenFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

                String storedPath = targetPath.toString().replace("\\", "/");
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement pst = conn.prepareStatement("UPDATE unistay.\"MANAGEMENT_AGREEMENT\" SET \"contractPdfUrl\"=? WHERE \"agreementId\"=?")) {
                    pst.setString(1, storedPath);
                    pst.setString(2, sel.getAgreementId());
                    pst.executeUpdate();
                }
                loadManagementAgreements();
                showAlert(Alert.AlertType.INFORMATION, "Archived Successfully", "Management contract archived to:\n" + storedPath);
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Archive Error", ex.getMessage());
            }
        }
    }

    private void openManagementDialog(ManagementRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Management Agreement - " + existing.getAgreementNumber() : "New Management Agreement");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genId = isEdit ? existing.getAgreementId() : generateNextId("unistay.\"MANAGEMENT_AGREEMENT\"", "agreementId", "MGT-", 4, 1000);
        String genNum = isEdit ? existing.getAgreementNumber() : generateNextMgtNumber();

        TextField txtId = new TextField(genId);
        txtId.setEditable(false);
        txtId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        TextField txtNum = new TextField(genNum);
        txtNum.setEditable(false);
        txtNum.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbOwner = new ComboBox<>();
        for (OwnerRecord o : ownerMaster) {
            cmbOwner.getItems().add(o.getSsn() + " - " + o.getFullName());
        }
        if (isEdit) selectComboByPrefix(cmbOwner, existing.getOwnerSsn());
        else if (!cmbOwner.getItems().isEmpty()) cmbOwner.getSelectionModel().selectFirst();

        DatePicker dpStart = new DatePicker(isEdit ? existing.getStartDate() : LocalDate.now());
        DatePicker dpEnd = new DatePicker(isEdit ? existing.getEndDate() : LocalDate.now().plusYears(2));

        TextField txtComm = new TextField(isEdit && existing.getCommissionPercentage() != null ? existing.getCommissionPercentage().toPlainString() : "10.00");
        TextField txtPayout = new TextField(isEdit ? raw(existing.getPayoutTerms()) : "Monthly Bank Transfer");

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList("ACTIVE", "EXPIRED", "TERMINATED"));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "ACTIVE");

        CheckBox chkAuto = new CheckBox("Auto Renewal");
        chkAuto.setSelected(isEdit && existing.isAutoRenewal());

        TextField txtTerms = new TextField(isEdit ? raw(existing.getTermsAndConditions()) : "Standard management terms apply");

        grid.addRow(0, new Label("Agreement ID (Auto):"), txtId, new Label("Agreement # (Auto):"), txtNum);
        grid.addRow(1, new Label("Property Owner *:"), cmbOwner, new Label("Commission (%) *:"), txtComm);
        grid.addRow(2, new Label("Start Date *:"), dpStart, new Label("End Date *:"), dpEnd);
        grid.addRow(3, new Label("Payout Terms:"), txtPayout, new Label("Status *:"), cmbStatus);
        grid.addRow(4, new Label("Terms & Conditions:"), txtTerms, chkAuto);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (cmbOwner.getValue() == null || dpStart.getValue() == null || dpEnd.getValue() == null) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill Owner, Start Date, and End Date.");
                return;
            }
            if (!dpEnd.getValue().isAfter(dpStart.getValue())) {
                showAlert(Alert.AlertType.WARNING, "Invalid Dates", "End Date must be after Start Date.");
                return;
            }
            BigDecimal commVal;
            try {
                commVal = new BigDecimal(txtComm.getText().trim());
                if (commVal.compareTo(BigDecimal.ZERO) < 0 || commVal.compareTo(new BigDecimal("100")) > 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Commission", "Commission must be between 0 and 100%.");
                return;
            }

            String ownerSsn = cmbOwner.getValue().split(" - ")[0].trim();

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"MANAGEMENT_AGREEMENT\" " +
                            "(\"agreementId\", \"agreementNumber\", \"startDate\", \"endDate\", \"commissionPercentage\", " +
                            "\"payoutTerms\", \"status\", \"autoRenewal\", \"termsAndConditions\", \"ownerSsn\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genId);
                        pst.setString(2, genNum);
                        pst.setDate(3, Date.valueOf(dpStart.getValue()));
                        pst.setDate(4, Date.valueOf(dpEnd.getValue()));
                        pst.setBigDecimal(5, commVal);
                        pst.setString(6, emptyToNull(txtPayout.getText()));
                        pst.setString(7, cmbStatus.getValue());
                        pst.setBoolean(8, chkAuto.isSelected());
                        pst.setString(9, emptyToNull(txtTerms.getText()));
                        pst.setString(10, ownerSsn);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"MANAGEMENT_AGREEMENT\" SET " +
                            "\"startDate\"=?, \"endDate\"=?, \"commissionPercentage\"=?, \"payoutTerms\"=?, " +
                            "\"status\"=?, \"autoRenewal\"=?, \"termsAndConditions\"=?, \"ownerSsn\"=? WHERE \"agreementId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setDate(1, Date.valueOf(dpStart.getValue()));
                        pst.setDate(2, Date.valueOf(dpEnd.getValue()));
                        pst.setBigDecimal(3, commVal);
                        pst.setString(4, emptyToNull(txtPayout.getText()));
                        pst.setString(5, cmbStatus.getValue());
                        pst.setBoolean(6, chkAuto.isSelected());
                        pst.setString(7, emptyToNull(txtTerms.getText()));
                        pst.setString(8, ownerSsn);
                        pst.setString(9, existing.getAgreementId());
                        pst.executeUpdate();
                    }
                }
                loadManagementAgreements();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteManagementAgreement() {
        ManagementRecord sel = mgtTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an agreement to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Agreement " + sel.getAgreementNumber() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"MANAGEMENT_AGREEMENT\" WHERE \"agreementId\"=?")) {
                pst.setString(1, sel.getAgreementId());
                pst.executeUpdate();
                loadManagementAgreements();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Agreement", "This agreement is linked to housing units or payouts.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // التبويب الرابع: ملاك العقارات (OWNER)
    // =========================================================================
    private VBox buildOwnersTab() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 5, 5, 5));

        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        ownerSearchBy = new ComboBox<>(FXCollections.observableArrayList("Full Name", "Owner SSN", "Phone", "City", "Bank Account"));
        ownerSearchBy.setValue("Full Name");
        styleCombo(ownerSearchBy, true);

        ownerSearchField = new TextField();
        ownerSearchField.setPromptText("Search property owners...");
        ownerSearchField.setPrefWidth(220);
        styleTextField(ownerSearchField);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            ownerSearchBy.setValue("Full Name");
            ownerSearchField.clear();
        });

        filterBar.getChildren().addAll(ownerSearchBy, ownerSearchField, btnReset);

        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        ownerCountLabel = new Label("Showing 0 Owners");
        ownerCountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ Add Owner", NAVY_BLUE, "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openOwnerDialog(null));
        btnEdit.setOnAction(e -> {
            OwnerRecord sel = ownerTable.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an owner to edit."); return; }
            openOwnerDialog(sel);
        });
        btnDelete.setOnAction(e -> deleteOwner());

        actionBar.getChildren().addAll(ownerCountLabel, spacer, btnAdd, btnEdit, btnDelete);

        ownerTable = new TableView<>();
        ownerTable.setPrefHeight(430);
        ownerTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<OwnerRecord, String> cSsn = new TableColumn<>("Owner SSN");
        cSsn.setCellValueFactory(c -> c.getValue().ssnProperty());
        cSsn.setMinWidth(120);

        TableColumn<OwnerRecord, String> cName = new TableColumn<>("Full Name");
        cName.setCellValueFactory(c -> c.getValue().fullNameProperty());

        TableColumn<OwnerRecord, String> cPhone = new TableColumn<>("Primary Phone");
        cPhone.setCellValueFactory(c -> c.getValue().phoneProperty());

        TableColumn<OwnerRecord, String> cEmail = new TableColumn<>("Email");
        cEmail.setCellValueFactory(c -> c.getValue().emailProperty());

        TableColumn<OwnerRecord, String> cAddr = new TableColumn<>("City / Area");
        cAddr.setCellValueFactory(c -> c.getValue().cityAreaProperty());

        TableColumn<OwnerRecord, String> cBank = new TableColumn<>("Bank Account");
        cBank.setCellValueFactory(c -> c.getValue().bankAccountProperty());

        ownerTable.getColumns().addAll(cSsn, cName, cPhone, cEmail, cAddr, cBank);

        ownerFiltered = new FilteredList<>(ownerMaster, p -> true);
        ownerTable.setItems(ownerFiltered);

        ownerSearchBy.valueProperty().addListener((o, ov, nv) -> filterOwners());
        ownerSearchField.textProperty().addListener((o, ov, nv) -> filterOwners());

        box.getChildren().addAll(filterBar, actionBar, ownerTable);
        return box;
    }

    private void loadOwners() {
        ownerMaster.clear();
        String sql = "SELECT \"ssn\", \"firstName\", \"midName\", \"lastName\", \"gender\"::text AS g_txt, " +
                     "\"phone\", \"secondaryPhone\", \"email\", \"city\", \"area\", \"street\", \"landmark\", \"bankAccount\" " +
                     "FROM unistay.\"OWNER\" ORDER BY \"firstName\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                ownerMaster.add(new OwnerRecord(
                        rs.getString("ssn"),
                        rs.getString("firstName"),
                        rs.getString("midName"),
                        rs.getString("lastName"),
                        rs.getString("g_txt"),
                        rs.getString("phone"),
                        rs.getString("secondaryPhone"),
                        rs.getString("email"),
                        rs.getString("city"),
                        rs.getString("area"),
                        rs.getString("street"),
                        rs.getString("landmark"),
                        rs.getString("bankAccount")
                ));
            }
            filterOwners();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading owners: " + e.getMessage());
        }
    }

    private void filterOwners() {
        String by = ownerSearchBy.getValue();
        String kw = ownerSearchField.getText() == null ? "" : ownerSearchField.getText().trim().toLowerCase();

        ownerFiltered.setPredicate(o -> {
            if (kw.isEmpty() || by == null) return true;
            return switch (by) {
                case "Full Name" -> o.getFullName().toLowerCase().contains(kw);
                case "Owner SSN" -> o.getSsn().toLowerCase().contains(kw);
                case "Phone" -> o.getPhone().toLowerCase().contains(kw);
                case "City" -> o.getCityArea().toLowerCase().contains(kw);
                case "Bank Account" -> safe(o.getBankAccount()).toLowerCase().contains(kw);
                default -> true;
            };
        });
        ownerCountLabel.setText("Showing " + ownerFiltered.size() + " of " + ownerMaster.size() + " Property Owners");
    }

    private void openOwnerDialog(OwnerRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Owner - " + existing.getSsn() : "Register New Property Owner");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        TextField txtSsn = new TextField(isEdit ? existing.getSsn() : "");
        txtSsn.setPromptText("e.g., OWN100066778");
        txtSsn.setDisable(isEdit);

        TextField txtFirst = new TextField(isEdit ? existing.getFirstName() : "");
        TextField txtMid = new TextField(isEdit ? raw(existing.getMidName()) : "");
        TextField txtLast = new TextField(isEdit ? existing.getLastName() : "");

        ComboBox<String> cmbGender = new ComboBox<>(FXCollections.observableArrayList("M", "F"));
        cmbGender.setValue(isEdit && existing.getGender() != null ? existing.getGender() : "M");

        TextField txtPhone = new TextField(isEdit ? existing.getPhone() : "");
        TextField txtSecPhone = new TextField(isEdit ? raw(existing.getSecondaryPhone()) : "");
        TextField txtEmail = new TextField(isEdit ? raw(existing.getEmail()) : "");
        TextField txtBank = new TextField(isEdit ? raw(existing.getBankAccount()) : "");
        TextField txtCity = new TextField(isEdit ? existing.getCity() : "Nablus");
        TextField txtArea = new TextField(isEdit ? raw(existing.getArea()) : "");
        TextField txtStreet = new TextField(isEdit ? raw(existing.getStreet()) : "");
        TextField txtLandmark = new TextField(isEdit ? raw(existing.getLandmark()) : "");

        grid.addRow(0, new Label("Owner SSN *:"), txtSsn, new Label("Gender:"), cmbGender);
        grid.addRow(1, new Label("First Name *:"), txtFirst, new Label("Middle Name:"), txtMid);
        grid.addRow(2, new Label("Last Name *:"), txtLast, new Label("Primary Phone *:"), txtPhone);
        grid.addRow(3, new Label("Secondary Phone:"), txtSecPhone, new Label("Email:"), txtEmail);
        grid.addRow(4, new Label("Bank Account:"), txtBank, new Label("City *:"), txtCity);
        grid.addRow(5, new Label("Area:"), txtArea, new Label("Street:"), txtStreet);
        grid.addRow(6, new Label("Landmark:"), txtLandmark);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            if (txtSsn.getText().trim().isEmpty() || txtFirst.getText().trim().isEmpty()
                    || txtLast.getText().trim().isEmpty() || txtPhone.getText().trim().isEmpty()
                    || txtCity.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill all required Owner fields marked with *.");
                return;
            }
            if (!isValidPhoneNumber(txtPhone.getText().trim())) {
                showAlert(Alert.AlertType.WARNING, "Invalid Phone", "Please enter a valid phone number (7 to 15 digits).");
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"OWNER\" " +
                            "(\"ssn\", \"firstName\", \"midName\", \"lastName\", \"gender\", \"phone\", \"secondaryPhone\", " +
                            "\"email\", \"city\", \"area\", \"street\", \"landmark\", \"bankAccount\") " +
                            "VALUES (?, ?, ?, ?, ?::unistay.\"genderType\", ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtSsn.getText().trim());
                        pst.setString(2, txtFirst.getText().trim());
                        pst.setString(3, emptyToNull(txtMid.getText()));
                        pst.setString(4, txtLast.getText().trim());
                        pst.setString(5, cmbGender.getValue());
                        pst.setString(6, txtPhone.getText().trim());
                        pst.setString(7, emptyToNull(txtSecPhone.getText()));
                        pst.setString(8, emptyToNull(txtEmail.getText()));
                        pst.setString(9, txtCity.getText().trim());
                        pst.setString(10, emptyToNull(txtArea.getText()));
                        pst.setString(11, emptyToNull(txtStreet.getText()));
                        pst.setString(12, emptyToNull(txtLandmark.getText()));
                        pst.setString(13, emptyToNull(txtBank.getText()));
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"OWNER\" SET " +
                            "\"firstName\"=?, \"midName\"=?, \"lastName\"=?, \"gender\"=?::unistay.\"genderType\", " +
                            "\"phone\"=?, \"secondaryPhone\"=?, \"email\"=?, \"city\"=?, \"area\"=?, \"street\"=?, \"landmark\"=?, \"bankAccount\"=? " +
                            "WHERE \"ssn\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, txtFirst.getText().trim());
                        pst.setString(2, emptyToNull(txtMid.getText()));
                        pst.setString(3, txtLast.getText().trim());
                        pst.setString(4, cmbGender.getValue());
                        pst.setString(5, txtPhone.getText().trim());
                        pst.setString(6, emptyToNull(txtSecPhone.getText()));
                        pst.setString(7, emptyToNull(txtEmail.getText()));
                        pst.setString(8, txtCity.getText().trim());
                        pst.setString(9, emptyToNull(txtArea.getText()));
                        pst.setString(10, emptyToNull(txtStreet.getText()));
                        pst.setString(11, emptyToNull(txtLandmark.getText()));
                        pst.setString(12, emptyToNull(txtBank.getText()));
                        pst.setString(13, existing.getSsn());
                        pst.executeUpdate();
                    }
                }
                loadOwners();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void deleteOwner() {
        OwnerRecord sel = ownerTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select an owner to delete."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Owner " + sel.getFullName() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"OWNER\" WHERE \"ssn\"=?")) {
                pst.setString(1, sel.getSsn());
                pst.executeUpdate();
                loadOwners();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Owner", "This owner has registered buildings or management agreements.\n" + ex.getMessage());
            }
        }
    }

    // =========================================================================
    // دوال توليد الأرقام التلقائية واستعلامات ComboBox
    // =========================================================================
    private String generateNextId(String table, String col, String prefix, int digits, int minBase) {
        int startPos = prefix.length() + 1;
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(\"" + col + "\" FROM " + startPos + ") AS INT)), " + minBase + ") + 1 " +
                     "FROM " + table + " WHERE \"" + col + "\" ~ '^" + prefix + "[0-9]+$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) return String.format("%s%0" + digits + "d", prefix, rs.getInt(1));
        } catch (Exception ignored) {}
        return String.format("%s%0" + digits + "d", prefix, minBase + 1);
    }

    private String generateNextLeaseNumber() {
        int yr = Year.now().getValue();
        String sql = "SELECT COALESCE(MAX(CAST(RIGHT(\"leaseNumber\", 3) AS INT)), 0) + 1 " +
                     "FROM unistay.\"TENANCY_AGREEMENT\" WHERE \"leaseNumber\" ~ '^L-[0-9]{4}-[0-9]{3}$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) return String.format("L-%d-%03d", yr, rs.getInt(1));
        } catch (Exception ignored) {}
        return "L-" + yr + "-001";
    }

    private String generateNextMgtNumber() {
        int yr = Year.now().getValue();
        String sql = "SELECT COALESCE(MAX(CAST(RIGHT(\"agreementNumber\", 2) AS INT)), 0) + 1 " +
                     "FROM unistay.\"MANAGEMENT_AGREEMENT\" WHERE \"agreementNumber\" ~ '^MA-[0-9]{4}-[0-9]+$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) return String.format("MA-%d-%02d", yr, rs.getInt(1));
        } catch (Exception ignored) {}
        return "MA-" + yr + "-01";
    }

    private void loadStudentsCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"studentId\", \"firstName\", \"lastName\" FROM unistay.\"STUDENT\" ORDER BY \"studentId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("studentId") + " - " + rs.getString("firstName") + " " + rs.getString("lastName"));
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void loadGuarantorsCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"ssn\", \"firstName\", \"lastName\" FROM unistay.\"GUARANTOR\" ORDER BY \"firstName\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("ssn") + " - " + rs.getString("firstName") + " " + rs.getString("lastName"));
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private String fetchStudentGuarantorSsn(String studentId) {
        String sql = "SELECT \"guarantorSsn\" FROM unistay.\"STUDENT\" WHERE \"studentId\" = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, studentId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) return rs.getString(1);
        } catch (Exception ignored) {}
        return null;
    }

    private void loadAvailableUnitsCombo(ComboBox<String> combo, String includeUnitId) {
        combo.getItems().clear();
        String sql = "SELECT hu.\"unitId\", hu.\"unitNumber\", b.\"buildingName\" " +
                     "FROM unistay.\"HOUSING_UNIT\" hu JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "WHERE hu.\"isAvailable\" = TRUE OR hu.\"unitId\" = ? ORDER BY b.\"buildingName\", hu.\"unitNumber\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, includeUnitId != null ? includeUnitId : "");
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                combo.getItems().add(rs.getString("unitId") + " - " + rs.getString("buildingName") + " (Unit " + rs.getString("unitNumber") + ")");
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void loadAvailableRoomsCombo(ComboBox<String> combo, String includeRoomId) {
        combo.getItems().clear();
        String sql = "SELECT r.\"roomId\", r.\"roomNumber\", hu.\"unitNumber\", b.\"buildingName\" " +
                     "FROM unistay.\"ROOM\" r " +
                     "JOIN unistay.\"HOUSING_UNIT\" hu ON r.\"unitId\" = hu.\"unitId\" " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "WHERE r.\"isAvailable\" = TRUE OR r.\"roomId\" = ? ORDER BY b.\"buildingName\", hu.\"unitNumber\", r.\"roomNumber\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, includeRoomId != null ? includeRoomId : "");
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                combo.getItems().add(rs.getString("roomId") + " - " + rs.getString("buildingName")
                        + " / Unit " + rs.getString("unitNumber") + " / Room " + rs.getString("roomNumber"));
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void loadStaffCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"staffId\", \"username\", \"firstName\", \"lastName\", \"position\" FROM unistay.\"STAFF\" WHERE \"status\" = 'ACTIVE' ORDER BY \"staffId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            String matchedItem = null;
            while (rs.next()) {
                String item = rs.getString("staffId") + " - " + rs.getString("firstName") + " " + rs.getString("lastName") + " (" + rs.getString("position") + ")";
                combo.getItems().add(item);
                if (!loggedInUsername.isEmpty() && loggedInUsername.equalsIgnoreCase(rs.getString("username"))) {
                    matchedItem = item;
                }
            }
            if (matchedItem != null) combo.setValue(matchedItem);
            else if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void selectComboByPrefix(ComboBox<String> combo, String prefix) {
        if (prefix == null) return;
        for (String item : combo.getItems()) {
            if (item.startsWith(prefix + " -")) {
                combo.setValue(item);
                break;
            }
        }
    }

    private boolean isValidPhoneNumber(String phone) {
        if (phone == null || !phone.matches("^\\+?[0-9\\s-]{7,18}$")) return false;
        String digits = phone.replaceAll("[^0-9]", "");
        return digits.length() >= 7 && digits.length() <= 15;
    }

    private <T> TableCell<T, String> createStatusBadgeCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String st, boolean empty) {
                super.updateItem(st, empty);
                if (empty || st == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(st);
                    badge.setPadding(new Insets(4, 10, 4, 10));
                    if (st.equalsIgnoreCase("ACTIVE") || st.equalsIgnoreCase("FULFILLED")) {
                        badge.setStyle("-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else if (st.equalsIgnoreCase("SEARCHING")) {
                        badge.setStyle("-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else {
                        badge.setStyle("-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        };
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

    private void addRow(GridPane g, int r, String k, String v) {
        Label lk = new Label(k);
        lk.setStyle("-fx-font-weight: bold; -fx-text-fill: #555555;");
        Label lv = new Label(v);
        lv.setStyle("-fx-text-fill: #10223E;");
        g.addRow(r, lk, lv);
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

    // =========================================================================
    // كلاسات تمثيل البيانات (Record Models)
    // =========================================================================
    public static class TenancyRecord {
        private final SimpleStringProperty leaseId, leaseNumber, studentId, studentName, propertyDisplay, allocationType, periodDisplay, rentDisplay, status;
        private final SimpleBooleanProperty isArchived;
        private final LocalDate signedDate, startDate, endDate;
        private final BigDecimal agreedRentAmount, securityDepositAmount;
        private final String currency, paymentTerms, contractPdfUrl, unitId, roomId, studentSsn, studentPhone, guarantorSsn, guarantorName, guarantorPhone, staffId, staffName;

        public TenancyRecord(String leaseId, String leaseNumber, LocalDate signedDate, LocalDate startDate, LocalDate endDate,
                             BigDecimal agreedRentAmount, String currency, BigDecimal securityDepositAmount, String paymentTerms,
                             String status, String contractPdfUrl, String allocationType, String unitId, String roomId,
                             String bldName, String unitNum, String roomNum, String studentId, String studentName,
                             String studentSsn, String studentPhone, String guarantorSsn, String guarantorName,
                             String guarantorPhone, String staffId, String staffName) {
            this.leaseId = new SimpleStringProperty(leaseId);
            this.leaseNumber = new SimpleStringProperty(leaseNumber);
            this.signedDate = signedDate;
            this.startDate = startDate;
            this.endDate = endDate;
            this.agreedRentAmount = agreedRentAmount;
            this.currency = currency;
            this.securityDepositAmount = securityDepositAmount;
            this.paymentTerms = paymentTerms;
            this.status = new SimpleStringProperty(status);
            this.contractPdfUrl = contractPdfUrl;
            this.isArchived = new SimpleBooleanProperty(contractPdfUrl != null && !contractPdfUrl.trim().isEmpty());
            this.allocationType = new SimpleStringProperty(allocationType);
            this.unitId = unitId;
            this.roomId = roomId;
            String propStr = bldName + " - Unit " + unitNum + (roomNum != null ? " (Rm " + roomNum + ")" : "");
            this.propertyDisplay = new SimpleStringProperty(propStr);
            this.periodDisplay = new SimpleStringProperty(startDate + " -> " + endDate);
            this.rentDisplay = new SimpleStringProperty(agreedRentAmount.toPlainString() + " " + currency);
            this.studentId = new SimpleStringProperty(studentId);
            this.studentName = new SimpleStringProperty(studentName);
            this.studentSsn = studentSsn;
            this.studentPhone = studentPhone;
            this.guarantorSsn = guarantorSsn;
            this.guarantorName = guarantorName;
            this.guarantorPhone = guarantorPhone;
            this.staffId = staffId;
            this.staffName = staffName;
        }

        public String getLeaseId() { return leaseId.get(); }
        public String getLeaseNumber() { return leaseNumber.get(); }
        public SimpleStringProperty leaseNumberProperty() { return leaseNumber; }
        public LocalDate getSignedDate() { return signedDate; }
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public BigDecimal getAgreedRentAmount() { return agreedRentAmount; }
        public String getCurrency() { return currency; }
        public BigDecimal getSecurityDepositAmount() { return securityDepositAmount; }
        public String getPaymentTerms() { return paymentTerms; }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public String getContractPdfUrl() { return contractPdfUrl; }
        public boolean isArchived() { return isArchived.get(); }
        public SimpleBooleanProperty isArchivedProperty() { return isArchived; }
        public String getAllocationType() { return allocationType.get(); }
        public SimpleStringProperty allocationTypeProperty() { return allocationType; }
        public String getUnitId() { return unitId; }
        public String getRoomId() { return roomId; }
        public String getPropertyDisplay() { return propertyDisplay.get(); }
        public SimpleStringProperty propertyDisplayProperty() { return propertyDisplay; }
        public SimpleStringProperty periodDisplayProperty() { return periodDisplay; }
        public SimpleStringProperty rentDisplayProperty() { return rentDisplay; }
        public String getStudentId() { return studentId.get(); }
        public String getStudentName() { return studentName.get(); }
        public SimpleStringProperty studentNameProperty() { return studentName; }
        public String getStudentSsn() { return studentSsn; }
        public String getStudentPhone() { return studentPhone; }
        public String getGuarantorSsn() { return guarantorSsn; }
        public String getGuarantorName() { return guarantorName; }
        public String getGuarantorPhone() { return guarantorPhone; }
        public String getStaffId() { return staffId; }
        public String getStaffName() { return staffName; }
    }

    public static class RequestRecord {
        private final SimpleStringProperty requestId, studentName, locationPref, typePref, budgetDisplay, moveInDisplay, status;
        private final String preferredCampus, preferredArea, preferredRentalBasis, preferredRoomType, currency, paymentPeriod, preferredRoommateMajor, notes, studentId, studentGender;
        private final Integer maxWalkMinutes;
        private final BigDecimal maxBudget;
        private final Boolean requiresElevator, requiresParking, allowsSmoking, allowsPets;
        private final LocalDate moveInDate, moveOutDate;

        public RequestRecord(String requestId, String preferredCampus, String preferredArea, Integer maxWalkMinutes,
                             String preferredRentalBasis, String preferredRoomType, BigDecimal maxBudget, String currency,
                             String paymentPeriod, Boolean requiresElevator, Boolean requiresParking, Boolean allowsSmoking,
                             Boolean allowsPets, String preferredRoommateMajor, LocalDate moveInDate, LocalDate moveOutDate,
                             String notes, String status, String studentId, String studentName, String studentGender) {
            this.requestId = new SimpleStringProperty(requestId);
            this.preferredCampus = preferredCampus;
            this.preferredArea = preferredArea;
            this.maxWalkMinutes = maxWalkMinutes;
            this.preferredRentalBasis = preferredRentalBasis;
            this.preferredRoomType = preferredRoomType;
            this.maxBudget = maxBudget;
            this.currency = currency;
            this.paymentPeriod = paymentPeriod;
            this.requiresElevator = requiresElevator;
            this.requiresParking = requiresParking;
            this.allowsSmoking = allowsSmoking;
            this.allowsPets = allowsPets;
            this.preferredRoommateMajor = preferredRoommateMajor;
            this.moveInDate = moveInDate;
            this.moveOutDate = moveOutDate;
            this.notes = notes;
            this.status = new SimpleStringProperty(status);
            this.studentId = studentId;
            this.studentName = new SimpleStringProperty(studentName);
            this.studentGender = studentGender;
            this.locationPref = new SimpleStringProperty((preferredCampus != null ? preferredCampus : "-") + " / " + (preferredArea != null ? preferredArea : "Any"));
            this.typePref = new SimpleStringProperty((preferredRentalBasis != null ? preferredRentalBasis : "-") + " (" + (preferredRoomType != null ? preferredRoomType : "-") + ")");
            this.budgetDisplay = new SimpleStringProperty(maxBudget.toPlainString() + " " + currency + " / " + paymentPeriod);
            this.moveInDisplay = new SimpleStringProperty(moveInDate.toString());
        }

        public String getRequestId() { return requestId.get(); }
        public SimpleStringProperty requestIdProperty() { return requestId; }
        public SimpleStringProperty studentNameProperty() { return studentName; }
        public String getStudentName() { return studentName.get(); }
        public SimpleStringProperty locationPrefProperty() { return locationPref; }
        public SimpleStringProperty typePrefProperty() { return typePref; }
        public SimpleStringProperty budgetDisplayProperty() { return budgetDisplay; }
        public SimpleStringProperty moveInDisplayProperty() { return moveInDisplay; }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public String getPreferredCampus() { return preferredCampus; }
        public String getPreferredArea() { return preferredArea; }
        public Integer getMaxWalkMinutes() { return maxWalkMinutes; }
        public String getPreferredRentalBasis() { return preferredRentalBasis; }
        public String getPreferredRoomType() { return preferredRoomType; }
        public BigDecimal getMaxBudget() { return maxBudget; }
        public String getCurrency() { return currency; }
        public String getPaymentPeriod() { return paymentPeriod; }
        public Boolean getRequiresElevator() { return requiresElevator; }
        public Boolean getRequiresParking() { return requiresParking; }
        public Boolean getAllowsSmoking() { return allowsSmoking; }
        public Boolean getAllowsPets() { return allowsPets; }
        public String getPreferredRoommateMajor() { return preferredRoommateMajor; }
        public LocalDate getMoveInDate() { return moveInDate; }
        public LocalDate getMoveOutDate() { return moveOutDate; }
        public String getNotes() { return notes; }
        public String getStudentId() { return studentId; }
        public String getStudentGender() { return studentGender; }
    }

    public static class ManagementRecord {
        private final SimpleStringProperty agreementId, agreementNumber, ownerName, periodDisplay, commissionDisplay, payoutTerms, status;
        private final SimpleBooleanProperty isArchived;
        private final LocalDate startDate, endDate;
        private final BigDecimal commissionPercentage;
        private final boolean autoRenewal;
        private final String contractPdfUrl, termsAndConditions, ownerSsn;

        public ManagementRecord(String agreementId, String agreementNumber, LocalDate startDate, LocalDate endDate,
                                BigDecimal commissionPercentage, String payoutTerms, String status, boolean autoRenewal,
                                String contractPdfUrl, String termsAndConditions, String ownerSsn, String ownerName) {
            this.agreementId = new SimpleStringProperty(agreementId);
            this.agreementNumber = new SimpleStringProperty(agreementNumber);
            this.startDate = startDate;
            this.endDate = endDate;
            this.commissionPercentage = commissionPercentage;
            this.payoutTerms = new SimpleStringProperty(payoutTerms != null ? payoutTerms : "-");
            this.status = new SimpleStringProperty(status);
            this.autoRenewal = autoRenewal;
            this.contractPdfUrl = contractPdfUrl;
            this.isArchived = new SimpleBooleanProperty(contractPdfUrl != null && !contractPdfUrl.trim().isEmpty());
            this.termsAndConditions = termsAndConditions;
            this.ownerSsn = ownerSsn;
            this.ownerName = new SimpleStringProperty(ownerName);
            this.periodDisplay = new SimpleStringProperty(startDate + " -> " + endDate);
            this.commissionDisplay = new SimpleStringProperty(commissionPercentage != null ? commissionPercentage.toPlainString() + "%" : "-");
        }

        public String getAgreementId() { return agreementId.get(); }
        public SimpleStringProperty agreementIdProperty() { return agreementId; }
        public String getAgreementNumber() { return agreementNumber.get(); }
        public SimpleStringProperty agreementNumberProperty() { return agreementNumber; }
        public String getOwnerName() { return ownerName.get(); }
        public SimpleStringProperty ownerNameProperty() { return ownerName; }
        public SimpleStringProperty periodDisplayProperty() { return periodDisplay; }
        public SimpleStringProperty commissionDisplayProperty() { return commissionDisplay; }
        public String getPayoutTerms() { return payoutTerms.get(); }
        public SimpleStringProperty payoutTermsProperty() { return payoutTerms; }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public SimpleBooleanProperty isArchivedProperty() { return isArchived; }
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public BigDecimal getCommissionPercentage() { return commissionPercentage; }
        public boolean isAutoRenewal() { return autoRenewal; }
        public String getContractPdfUrl() { return contractPdfUrl; }
        public String getTermsAndConditions() { return termsAndConditions; }
        public String getOwnerSsn() { return ownerSsn; }
    }

    public static class OwnerRecord {
        private final SimpleStringProperty ssn, fullName, phone, email, cityArea, bankAccount;
        private final String firstName, midName, lastName, gender, secondaryPhone, city, area, street, landmark;

        public OwnerRecord(String ssn, String firstName, String midName, String lastName, String gender,
                           String phone, String secondaryPhone, String email, String city, String area,
                           String street, String landmark, String bankAccount) {
            this.ssn = new SimpleStringProperty(ssn);
            this.firstName = firstName;
            this.midName = midName;
            this.lastName = lastName;
            String midPart = (midName != null && !midName.isEmpty()) ? " " + midName + " " : " ";
            this.fullName = new SimpleStringProperty(firstName + midPart + lastName);
            this.gender = gender;
            this.phone = new SimpleStringProperty(phone);
            this.secondaryPhone = secondaryPhone;
            this.email = new SimpleStringProperty(email != null ? email : "-");
            this.city = city;
            this.area = area;
            this.street = street;
            this.landmark = landmark;
            this.cityArea = new SimpleStringProperty(city + (area != null && !area.isEmpty() ? ", " + area : ""));
            this.bankAccount = new SimpleStringProperty(bankAccount != null ? bankAccount : "-");
        }

        public String getSsn() { return ssn.get(); }
        public SimpleStringProperty ssnProperty() { return ssn; }
        public String getFullName() { return fullName.get(); }
        public SimpleStringProperty fullNameProperty() { return fullName; }
        public String getPhone() { return phone.get(); }
        public SimpleStringProperty phoneProperty() { return phone; }
        public SimpleStringProperty emailProperty() { return email; }
        public String getCityArea() { return cityArea.get(); }
        public SimpleStringProperty cityAreaProperty() { return cityArea; }
        public String getBankAccount() { return bankAccount.get(); }
        public SimpleStringProperty bankAccountProperty() { return bankAccount; }
        public String getFirstName() { return firstName; }
        public String getMidName() { return midName; }
        public String getLastName() { return lastName; }
        public String getGender() { return gender; }
        public String getSecondaryPhone() { return secondaryPhone; }
        public String getEmail() { return email.get(); }
        public String getCity() { return city; }
        public String getArea() { return area; }
        public String getStreet() { return street; }
        public String getLandmark() { return landmark; }
    }
}