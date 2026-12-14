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
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class PaymentsPanel extends VBox {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";

    private String loggedInUsername;

    private TableView<PaymentRecord> table;
    private ObservableList<PaymentRecord> masterData = FXCollections.observableArrayList();
    private FilteredList<PaymentRecord> filteredData;

    private ComboBox<String> searchByCombo;
    private TextField searchField;
    private ComboBox<String> typeFilter;
    private ComboBox<String> statusFilter;
    private Label countLabel;

    public PaymentsPanel() {
        this("");
    }

    public PaymentsPanel(String loggedInUsername) {
        this.loggedInUsername = loggedInUsername == null ? "" : loggedInUsername;

        setSpacing(16);
        setPadding(new Insets(25));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        // =====================================================
        // 1. شريط البحث المحدد والفلاتر
        // =====================================================
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        searchByCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Receipt Number", "Transaction ID", "Party Name", "Contract / Lease #", "Reference #"
        ));
        searchByCombo.setValue("Receipt Number");
        styleCombo(searchByCombo, true);

        searchField = new TextField();
        searchField.setPromptText("Search transactions...");
        searchField.setPrefWidth(210);
        styleTextField(searchField);

        typeFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All Types", "Rent Receipt", "Security Deposit", "Owner Payout", "Refund"
        ));
        typeFilter.setValue("All Types");
        styleCombo(typeFilter, false);

        statusFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All Statuses", "COMPLETED", "PENDING", "CANCELLED"
        ));
        statusFilter.setValue("All Statuses");
        styleCombo(statusFilter, false);

        Button btnReset = createBtn("Reset", "#ECEFF4", NAVY_BLUE);
        btnReset.setMinWidth(72);
        btnReset.setOnAction(e -> {
            searchByCombo.setValue("Receipt Number");
            searchField.clear();
            typeFilter.setValue("All Types");
            statusFilter.setValue("All Statuses");
        });

        filterBar.getChildren().addAll(searchByCombo, searchField, typeFilter, statusFilter, btnReset);

        // =====================================================
        // 2. شريط العمليات (CRUD + طباعة وأرشفة الإيصال)
        // =====================================================
        HBox actionBar = new HBox(8);
        actionBar.setAlignment(Pos.CENTER_RIGHT);

        countLabel = new Label("Showing 0 Transactions");
        countLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-weight: bold; -fx-text-fill: #7F8C8D; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnAdd = createBtn("+ New Payment", NAVY_BLUE, "white");
        Button btnPrint = createBtn("Print Receipt", "#34495E", "white");
        Button btnArchive = createBtn("Archive Receipt", "#16A085", "white");
        Button btnOpenScan = createBtn("Open Scan", "#2980B9", "white");
        Button btnEdit = createBtn("Edit", GOLDEN_YELLOW, NAVY_BLUE);
        Button btnDelete = createBtn("Delete", "#E74C3C", "white");

        btnAdd.setOnAction(e -> openPaymentDialog(null));
        btnPrint.setOnAction(e -> handlePrintReceipt());
        btnArchive.setOnAction(e -> handleArchiveReceipt());
        btnOpenScan.setOnAction(e -> handleOpenReceiptScan());
        btnEdit.setOnAction(e -> {
            PaymentRecord sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert(Alert.AlertType.WARNING, "No Selection", "Select a transaction to edit."); return; }
            openPaymentDialog(sel);
        });
        btnDelete.setOnAction(e -> handleDeletePayment());

        actionBar.getChildren().addAll(countLabel, spacer, btnAdd, btnPrint, btnArchive, btnOpenScan, btnEdit, btnDelete);

        // =====================================================
        // 3. جدول المعاملات المالية (TableView)
        // =====================================================
        table = new TableView<>();
        table.setPrefHeight(450);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setRowFactory(tv -> {
            TableRow<PaymentRecord> row = new TableRow<>();
            row.setOnMouseClicked(ev -> { if (ev.getClickCount() == 2 && !row.isEmpty()) handlePrintReceipt(); });
            return row;
        });

        TableColumn<PaymentRecord, String> cReceipt = new TableColumn<>("Receipt #");
        cReceipt.setCellValueFactory(c -> c.getValue().receiptNumberProperty());
        cReceipt.setMinWidth(115);

        TableColumn<PaymentRecord, String> cType = new TableColumn<>("Type");
        cType.setCellValueFactory(c -> c.getValue().transactionTypeProperty());
        cType.setMinWidth(120);

        TableColumn<PaymentRecord, String> cParty = new TableColumn<>("Student / Owner");
        cParty.setCellValueFactory(c -> c.getValue().partyDisplayProperty());
        cParty.setMinWidth(155);

        TableColumn<PaymentRecord, String> cRefDoc = new TableColumn<>("Contract #");
        cRefDoc.setCellValueFactory(c -> c.getValue().contractNumberProperty());
        cRefDoc.setMinWidth(100);

        TableColumn<PaymentRecord, String> cAmount = new TableColumn<>("Amount");
        cAmount.setCellValueFactory(c -> c.getValue().amountDisplayProperty());
        cAmount.setMinWidth(95);

        TableColumn<PaymentRecord, String> cMethod = new TableColumn<>("Method");
        cMethod.setCellValueFactory(c -> c.getValue().paymentMethodProperty());
        cMethod.setMinWidth(105);

        TableColumn<PaymentRecord, String> cDate = new TableColumn<>("Date");
        cDate.setCellValueFactory(c -> c.getValue().dateDisplayProperty());
        cDate.setMinWidth(115);

        TableColumn<PaymentRecord, String> cStatus = new TableColumn<>("Status");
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
                    if (st.equalsIgnoreCase("COMPLETED")) {
                        badge.setStyle("-fx-background-color: #D4EFDF; -fx-text-fill: #1E8449; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else if (st.equalsIgnoreCase("PENDING")) {
                        badge.setStyle("-fx-background-color: #FCF3CF; -fx-text-fill: #B7950B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    } else {
                        badge.setStyle("-fx-background-color: #FADBD8; -fx-text-fill: #C0392B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 12;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        TableColumn<PaymentRecord, Boolean> cArch = new TableColumn<>("Receipt Scan");
        cArch.setCellValueFactory(c -> c.getValue().isArchivedProperty());
        cArch.setMaxWidth(105);
        cArch.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean archived, boolean empty) {
                super.updateItem(archived, empty);
                if (empty || archived == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(archived ? "Archived ✓" : "No Scan");
                    badge.setPadding(new Insets(4, 9, 4, 9));
                    badge.setStyle(archived
                            ? "-fx-background-color: #E8F8F5; -fx-text-fill: #117864; -fx-font-weight: bold; -fx-font-size: 11px; -fx-background-radius: 10;"
                            : "-fx-background-color: #F2F4F4; -fx-text-fill: #7F8C8D; -fx-font-size: 11px; -fx-background-radius: 10;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        table.getColumns().addAll(cReceipt, cType, cParty, cRefDoc, cAmount, cMethod, cDate, cStatus, cArch);

        filteredData = new FilteredList<>(masterData, p -> true);
        table.setItems(filteredData);

        searchByCombo.valueProperty().addListener((o, ov, nv) -> applyFilters());
        searchField.textProperty().addListener((o, ov, nv) -> applyFilters());
        typeFilter.valueProperty().addListener((o, ov, nv) -> applyFilters());
        statusFilter.valueProperty().addListener((o, ov, nv) -> applyFilters());

        getChildren().addAll(filterBar, actionBar, table);
        loadPaymentsFromDB();
    }

    // =====================================================
    // تحميل البيانات من PostgreSQL
    // =====================================================
    private void loadPaymentsFromDB() {
        masterData.clear();
        String sql = "SELECT pt.*, " +
                     "ta.\"leaseNumber\", s.\"studentId\", s.\"firstName\" AS stu_first, s.\"lastName\" AS stu_last, " +
                     "ma.\"agreementNumber\", o.\"ssn\" AS owner_ssn, o.\"firstName\" AS own_first, o.\"lastName\" AS own_last, " +
                     "st.\"firstName\" AS stf_first, st.\"lastName\" AS stf_last " +
                     "FROM unistay.\"PAYMENT_TRANSACTION\" pt " +
                     "LEFT JOIN unistay.\"TENANCY_AGREEMENT\" ta ON pt.\"leaseId\" = ta.\"leaseId\" " +
                     "LEFT JOIN unistay.\"STUDENT\" s ON ta.\"studentId\" = s.\"studentId\" " +
                     "LEFT JOIN unistay.\"MANAGEMENT_AGREEMENT\" ma ON pt.\"agreementId\" = ma.\"agreementId\" " +
                     "LEFT JOIN unistay.\"OWNER\" o ON ma.\"ownerSsn\" = o.\"ssn\" " +
                     "LEFT JOIN unistay.\"STAFF\" st ON pt.\"staffId\" = st.\"staffId\" " +
                     "ORDER BY pt.\"transactionId\" DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("paymentDate");
                LocalDateTime payDate = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

                String leaseId = rs.getString("leaseId");
                String agrId = rs.getString("agreementId");

                String partyName;
                String contractNum;
                if (leaseId != null) {
                    partyName = rs.getString("stu_first") + " " + rs.getString("stu_last") + " (Student)";
                    contractNum = rs.getString("leaseNumber");
                } else {
                    partyName = rs.getString("own_first") + " " + rs.getString("own_last") + " (Owner)";
                    contractNum = rs.getString("agreementNumber");
                }

                String staffFull = rs.getString("stf_first") != null
                        ? rs.getString("stf_first") + " " + rs.getString("stf_last")
                        : "Unassigned";

                masterData.add(new PaymentRecord(
                        rs.getString("transactionId"),
                        rs.getString("receiptNumber"),
                        rs.getBigDecimal("amount"),
                        rs.getString("currency"),
                        payDate,
                        rs.getString("paymentMethod"),
                        rs.getString("transactionType"),
                        rs.getString("referenceNumber"),
                        rs.getString("status"),
                        rs.getString("receiptPdfUrl"),
                        leaseId,
                        agrId,
                        rs.getString("originalTransactionId"),
                        rs.getString("staffId"),
                        staffFull,
                        partyName,
                        contractNum
                ));
            }
            applyFilters();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Error loading payments: " + e.getMessage());
        }
    }

    private void applyFilters() {
        String by = searchByCombo.getValue();
        String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String tFilter = typeFilter.getValue();
        String sFilter = statusFilter.getValue();

        filteredData.setPredicate(p -> {
            boolean mType = tFilter == null || tFilter.equals("All Types") || p.getTransactionType().equalsIgnoreCase(tFilter);
            boolean mStatus = sFilter == null || sFilter.equals("All Statuses") || p.getStatus().equalsIgnoreCase(sFilter);
            boolean mKw = true;

            if (!kw.isEmpty() && by != null) {
                switch (by) {
                    case "Receipt Number" -> mKw = p.getReceiptNumber().toLowerCase().contains(kw);
                    case "Transaction ID" -> mKw = p.getTransactionId().toLowerCase().contains(kw);
                    case "Party Name" -> mKw = p.getPartyDisplay().toLowerCase().contains(kw);
                    case "Contract / Lease #" -> mKw = p.getContractNumber().toLowerCase().contains(kw);
                    case "Reference #" -> mKw = safe(p.getReferenceNumber()).toLowerCase().contains(kw);
                }
            }
            return mType && mStatus && mKw;
        });

        countLabel.setText("Showing " + filteredData.size() + " of " + masterData.size() + " Transactions");
    }

    // =====================================================
    // معاينة وطباعة الإيصال الرسمي (Print Receipt)
    // =====================================================
    private void handlePrintReceipt() {
        PaymentRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a transaction to preview and print its receipt.");
            return;
        }

        VBox receiptSheet = new VBox(14);
        receiptSheet.setPadding(new Insets(30));
        receiptSheet.setPrefWidth(520);
        receiptSheet.setStyle("-fx-background-color: white; -fx-border-color: #10223E; -fx-border-width: 2; -fx-font-family: 'Montserrat';");

        Label orgTitle = new Label("UNISTAY - AN-NAJAH STUDENT HOUSING OFFICE");
        orgTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #10223E;");

        Label docTitle = new Label("OFFICIAL FINANCIAL VOUCHER / RECEIPT (" + sel.getReceiptNumber() + ")");
        docTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #B7950B;");

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(9);
        addRow(grid, 0, "Transaction ID / Receipt #:", sel.getTransactionId() + " / " + sel.getReceiptNumber());
        addRow(grid, 1, "Date & Time:", sel.getDateDisplay());
        addRow(grid, 2, "Transaction Type:", sel.getTransactionType());
        addRow(grid, 3, "Party (Payer / Payee):", sel.getPartyDisplay());
        addRow(grid, 4, "Linked Contract / Lease:", sel.getContractNumber());
        addRow(grid, 5, "Amount Paid:", sel.getAmountDisplay());
        addRow(grid, 6, "Payment Method:", sel.getPaymentMethod());
        addRow(grid, 7, "Bank / Cheque Ref #:", safe(sel.getReferenceNumber()));
        addRow(grid, 8, "Original Receipt (if Refund):", safe(sel.getOriginalTransactionId()));
        addRow(grid, 9, "Status:", sel.getStatus());
        addRow(grid, 10, "Processed By Officer:", sel.getStaffName());

        HBox sigBox = new HBox(25);
        sigBox.setAlignment(Pos.CENTER);
        sigBox.setPadding(new Insets(16, 0, 5, 0));
        sigBox.getChildren().addAll(
                createSignatureBox("Accountant / Officer"),
                createSignatureBox("Payer / Receiver Signature"),
                createSignatureBox("Official Office Stamp")
        );

        receiptSheet.getChildren().addAll(orgTitle, docTitle, new Separator(), grid, sigBox);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Receipt Preview - " + sel.getReceiptNumber());
        ButtonType printBtn = new ButtonType("Print / Save PDF", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(printBtn, ButtonType.CLOSE);
        dialog.getDialogPane().setContent(receiptSheet);

        if (dialog.showAndWait().orElse(ButtonType.CLOSE) == printBtn) {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job != null && job.showPrintDialog(this.getScene().getWindow())) {
                if (job.printPage(receiptSheet)) {
                    job.endJob();
                    showAlert(Alert.AlertType.INFORMATION, "Printed",
                            "Receipt sent to printer! Use 'Archive Receipt' to attach the signed scan.");
                }
            }
        }
    }

    private VBox createSignatureBox(String title) {
        VBox box = new VBox(26);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPrefSize(145, 75);
        box.setPadding(new Insets(8));
        box.setStyle("-fx-border-color: #95A5A6; -fx-border-style: dashed; -fx-border-radius: 6;");
        Label lbl = new Label(title);
        lbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        Label line = new Label("_________________");
        line.setStyle("-fx-text-fill: #7F8C8D;");
        box.getChildren().addAll(lbl, line);
        return box;
    }

    // =====================================================
    // أرشفة وفتح صورة الإيصال الموقّع (Dual Archiving)
    // =====================================================
    private void handleArchiveReceipt() {
        PaymentRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a transaction first to archive its receipt.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Attach Signed Receipt (" + sel.getReceiptNumber() + ")");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF & Scanned Images", "*.pdf", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(this.getScene().getWindow());

        if (file != null) {
            try {
                Path dir = Paths.get("archived_receipts");
                Files.createDirectories(dir);
                String ext = ".pdf";
                int dot = file.getName().lastIndexOf('.');
                if (dot > 0) ext = file.getName().substring(dot);

                Path dest = dir.resolve(sel.getReceiptNumber() + "_SIGNED" + ext);
                Files.copy(file.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);

                String storedPath = dest.toString().replace("\\", "/");
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement pst = conn.prepareStatement("UPDATE unistay.\"PAYMENT_TRANSACTION\" SET \"receiptPdfUrl\"=? WHERE \"transactionId\"=?")) {
                    pst.setString(1, storedPath);
                    pst.setString(2, sel.getTransactionId());
                    pst.executeUpdate();
                }
                loadPaymentsFromDB();
                showAlert(Alert.AlertType.INFORMATION, "Archived", "Receipt scan saved to:\n" + storedPath);
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Archive Error", ex.getMessage());
            }
        }
    }

    private void handleOpenReceiptScan() {
        PaymentRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a transaction first.");
            return;
        }
        String url = sel.getReceiptPdfUrl();
        if (url == null || url.trim().isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "No Scan Attached", "No scanned receipt is attached to " + sel.getReceiptNumber() + " yet.");
            return;
        }
        File f = new File(url);
        if (f.exists() && Desktop.isDesktopSupported()) {
            try {
                Desktop.getDesktop().open(f);
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Open Error", ex.getMessage());
            }
        } else {
            showAlert(Alert.AlertType.INFORMATION, "Archive Path", "Stored path in DB:\n" + url);
        }
    }

    // =====================================================
    // نموذج إضافة وتعديل معاملة مالية (تطبيق قيد chk_payment_target)
    // =====================================================
    private void openPaymentDialog(PaymentRecord existing) {
        boolean isEdit = (existing != null);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Transaction - " + existing.getReceiptNumber() : "Record New Financial Transaction");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-font-family: 'Montserrat';");

        String genTrxId = isEdit ? existing.getTransactionId() : generateNextId("unistay.\"PAYMENT_TRANSACTION\"", "transactionId", "TRX-", 4, 1000);
        String genRcpNum = isEdit ? existing.getReceiptNumber() : generateNextReceiptNumber();

        TextField txtTrxId = new TextField(genTrxId);
        txtTrxId.setEditable(false);
        txtTrxId.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        TextField txtRcpNum = new TextField(genRcpNum);
        txtRcpNum.setEditable(false);
        txtRcpNum.setStyle("-fx-background-color: #EEF2F8; -fx-font-weight: bold;");

        ComboBox<String> cmbType = new ComboBox<>(FXCollections.observableArrayList(
                "Rent Receipt", "Security Deposit", "Owner Payout", "Refund"
        ));
        cmbType.setValue(isEdit ? existing.getTransactionType() : "Rent Receipt");

        ComboBox<String> cmbMethod = new ComboBox<>(FXCollections.observableArrayList(
                "Cash", "Bank Transfer", "Cheque"
        ));
        cmbMethod.setValue(isEdit ? existing.getPaymentMethod() : "Cash");

        ComboBox<String> cmbLease = new ComboBox<>();
        loadLeasesCombo(cmbLease);
        if (isEdit && existing.getLeaseId() != null) selectComboByPrefix(cmbLease, existing.getLeaseId());

        ComboBox<String> cmbAgreement = new ComboBox<>();
        loadMgtAgreementsCombo(cmbAgreement);
        if (isEdit && existing.getAgreementId() != null) selectComboByPrefix(cmbAgreement, existing.getAgreementId());

        ComboBox<String> cmbOrigTrx = new ComboBox<>();
        loadCompletedTrxCombo(cmbOrigTrx, isEdit ? existing.getTransactionId() : null);
        if (isEdit && existing.getOriginalTransactionId() != null) selectComboByPrefix(cmbOrigTrx, existing.getOriginalTransactionId());

        TextField txtAmount = new TextField(isEdit ? existing.getAmount().toPlainString() : "300.00");
        ComboBox<String> cmbCurrency = new ComboBox<>(FXCollections.observableArrayList("ILS", "JOD", "USD"));
        cmbCurrency.setValue(isEdit ? existing.getCurrency() : "ILS");

        TextField txtRefNum = new TextField(isEdit ? raw(existing.getReferenceNumber()) : "");
        txtRefNum.setPromptText("Required for Bank Transfer / Cheque");

        ComboBox<String> cmbStatus = new ComboBox<>(FXCollections.observableArrayList("COMPLETED", "PENDING", "CANCELLED"));
        cmbStatus.setValue(isEdit ? existing.getStatus() : "COMPLETED");

        ComboBox<String> cmbStaff = new ComboBox<>();
        loadStaffCombo(cmbStaff);
        if (isEdit && existing.getStaffId() != null) selectComboByPrefix(cmbStaff, existing.getStaffId());

        // تطبيق منطق الربط التلقائي حسب نوع المعاملة
        Runnable syncTargetControls = () -> {
            String t = cmbType.getValue();
            boolean isOwnerPayout = "Owner Payout".equals(t);
            boolean isRefund = "Refund".equals(t);

            cmbAgreement.setDisable(!isOwnerPayout);
            cmbLease.setDisable(isOwnerPayout);
            cmbOrigTrx.setDisable(!isRefund);
        };
        syncTargetControls.run();
        cmbType.valueProperty().addListener((o, ov, nv) -> syncTargetControls.run());

        // تعبئة المبلغ تلقائياً من عقد الإيجار المختار عند الإضافة
        cmbLease.valueProperty().addListener((o, ov, nv) -> {
            if (!isEdit && nv != null && nv.contains("|")) {
                try {
                    String rentPart = nv.split("\\|")[1].trim();
                    String[] parts = rentPart.split(" ");
                    txtAmount.setText(parts[0]);
                    if (parts.length > 1) cmbCurrency.setValue(parts[1]);
                } catch (Exception ignored) {}
            }
        });

        grid.addRow(0, new Label("Transaction ID (Auto):"), txtTrxId, new Label("Receipt # (Auto):"), txtRcpNum);
        grid.addRow(1, new Label("Transaction Type *:"), cmbType, new Label("Payment Method *:"), cmbMethod);
        grid.addRow(2, new Label("Tenancy Lease (Student):"), cmbLease, new Label("Mgt Agreement (Owner):"), cmbAgreement);
        grid.addRow(3, new Label("Amount *:"), txtAmount, new Label("Currency *:"), cmbCurrency);
        grid.addRow(4, new Label("Reference # (Bank/Cheque):"), txtRefNum, new Label("Status *:"), cmbStatus);
        grid.addRow(5, new Label("Original Trx (if Refund):"), cmbOrigTrx, new Label("Processed By *:"), cmbStaff);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            BigDecimal amountVal;
            try {
                amountVal = new BigDecimal(txtAmount.getText().trim());
                if (amountVal.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.WARNING, "Invalid Amount", "Amount must be a positive number.");
                return;
            }

            String typeVal = cmbType.getValue();
            boolean isOwnerPayout = "Owner Payout".equals(typeVal);
            boolean isRefund = "Refund".equals(typeVal);

            String leaseId = (!isOwnerPayout && cmbLease.getValue() != null) ? cmbLease.getValue().split(" - ")[0].trim() : null;
            String agrId = (isOwnerPayout && cmbAgreement.getValue() != null) ? cmbAgreement.getValue().split(" - ")[0].trim() : null;
            String origId = (isRefund && cmbOrigTrx.getValue() != null && cmbOrigTrx.getValue().contains(" - "))
                    ? cmbOrigTrx.getValue().split(" - ")[0].trim() : null;
            String staffId = (cmbStaff.getValue() != null && cmbStaff.getValue().contains(" - "))
                    ? cmbStaff.getValue().split(" - ")[0].trim() : null;

            if ((isOwnerPayout && agrId == null) || (!isOwnerPayout && leaseId == null)) {
                showAlert(Alert.AlertType.WARNING, "Missing Target Contract",
                        isOwnerPayout ? "Please select a Management Agreement for Owner Payout." : "Please select a Tenancy Lease for this student transaction.");
                return;
            }

            if (!"Cash".equalsIgnoreCase(cmbMethod.getValue()) && txtRefNum.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Missing Reference Number",
                        "Please enter a Bank Transfer or Cheque reference number.");
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                if (!isEdit) {
                    String sql = "INSERT INTO unistay.\"PAYMENT_TRANSACTION\" " +
                            "(\"transactionId\", \"receiptNumber\", \"amount\", \"currency\", \"paymentMethod\", \"transactionType\", " +
                            "\"referenceNumber\", \"status\", \"leaseId\", \"agreementId\", \"originalTransactionId\", \"staffId\") " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setString(1, genTrxId);
                        pst.setString(2, genRcpNum);
                        pst.setBigDecimal(3, amountVal);
                        pst.setString(4, cmbCurrency.getValue());
                        pst.setString(5, cmbMethod.getValue());
                        pst.setString(6, typeVal);
                        pst.setString(7, emptyToNull(txtRefNum.getText()));
                        pst.setString(8, cmbStatus.getValue());
                        pst.setString(9, leaseId);
                        pst.setString(10, agrId);
                        pst.setString(11, origId);
                        pst.setString(12, staffId);
                        pst.executeUpdate();
                    }
                } else {
                    String sql = "UPDATE unistay.\"PAYMENT_TRANSACTION\" SET " +
                            "\"amount\"=?, \"currency\"=?, \"paymentMethod\"=?, \"transactionType\"=?, \"referenceNumber\"=?, " +
                            "\"status\"=?, \"leaseId\"=?, \"agreementId\"=?, \"originalTransactionId\"=?, \"staffId\"=? " +
                            "WHERE \"transactionId\"=?";
                    try (PreparedStatement pst = conn.prepareStatement(sql)) {
                        pst.setBigDecimal(1, amountVal);
                        pst.setString(2, cmbCurrency.getValue());
                        pst.setString(3, cmbMethod.getValue());
                        pst.setString(4, typeVal);
                        pst.setString(5, emptyToNull(txtRefNum.getText()));
                        pst.setString(6, cmbStatus.getValue());
                        pst.setString(7, leaseId);
                        pst.setString(8, agrId);
                        pst.setString(9, origId);
                        pst.setString(10, staffId);
                        pst.setString(11, existing.getTransactionId());
                        pst.executeUpdate();
                    }
                }
                loadPaymentsFromDB();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Database Error", ex.getMessage());
            }
        }
    }

    private void handleDeletePayment() {
        PaymentRecord sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a transaction to delete.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete Receipt " + sel.getReceiptNumber() + "?", ButtonType.OK, ButtonType.CANCEL);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement("DELETE FROM unistay.\"PAYMENT_TRANSACTION\" WHERE \"transactionId\"=?")) {
                pst.setString(1, sel.getTransactionId());
                pst.executeUpdate();
                loadPaymentsFromDB();
            } catch (SQLException ex) {
                showAlert(Alert.AlertType.ERROR, "Cannot Delete Transaction",
                        "This receipt is referenced by a Refund transaction.\n" + ex.getMessage());
            }
        }
    }

    // =====================================================
    // دوال مساعدة
    // =====================================================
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

    private String generateNextReceiptNumber() {
        int yr = Year.now().getValue();
        String sql = "SELECT COALESCE(MAX(CAST(RIGHT(\"receiptNumber\", 3) AS INT)), 0) + 1 " +
                     "FROM unistay.\"PAYMENT_TRANSACTION\" WHERE \"receiptNumber\" ~ '^RCP-[0-9]{4}-[0-9]{3}$'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) return String.format("RCP-%d-%03d", yr, rs.getInt(1));
        } catch (Exception ignored) {}
        return "RCP-" + yr + "-001";
    }

    private void loadLeasesCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT ta.\"leaseId\", ta.\"leaseNumber\", ta.\"agreedRentAmount\", ta.\"currency\", s.\"firstName\", s.\"lastName\" " +
                     "FROM unistay.\"TENANCY_AGREEMENT\" ta JOIN unistay.\"STUDENT\" s ON ta.\"studentId\" = s.\"studentId\" " +
                     "ORDER BY ta.\"leaseId\" DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("leaseId") + " - " + rs.getString("leaseNumber")
                        + " (" + rs.getString("firstName") + " " + rs.getString("lastName") + ") | "
                        + rs.getBigDecimal("agreedRentAmount") + " " + rs.getString("currency"));
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void loadMgtAgreementsCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT ma.\"agreementId\", ma.\"agreementNumber\", o.\"firstName\", o.\"lastName\" " +
                     "FROM unistay.\"MANAGEMENT_AGREEMENT\" ma JOIN unistay.\"OWNER\" o ON ma.\"ownerSsn\" = o.\"ssn\" " +
                     "ORDER BY ma.\"agreementId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                combo.getItems().add(rs.getString("agreementId") + " - " + rs.getString("agreementNumber")
                        + " (" + rs.getString("firstName") + " " + rs.getString("lastName") + ")");
            }
            if (!combo.getItems().isEmpty()) combo.getSelectionModel().selectFirst();
        } catch (Exception ignored) {}
    }

    private void loadCompletedTrxCombo(ComboBox<String> combo, String excludeId) {
        combo.getItems().clear();
        combo.getItems().add("None");
        String sql = "SELECT \"transactionId\", \"receiptNumber\", \"amount\", \"currency\" " +
                     "FROM unistay.\"PAYMENT_TRANSACTION\" WHERE \"status\" = 'COMPLETED' ORDER BY \"transactionId\" DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("transactionId");
                if (excludeId != null && excludeId.equals(id)) continue;
                combo.getItems().add(id + " - " + rs.getString("receiptNumber") + " (" + rs.getBigDecimal("amount") + " " + rs.getString("currency") + ")");
            }
        } catch (Exception ignored) {}
        combo.setValue("None");
    }

    private void loadStaffCombo(ComboBox<String> combo) {
        combo.getItems().clear();
        String sql = "SELECT \"staffId\", \"username\", \"firstName\", \"lastName\", \"position\" FROM unistay.\"STAFF\" WHERE \"status\" = 'ACTIVE' ORDER BY \"staffId\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            String matched = null;
            while (rs.next()) {
                String item = rs.getString("staffId") + " - " + rs.getString("firstName") + " " + rs.getString("lastName") + " (" + rs.getString("position") + ")";
                combo.getItems().add(item);
                if (!loggedInUsername.isEmpty() && loggedInUsername.equalsIgnoreCase(rs.getString("username"))) {
                    matched = item;
                }
            }
            if (matched != null) combo.setValue(matched);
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

    // =====================================================
    // كلاس تمثيل المعاملة المالية
    // =====================================================
    public static class PaymentRecord {
        private final SimpleStringProperty transactionId, receiptNumber, transactionType, partyDisplay, contractNumber, amountDisplay, paymentMethod, dateDisplay, status;
        private final SimpleBooleanProperty isArchived;
        private final BigDecimal amount;
        private final String currency, referenceNumber, receiptPdfUrl, leaseId, agreementId, originalTransactionId, staffId, staffName;

        public PaymentRecord(String transactionId, String receiptNumber, BigDecimal amount, String currency,
                             LocalDateTime paymentDate, String paymentMethod, String transactionType,
                             String referenceNumber, String status, String receiptPdfUrl, String leaseId,
                             String agreementId, String originalTransactionId, String staffId, String staffName,
                             String partyDisplay, String contractNumber) {
            this.transactionId = new SimpleStringProperty(transactionId);
            this.receiptNumber = new SimpleStringProperty(receiptNumber);
            this.amount = amount;
            this.currency = currency;
            this.amountDisplay = new SimpleStringProperty(amount.toPlainString() + " " + currency);
            this.dateDisplay = new SimpleStringProperty(paymentDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            this.paymentMethod = new SimpleStringProperty(paymentMethod);
            this.transactionType = new SimpleStringProperty(transactionType);
            this.referenceNumber = referenceNumber;
            this.status = new SimpleStringProperty(status);
            this.receiptPdfUrl = receiptPdfUrl;
            this.isArchived = new SimpleBooleanProperty(receiptPdfUrl != null && !receiptPdfUrl.trim().isEmpty());
            this.leaseId = leaseId;
            this.agreementId = agreementId;
            this.originalTransactionId = originalTransactionId;
            this.staffId = staffId;
            this.staffName = staffName;
            this.partyDisplay = new SimpleStringProperty(partyDisplay);
            this.contractNumber = new SimpleStringProperty(contractNumber != null ? contractNumber : "-");
        }

        public String getTransactionId() { return transactionId.get(); }
        public String getReceiptNumber() { return receiptNumber.get(); }
        public SimpleStringProperty receiptNumberProperty() { return receiptNumber; }
        public String getTransactionType() { return transactionType.get(); }
        public SimpleStringProperty transactionTypeProperty() { return transactionType; }
        public String getPartyDisplay() { return partyDisplay.get(); }
        public SimpleStringProperty partyDisplayProperty() { return partyDisplay; }
        public String getContractNumber() { return contractNumber.get(); }
        public SimpleStringProperty contractNumberProperty() { return contractNumber; }
        public String getAmountDisplay() { return amountDisplay.get(); }
        public SimpleStringProperty amountDisplayProperty() { return amountDisplay; }
        public String getPaymentMethod() { return paymentMethod.get(); }
        public SimpleStringProperty paymentMethodProperty() { return paymentMethod; }
        public String getDateDisplay() { return dateDisplay.get(); }
        public SimpleStringProperty dateDisplayProperty() { return dateDisplay; }
        public String getStatus() { return status.get(); }
        public SimpleStringProperty statusProperty() { return status; }
        public SimpleBooleanProperty isArchivedProperty() { return isArchived; }
        public BigDecimal getAmount() { return amount; }
        public String getCurrency() { return currency; }
        public String getReferenceNumber() { return referenceNumber; }
        public String getReceiptPdfUrl() { return receiptPdfUrl; }
        public String getLeaseId() { return leaseId; }
        public String getAgreementId() { return agreementId; }
        public String getOriginalTransactionId() { return originalTransactionId; }
        public String getStaffId() { return staffId; }
        public String getStaffName() { return staffName; }
    }
}