package unistay;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;

import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
public class ReportsPanel extends VBox {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";
    private final String TEAL_COLOR = "#16A085";
    private final String CORAL_RED = "#E74C3C";

    // بطاقات الملخص العلوي
    private Label lblRevenueVal;
    private Label lblPendingVal;
    private Label lblOccupancyVal;
    private Label lblAlertsVal;

    // الرسومات البيانية
    private PieChart occupancyPieChart;
    private BarChart<String, Number> financeBarChart;
    private PieChart studentStatusPieChart;
    private BarChart<String, Number> campusCapacityBarChart;

    // جداول التنبيهات السريعة
    private TableView<MaintenanceAlert> repairTable;
    private TableView<LeaseExpiryAlert> expiryTable;

    public ReportsPanel() {
        setSpacing(22);
        setPadding(new Insets(25));
        setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        // =====================================================
        // 1. الشريط العلوي (عنوان التقرير + تحديث + طباعة)
        // =====================================================
        HBox headerBar = new HBox(12);
        headerBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(3);
        Label lblTitle = new Label("Executive Analytics & Housing Reports");
        lblTitle.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");
        Label lblSub = new Label("Live statistical overview synchronized with UniStay PostgreSQL database (" + LocalDate.now() + ")");
        lblSub.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-text-fill: #7F8C8D;");
        titleBox.getChildren().addAll(lblTitle, lblSub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnRefresh = createActionBtn("🔄 Refresh Data", "#ECEFF4", NAVY_BLUE);
        Button btnPrint = createActionBtn("🖨️ Print Report", NAVY_BLUE, "white");

        Button btnJasper = createActionBtn("📄 Jasper Payment Report", "#6E9FBC", "white");

        btnRefresh.setOnAction(e -> loadAllAnalytics());
        btnPrint.setOnAction(e -> printReport());

        btnJasper.setOnAction(e -> generateJasperPaymentReport());


        headerBar.getChildren().addAll(titleBox, spacer, btnRefresh, btnJasper, btnPrint);
        // =====================================================
        // 2. بطاقات المؤشرات الرئيسية (4 KPI Cards)
        // =====================================================
        HBox kpiRow = new HBox(16);
        kpiRow.setAlignment(Pos.CENTER);

        lblRevenueVal = new Label("0.00");
        lblPendingVal = new Label("0");
        lblOccupancyVal = new Label("0%");
        lblAlertsVal = new Label("0");

        VBox kpi1 = createKpiCard("💰", "Collected Revenue", lblRevenueVal, TEAL_COLOR);
        VBox kpi2 = createKpiCard("⏳", "Pending Payments", lblPendingVal, GOLDEN_YELLOW);
        VBox kpi3 = createKpiCard("🛏️", "Bed Occupancy Rate", lblOccupancyVal, NAVY_BLUE);
        VBox kpi4 = createKpiCard("⚠️", "Items Needing Repair", lblAlertsVal, CORAL_RED);

        HBox.setHgrow(kpi1, Priority.ALWAYS);
        HBox.setHgrow(kpi2, Priority.ALWAYS);
        HBox.setHgrow(kpi3, Priority.ALWAYS);
        HBox.setHgrow(kpi4, Priority.ALWAYS);

        kpiRow.getChildren().addAll(kpi1, kpi2, kpi3, kpi4);

        // =====================================================
        // 3. الصف الأول من الرسومات البيانية (الإشغال + المالية)
        // =====================================================
        HBox chartsRow1 = new HBox(20);
        chartsRow1.setAlignment(Pos.CENTER);

        occupancyPieChart = new PieChart();
        occupancyPieChart.setTitle("Room Bed Occupancy");
        occupancyPieChart.setLabelsVisible(true);
        occupancyPieChart.setLegendVisible(true);
        occupancyPieChart.setPrefHeight(330);
        VBox chartBox1 = wrapChartCard(occupancyPieChart);
        HBox.setHgrow(chartBox1, Priority.ALWAYS);

        CategoryAxis xFinance = new CategoryAxis();
        xFinance.setLabel("Transaction Type");
        NumberAxis yFinance = new NumberAxis();
        yFinance.setLabel("Amount");
        financeBarChart = new BarChart<>(xFinance, yFinance);
        financeBarChart.setTitle("Completed Transactions by Currency");
        financeBarChart.setAnimated(false);
        financeBarChart.setPrefHeight(330);
        VBox chartBox2 = wrapChartCard(financeBarChart);
        HBox.setHgrow(chartBox2, Priority.ALWAYS);

        chartsRow1.getChildren().addAll(chartBox1, chartBox2);

        // =====================================================
        // 4. الصف الثاني من الرسومات البيانية (الطلاب + الحرم الجامعي)
        // =====================================================
        HBox chartsRow2 = new HBox(20);
        chartsRow2.setAlignment(Pos.CENTER);

        studentStatusPieChart = new PieChart();
        studentStatusPieChart.setTitle("Student Housing Status");
        studentStatusPieChart.setLabelsVisible(true);
        studentStatusPieChart.setPrefHeight(320);
        VBox chartBox3 = wrapChartCard(studentStatusPieChart);
        HBox.setHgrow(chartBox3, Priority.ALWAYS);

        CategoryAxis xCampus = new CategoryAxis();
        xCampus.setLabel("Nearest Campus");
        NumberAxis yCampus = new NumberAxis();
        yCampus.setLabel("Beds");
        campusCapacityBarChart = new BarChart<>(xCampus, yCampus);
        campusCapacityBarChart.setTitle("Capacity vs. Occupied Beds by Campus");
        campusCapacityBarChart.setAnimated(false);
        campusCapacityBarChart.setPrefHeight(320);
        VBox chartBox4 = wrapChartCard(campusCapacityBarChart);
        HBox.setHgrow(chartBox4, Priority.ALWAYS);

        chartsRow2.getChildren().addAll(chartBox3, chartBox4);

        // =====================================================
        // 5. قسم التنبيهات التشغيلية (الصيانة + العقود النشطة)
        // =====================================================
        HBox alertsRow = new HBox(20);

        VBox repairBox = buildRepairAlertsCard();
        VBox expiryBox = buildLeaseExpiryCard();
        HBox.setHgrow(repairBox, Priority.ALWAYS);
        HBox.setHgrow(expiryBox, Priority.ALWAYS);

        alertsRow.getChildren().addAll(repairBox, expiryBox);

        getChildren().addAll(headerBar, kpiRow, chartsRow1, chartsRow2, alertsRow);

        loadAllAnalytics();
    }

    // =====================================================
    // تحميل جميع الإحصائيات والرسومات من PostgreSQL
    // =====================================================
    private void loadAllAnalytics() {
        loadFinancialMetricsAndChart();
        loadOccupancyMetricsAndChart();
        loadStudentStatusChart();
        loadCampusCapacityChart();
        loadRepairAlerts();
        loadActiveLeasesOverview();
    }

    private void loadFinancialMetricsAndChart() {
        financeBarChart.getData().clear();

        String revSql = "SELECT \"currency\", COALESCE(SUM(\"amount\"), 0) AS total " +
                        "FROM unistay.\"PAYMENT_TRANSACTION\" " +
                        "WHERE \"status\" = 'COMPLETED' AND \"transactionType\" IN ('Rent Receipt', 'Security Deposit') " +
                        "GROUP BY \"currency\" ORDER BY \"currency\"";
        StringBuilder revSummary = new StringBuilder();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(revSql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                if (revSummary.length() > 0) revSummary.append(" | ");
                revSummary.append(rs.getBigDecimal("total").toPlainString()).append(" ").append(rs.getString("currency"));
            }
        } catch (Exception e) {
            System.out.println("Revenue query error: " + e.getMessage());
        }
        lblRevenueVal.setText(revSummary.length() > 0 ? revSummary.toString() : "0.00 ILS");

        String pendSql = "SELECT COUNT(*), COALESCE(SUM(\"amount\"), 0) FROM unistay.\"PAYMENT_TRANSACTION\" WHERE \"status\" = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(pendSql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                int cnt = rs.getInt(1);
                BigDecimal sum = rs.getBigDecimal(2);
                lblPendingVal.setText(cnt + " (" + sum.toPlainString() + ")");
            }
        } catch (Exception e) {
            System.out.println("Pending query error: " + e.getMessage());
        }

        String chartSql = "SELECT \"currency\", \"transactionType\", COALESCE(SUM(\"amount\"), 0) AS total " +
                          "FROM unistay.\"PAYMENT_TRANSACTION\" WHERE \"status\" = 'COMPLETED' " +
                          "GROUP BY \"currency\", \"transactionType\" ORDER BY \"currency\", \"transactionType\"";

        Map<String, XYChart.Series<String, Number>> seriesByCurrency = new LinkedHashMap<>();
        Map<String, String> colorByCurrency = new LinkedHashMap<>();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(chartSql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String curr = rs.getString("currency");
                String type = rs.getString("transactionType");
                BigDecimal total = rs.getBigDecimal("total");

                String barColor = curr.equals("ILS") ? NAVY_BLUE : (curr.equals("JOD") ? GOLDEN_YELLOW : TEAL_COLOR);
                colorByCurrency.put(curr, barColor);

                XYChart.Series<String, Number> series = seriesByCurrency.computeIfAbsent(curr, k -> {
                    XYChart.Series<String, Number> s = new XYChart.Series<>();
                    s.setName(k);
                    return s;
                });

                XYChart.Data<String, Number> dataPoint = new XYChart.Data<>(type, total);
                dataPoint.nodeProperty().addListener((obs, oldN, newN) -> {
                    if (newN != null) newN.setStyle("-fx-bar-fill: " + barColor + ";");
                });
                series.getData().add(dataPoint);
            }
        } catch (Exception e) {
            System.out.println("Finance chart error: " + e.getMessage());
        }

        financeBarChart.getData().addAll(seriesByCurrency.values());
        syncLegendColors(financeBarChart, colorByCurrency);
    }

    private void loadOccupancyMetricsAndChart() {
        occupancyPieChart.getData().clear();
        String sql = "SELECT COALESCE(SUM(\"approvedCapacity\"), 0) AS total_cap, " +
                     "COALESCE(SUM(\"currentOccupants\"), 0) AS total_occ FROM unistay.\"ROOM\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                int cap = rs.getInt("total_cap");
                int occ = rs.getInt("total_occ");
                int avail = Math.max(0, cap - occ);

                double pct = cap > 0 ? (occ * 100.0) / cap : 0.0;
                BigDecimal rounded = BigDecimal.valueOf(pct).setScale(1, RoundingMode.HALF_UP);
                lblOccupancyVal.setText(rounded + "% (" + occ + "/" + cap + ")");

                String occLabel = "Occupied (" + occ + ")";
                String availLabel = "Available (" + avail + ")";

                PieChart.Data sliceOcc = new PieChart.Data(occLabel, occ);
                PieChart.Data sliceAvail = new PieChart.Data(availLabel, avail);

                occupancyPieChart.getData().addAll(sliceOcc, sliceAvail);

                Map<String, String> colors = new LinkedHashMap<>();
                colors.put(occLabel, NAVY_BLUE);
                colors.put(availLabel, GOLDEN_YELLOW);

                applyPieColorsAndLegend(occupancyPieChart, colors);
            }
        } catch (Exception e) {
            System.out.println("Occupancy chart error: " + e.getMessage());
        }
    }

    private void loadStudentStatusChart() {
        studentStatusPieChart.getData().clear();
        Map<String, String> colors = new LinkedHashMap<>();

        String sql = "SELECT \"status\", COUNT(*) AS cnt FROM unistay.\"STUDENT\" GROUP BY \"status\" ORDER BY \"status\"";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String status = rs.getString("status");
                int count = rs.getInt("cnt");
                String label = status + " (" + count + ")";
                String sliceColor = "REGISTERED".equalsIgnoreCase(status) ? TEAL_COLOR : GOLDEN_YELLOW;

                PieChart.Data slice = new PieChart.Data(label, count);
                studentStatusPieChart.getData().add(slice);
                colors.put(label, sliceColor);
            }
            applyPieColorsAndLegend(studentStatusPieChart, colors);
        } catch (Exception e) {
            System.out.println("Student status chart error: " + e.getMessage());
        }
    }

    private void loadCampusCapacityChart() {
        campusCapacityBarChart.getData().clear();
        String sql = "SELECT b.\"nearestCampus\", " +
                     "COALESCE(SUM(r.\"approvedCapacity\"), 0) AS total_cap, " +
                     "COALESCE(SUM(r.\"currentOccupants\"), 0) AS total_occ " +
                     "FROM unistay.\"BUILDING\" b " +
                     "LEFT JOIN unistay.\"HOUSING_UNIT\" hu ON b.\"buildingId\" = hu.\"buildingId\" " +
                     "LEFT JOIN unistay.\"ROOM\" r ON hu.\"unitId\" = r.\"unitId\" " +
                     "GROUP BY b.\"nearestCampus\" ORDER BY b.\"nearestCampus\"";

        XYChart.Series<String, Number> capSeries = new XYChart.Series<>();
        capSeries.setName("Total Capacity");

        XYChart.Series<String, Number> occSeries = new XYChart.Series<>();
        occSeries.setName("Current Occupants");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String campus = rs.getString("nearestCampus");
                int cap = rs.getInt("total_cap");
                int occ = rs.getInt("total_occ");

                XYChart.Data<String, Number> dCap = new XYChart.Data<>(campus, cap);
                dCap.nodeProperty().addListener((o, ov, nv) -> {
                    if (nv != null) nv.setStyle("-fx-bar-fill: " + NAVY_BLUE + ";");
                });

                XYChart.Data<String, Number> dOcc = new XYChart.Data<>(campus, occ);
                dOcc.nodeProperty().addListener((o, ov, nv) -> {
                    if (nv != null) nv.setStyle("-fx-bar-fill: " + GOLDEN_YELLOW + ";");
                });

                capSeries.getData().add(dCap);
                occSeries.getData().add(dOcc);
            }
        } catch (Exception e) {
            System.out.println("Campus chart error: " + e.getMessage());
        }

        campusCapacityBarChart.getData().addAll(capSeries, occSeries);

        Map<String, String> colors = new LinkedHashMap<>();
        colors.put("Total Capacity", NAVY_BLUE);
        colors.put("Current Occupants", GOLDEN_YELLOW);
        syncLegendColors(campusCapacityBarChart, colors);
    }

    // توحيد ألوان قطع PieChart مع دوائر المفتاح السفلي (Legend)
    private void applyPieColorsAndLegend(PieChart chart, Map<String, String> colorMap) {
        for (PieChart.Data d : chart.getData()) {
            String hex = colorMap.get(d.getName());
            if (hex != null) {
                if (d.getNode() != null) {
                    d.getNode().setStyle("-fx-pie-color: " + hex + ";");
                }
                d.nodeProperty().addListener((o, ov, nv) -> {
                    if (nv != null) nv.setStyle("-fx-pie-color: " + hex + ";");
                });
            }
        }
        syncLegendColors(chart, colorMap);
    }

    // توحيد ألوان رموز المفتاح السفلي (Legend) لأي رسم بياني
    private void syncLegendColors(Chart chart, Map<String, String> colorMap) {
        Platform.runLater(() -> {
            for (Node node : chart.lookupAll(".chart-legend-item")) {
                if (node instanceof Label lbl && lbl.getGraphic() != null) {
                    String hex = colorMap.get(lbl.getText());
                    if (hex != null) {
                        lbl.getGraphic().setStyle("-fx-background-color: " + hex + ";");
                    }
                }
            }
        });
    }

    private VBox buildRepairAlertsCard() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: #F9FAFC; -fx-background-radius: 12; -fx-border-color: #E6E9EF; -fx-border-radius: 12;");

        Label title = new Label("🔧 Maintenance Alerts (Needs Repair)");
        title.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        repairTable = new TableView<>();
        repairTable.setPrefHeight(180);
        repairTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<MaintenanceAlert, String> cBld = new TableColumn<>("Building / Unit");
        cBld.setCellValueFactory(c -> c.getValue().locationProperty());

        TableColumn<MaintenanceAlert, String> cItem = new TableColumn<>("Item");
        cItem.setCellValueFactory(c -> c.getValue().titleProperty());

        TableColumn<MaintenanceAlert, String> cDesc = new TableColumn<>("Details");
        cDesc.setCellValueFactory(c -> c.getValue().detailsProperty());

        repairTable.getColumns().addAll(cBld, cItem, cDesc);
        card.getChildren().addAll(title, repairTable);
        return card;
    }

    private void loadRepairAlerts() {
        ObservableList<MaintenanceAlert> items = FXCollections.observableArrayList();
        String sql = "SELECT f.\"title\", f.\"description\", hu.\"unitNumber\", b.\"buildingName\" " +
                     "FROM unistay.\"FACILITY_AND_CONDITION\" f " +
                     "JOIN unistay.\"HOUSING_UNIT\" hu ON f.\"unitId\" = hu.\"unitId\" " +
                     "JOIN unistay.\"BUILDING\" b ON hu.\"buildingId\" = b.\"buildingId\" " +
                     "WHERE f.\"itemCondition\" = 'Needs Repair'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                items.add(new MaintenanceAlert(
                        rs.getString("buildingName") + " (" + rs.getString("unitNumber") + ")",
                        rs.getString("title"),
                        rs.getString("description") != null ? rs.getString("description") : "Requires inspection"
                ));
            }
        } catch (Exception e) {
            System.out.println("Repair alerts error: " + e.getMessage());
        }
        repairTable.setItems(items);
        lblAlertsVal.setText(String.valueOf(items.size()));
    }

    private VBox buildLeaseExpiryCard() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: #F9FAFC; -fx-background-radius: 12; -fx-border-color: #E6E9EF; -fx-border-radius: 12;");

        Label title = new Label("📅 Active Tenancy Contracts Timeline");
        title.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        expiryTable = new TableView<>();
        expiryTable.setPrefHeight(180);
        expiryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<LeaseExpiryAlert, String> cLease = new TableColumn<>("Lease #");
        cLease.setCellValueFactory(c -> c.getValue().leaseNumberProperty());

        TableColumn<LeaseExpiryAlert, String> cStu = new TableColumn<>("Student");
        cStu.setCellValueFactory(c -> c.getValue().studentNameProperty());

        TableColumn<LeaseExpiryAlert, String> cEnd = new TableColumn<>("End Date");
        cEnd.setCellValueFactory(c -> c.getValue().endDateProperty());

        expiryTable.getColumns().addAll(cLease, cStu, cEnd);
        card.getChildren().addAll(title, expiryTable);
        return card;
    }

    private void loadActiveLeasesOverview() {
        ObservableList<LeaseExpiryAlert> list = FXCollections.observableArrayList();
        String sql = "SELECT ta.\"leaseNumber\", ta.\"endDate\", s.\"firstName\", s.\"lastName\" " +
                     "FROM unistay.\"TENANCY_AGREEMENT\" ta " +
                     "JOIN unistay.\"STUDENT\" s ON ta.\"studentId\" = s.\"studentId\" " +
                     "WHERE ta.\"status\" = 'ACTIVE' ORDER BY ta.\"endDate\" ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                list.add(new LeaseExpiryAlert(
                        rs.getString("leaseNumber"),
                        rs.getString("firstName") + " " + rs.getString("lastName"),
                        rs.getDate("endDate").toString()
                ));
            }
        } catch (Exception e) {
            System.out.println("Lease overview error: " + e.getMessage());
        }
        expiryTable.setItems(list);
    }

    // =====================================================
    // دوال مساعدة للتصميم والطباعة
    // =====================================================
    private VBox createKpiCard(String icon, String title, Label valueLabel, String accentColor) {
        VBox card = new VBox(6);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle(
                "-fx-background-color: #F8FAFC;" +
                "-fx-background-radius: 12;" +
                "-fx-border-color: " + accentColor + ";" +
                "-fx-border-width: 0 0 0 4;" +
                "-fx-border-radius: 12;"
        );

        Label lblTop = new Label(icon + "  " + title);
        lblTop.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #64748B;");

        valueLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        card.getChildren().addAll(lblTop, valueLabel);
        return card;
    }

    private VBox wrapChartCard(Chart chart) {
        chart.setStyle(
                "-fx-font-family: 'Montserrat'; -fx-font-size: 12px;" +
                "CHART_COLOR_1: " + NAVY_BLUE + ";" +
                "CHART_COLOR_2: " + GOLDEN_YELLOW + ";" +
                "CHART_COLOR_3: " + TEAL_COLOR + ";" +
                "CHART_COLOR_4: #2E86C1;"
        );
        VBox wrapper = new VBox(chart);
        wrapper.setPadding(new Insets(12));
        wrapper.setStyle("-fx-background-color: #F9FAFC; -fx-background-radius: 12; -fx-border-color: #E6E9EF; -fx-border-radius: 12;");
        return wrapper;
    }

    private Button createActionBtn(String text, String bg, String fg) {
        Button b = new Button(text);
        b.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-font-weight: bold; " +
                   "-fx-background-color: " + bg + "; -fx-text-fill: " + fg + "; " +
                   "-fx-padding: 9 16; -fx-background-radius: 8; -fx-cursor: hand;");
        return b;
    }

    private void printReport() {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(this.getScene().getWindow())) {
            boolean ok = job.printPage(this);
            if (ok) {
                job.endJob();
                Alert a = new Alert(Alert.AlertType.INFORMATION, "Analytical report sent to printer / PDF successfully!");
                a.setHeaderText(null);
                a.showAndWait();
            }
        }
    }

    // =====================================================
    // نماذج الجداول الفرعية
    // =====================================================
    public static class MaintenanceAlert {
        private final SimpleStringProperty location, title, details;
        public MaintenanceAlert(String location, String title, String details) {
            this.location = new SimpleStringProperty(location);
            this.title = new SimpleStringProperty(title);
            this.details = new SimpleStringProperty(details);
        }
        public SimpleStringProperty locationProperty() { return location; }
        public SimpleStringProperty titleProperty() { return title; }
        public SimpleStringProperty detailsProperty() { return details; }
    }

    public static class LeaseExpiryAlert {
        private final SimpleStringProperty leaseNumber, studentName, endDate;
        public LeaseExpiryAlert(String leaseNumber, String studentName, String endDate) {
            this.leaseNumber = new SimpleStringProperty(leaseNumber);
            this.studentName = new SimpleStringProperty(studentName);
            this.endDate = new SimpleStringProperty(endDate);
        }
        public SimpleStringProperty leaseNumberProperty() { return leaseNumber; }
        public SimpleStringProperty studentNameProperty() { return studentName; }
        public SimpleStringProperty endDateProperty() { return endDate; }
    }
    private void generateJasperPaymentReport() {

    try (
        Connection conn = DBConnection.getConnection();
        InputStream reportStream =
                getClass().getResourceAsStream("/reports/payments_report.jrxml")
    ) {

        if (reportStream == null) {
            throw new RuntimeException("payments_report.jrxml not found");
        }

        JasperReport jasperReport =
                JasperCompileManager.compileReport(reportStream);

        JasperPrint jasperPrint =
                JasperFillManager.fillReport(
                        jasperReport,
                        new java.util.HashMap<>(),
                        conn
                );

        File outputFile =
                new File("UniStay_Payment_Report.pdf");

        JasperExportManager.exportReportToPdfFile(
                jasperPrint,
                outputFile.getAbsolutePath()
        );

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION,
                "JasperReport generated successfully:\n"
                        + outputFile.getAbsolutePath()
        );

        alert.setHeaderText("Report Created");
        alert.showAndWait();

        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(outputFile);
        }

    } catch (Exception ex) {

        ex.printStackTrace();

        Alert alert = new Alert(
                Alert.AlertType.ERROR,
                "Could not generate JasperReport.\n"
                        + ex.getMessage()
        );

        alert.setHeaderText("JasperReport Error");
        alert.showAndWait();
    }
}
}