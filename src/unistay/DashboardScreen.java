package unistay;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class DashboardScreen {

    private final String NAVY_BLUE = "#10223E";
    private final String GOLDEN_YELLOW = "#F2C94C";
    private final String LIGHT_GRAY = "#F3F5F8";

    private String username;
    private String firstName;
    private String lastName;
    private String position;

    private BorderPane root;
    private VBox mainContentWrapper;
    private Label topTitleLabel;
    private Label topSubtitleLabel;
    private List<Button> navButtons = new ArrayList<>();

    private Button btnDashboard;
    private Button btnProperties;
    private Button btnStudents;
    private Button btnContracts;
    private Button btnPayments;
    private Button btnReports;
    private Button btnSettings;

    public DashboardScreen(String firstName, String lastName, String position) {
        this("", firstName, lastName, position);
    }

    public DashboardScreen(String username, String firstName, String lastName, String position) {
        this.username = (username == null || username.isEmpty())
                ? firstName.toLowerCase() + "_" + Character.toLowerCase(lastName.charAt(0))
                : username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.position = position;
    }

    public void start(Stage stage) {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + LIGHT_GRAY + ";");

        // ==========================================
        // 1. القائمة الجانبية (Sidebar)
        // ==========================================
        VBox sidebar = new VBox(6);
        sidebar.setPadding(new Insets(18, 15, 18, 15));
        sidebar.setPrefWidth(235);
        sidebar.setStyle("-fx-background-color: " + NAVY_BLUE + ";");
        sidebar.setAlignment(Pos.TOP_CENTER);

        try {
            InputStream logoStream = getClass().getResourceAsStream("/appLogo.png");
            if (logoStream != null) {
                ImageView logoView = new ImageView(new Image(logoStream));
                logoView.setFitWidth(115);
                logoView.setPreserveRatio(true);
                logoView.setStyle("-fx-cursor: hand;");

                logoView.setOnMouseClicked(e -> {
                    btnDashboard.fire();
                });
                VBox.setMargin(logoView, new Insets(0, 0, 15, 0));
                sidebar.getChildren().add(logoView);
            }
        } catch (Exception e) {
            System.out.println("appLogo.png not found");
        }

        btnDashboard = createSidebarButton("🏠   Dashboard", true);
        btnProperties = createSidebarButton("🏢   Properties", false);
        btnStudents = createSidebarButton("🎓   Students", false);
        btnContracts = createSidebarButton("📄   Contracts", false);
        btnPayments = createSidebarButton("💳   Payments", false);
        btnReports = createSidebarButton("📊   Reports", false);
        btnSettings = createSidebarButton("⚙️   Settings", false);

        navButtons.add(btnDashboard);
        sidebar.getChildren().add(btnDashboard);

        if (position.equalsIgnoreCase("Manager")) {
            navButtons.addAll(List.of(btnProperties, btnStudents, btnContracts, btnPayments, btnReports, btnSettings));
            sidebar.getChildren().addAll(btnProperties, btnStudents, btnContracts, btnPayments, btnReports, btnSettings);
        } else if (position.equalsIgnoreCase("Admin")) {
            navButtons.addAll(List.of(btnProperties, btnStudents, btnContracts, btnPayments));
            sidebar.getChildren().addAll(btnProperties, btnStudents, btnContracts, btnPayments);
        } else if (position.equalsIgnoreCase("Inspector")) {
            navButtons.addAll(List.of(btnProperties, btnStudents));
            sidebar.getChildren().addAll(btnProperties, btnStudents);
        } else if (position.equalsIgnoreCase("Agent")) {
            navButtons.addAll(List.of(btnStudents, btnContracts));
            sidebar.getChildren().addAll(btnStudents, btnContracts);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button btnLogout = new Button("🚪   Logout");
        btnLogout.setPrefWidth(205);
        btnLogout.setAlignment(Pos.CENTER_LEFT);
        btnLogout.setPadding(new Insets(10, 0, 10, 25));
        String logoutDefault = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-font-weight: bold; -fx-background-color: transparent; -fx-text-fill: #FF7675; -fx-cursor: hand; -fx-background-radius: 10;";
        String logoutHover = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-font-weight: bold; -fx-background-color: #E74C3C; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 10;";
        btnLogout.setStyle(logoutDefault);
        btnLogout.setOnMouseEntered(e -> btnLogout.setStyle(logoutHover));
        btnLogout.setOnMouseExited(e -> btnLogout.setStyle(logoutDefault));

        btnLogout.setOnAction(e -> {
            stage.close();
            try {
                new LoginScreen().start(new Stage());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        sidebar.getChildren().addAll(spacer, btnLogout);

        // ==========================================
        // 2. الشريط العلوي (Top Header Bar)
        // ==========================================
        HBox topHeader = new HBox();
        topHeader.setPadding(new Insets(16, 35, 16, 35));
        topHeader.setAlignment(Pos.CENTER_LEFT);
        topHeader.setStyle("-fx-background-color: white; -fx-border-color: #E6E9EF; -fx-border-width: 0 0 1 0;");

        topTitleLabel = new Label("Dashboard");
        topTitleLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        topSubtitleLabel = new Label("UniStay Student Housing Management System");
        topSubtitleLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-text-fill: #7F8C8D;");

        VBox titleBox = new VBox(3, topTitleLabel, topSubtitleLabel);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        StackPane avatarPane = new StackPane();
        Circle avatarCircle = new Circle(20, Color.web(GOLDEN_YELLOW));
        String initialStr = (firstName != null && !firstName.isEmpty()) ? firstName.substring(0, 1).toUpperCase() : "U";
        Label initialLabel = new Label(initialStr);
        initialLabel.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");
        avatarPane.getChildren().addAll(avatarCircle, initialLabel);

        Label userFullNameLbl = new Label(firstName + " " + lastName);
        userFullNameLbl.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        Label userRoleLbl = new Label(position);
        userRoleLbl.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 11px; -fx-text-fill: #7F8C8D;");

        VBox userInfoBox = new VBox(2, userFullNameLbl, userRoleLbl);
        userInfoBox.setAlignment(Pos.CENTER_LEFT);

        HBox profileBox = new HBox(12, avatarPane, userInfoBox);
        profileBox.setAlignment(Pos.CENTER_RIGHT);

        topHeader.getChildren().addAll(titleBox, headerSpacer, profileBox);

        // ==========================================
        // 3. منطقة المحتوى المتغيرة (SPA Center)
        // ==========================================
        mainContentWrapper = new VBox();
        mainContentWrapper.setPadding(new Insets(25, 35, 35, 35));
        mainContentWrapper.setStyle("-fx-background-color: " + LIGHT_GRAY + ";");

        ScrollPane scrollPane = new ScrollPane(mainContentWrapper);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: " + LIGHT_GRAY + "; -fx-background-color: " + LIGHT_GRAY + "; -fx-border-color: transparent;");

        VBox rightSection = new VBox(topHeader, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        root.setLeft(sidebar);
        root.setCenter(rightSection);

        showDashboardHome();

        // ==========================================
        // 4. ربط أزرار القائمة الجانبية بالواجهات الكاملة
        // ==========================================
        btnDashboard.setOnAction(e -> {
            setActiveButton(btnDashboard, "Dashboard", "UniStay Student Housing Management System");
            showDashboardHome();
        });

        btnProperties.setOnAction(e -> {
            setActiveButton(btnProperties, "Properties", "Manage Buildings, Housing Units, Rooms & Facilities");
            setCenterContent(new PropertiesPanel());
        });

        btnStudents.setOnAction(e -> {
            setActiveButton(btnStudents, "Students", "Manage Registered Students & Profiles");
            setCenterContent(new StudentsPanel());
        });

        btnContracts.setOnAction(e -> {
            setActiveButton(btnContracts, "Contracts", "Manage Owner Agreements, Housing Requests & Student Leases");
            setCenterContent(new ContractsPanel(username));
        });

        btnPayments.setOnAction(e -> {
            setActiveButton(btnPayments, "Payments", "Track Rent Receipts, Deposits, Refunds & Owner Payouts");
            setCenterContent(new PaymentsPanel(username));
        });

        btnReports.setOnAction(e -> {
            setActiveButton(btnReports, "Reports", "Occupancy Analytics, Financial Charts & Maintenance Alerts");
            setCenterContent(new ReportsPanel());
        });

        btnSettings.setOnAction(e -> {
            setActiveButton(btnSettings, "Settings", "Manage Staff Accounts, Roles & Access Control");
            setCenterContent(new SettingsPanel(username));
        });

        Scene scene = new Scene(root, 1180, 700);
        stage.setTitle("UniStay - Dashboard");
        stage.setScene(scene);
        stage.show();
    }

    // ==========================================
    // الواجهة الرئيسية للداشبورد
    // ==========================================
    private void showDashboardHome() {
        VBox homeContent = new VBox(25);

        VBox welcomeBanner = new VBox(8);
        welcomeBanner.setPadding(new Insets(28, 32, 28, 32));
        welcomeBanner.setStyle(
                "-fx-background-color: linear-gradient(to right, " + NAVY_BLUE + ", #1C4E6C);" +
                "-fx-background-radius: 14;"
        );
        welcomeBanner.setEffect(new DropShadow(12, Color.color(0, 0, 0, 0.12)));

        HBox welcomeTitleRow = new HBox();
        Label lblWelcomePrefix = new Label("Welcome back, ");
        lblWelcomePrefix.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label lblWelcomeName = new Label(firstName + " " + lastName);
        lblWelcomeName.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: " + GOLDEN_YELLOW + ";");

        welcomeTitleRow.getChildren().addAll(lblWelcomePrefix, lblWelcomeName);

        Label lblBannerSub = new Label("Manage UniStay housing services from one place.");
        lblBannerSub.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-text-fill: #D6E0EB;");

        welcomeBanner.getChildren().addAll(welcomeTitleRow, lblBannerSub);

        HBox statsRow = new HBox(18);
        statsRow.setAlignment(Pos.CENTER);

        int ownersCount = getTableCount("unistay.\"OWNER\"");
        int buildingsCount = getTableCount("unistay.\"BUILDING\"");
        int studentsCount = getTableCount("unistay.\"STUDENT\"");
        int agreementsCount = getTableCount("unistay.\"TENANCY_AGREEMENT\"");
        int transactionsCount = getTableCount("unistay.\"PAYMENT_TRANSACTION\"");

        VBox cardOwners = createStatCard("👥", String.valueOf(ownersCount), "Registered Owners");
        VBox cardBuildings = createStatCard("🏢", String.valueOf(buildingsCount), "Buildings");
        VBox cardStudents = createStatCard("🎓", String.valueOf(studentsCount), "Students");
        VBox cardAgreements = createStatCard("📄", String.valueOf(agreementsCount), "Tenancy Agreements");
        VBox cardTransactions = createStatCard("💳", String.valueOf(transactionsCount), "Transactions");

        HBox.setHgrow(cardOwners, Priority.ALWAYS);
        HBox.setHgrow(cardBuildings, Priority.ALWAYS);
        HBox.setHgrow(cardStudents, Priority.ALWAYS);
        HBox.setHgrow(cardAgreements, Priority.ALWAYS);
        HBox.setHgrow(cardTransactions, Priority.ALWAYS);

        statsRow.getChildren().addAll(cardOwners, cardBuildings, cardStudents, cardAgreements, cardTransactions);

        HBox bottomSection = new HBox(22);
        bottomSection.setAlignment(Pos.TOP_LEFT);

        VBox quickAccessCard = new VBox(14);
        quickAccessCard.setPadding(new Insets(24));
        quickAccessCard.setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        quickAccessCard.setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));
        HBox.setHgrow(quickAccessCard, Priority.ALWAYS);

        Label lblQuickTitle = new Label("Quick Access");
        lblQuickTitle.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        Button qaStudents = createQuickAccessButton("Manage Students");
        qaStudents.setOnAction(e -> btnStudents.fire());

        Button qaBuildings = createQuickAccessButton("Manage Buildings");
        qaBuildings.setOnAction(e -> btnProperties.fire());

        Button qaContracts = createQuickAccessButton("Manage Contracts");
        qaContracts.setOnAction(e -> btnContracts.fire());

        Button qaPayments = createQuickAccessButton("View Payments");
        qaPayments.setOnAction(e -> btnPayments.fire());

        quickAccessCard.getChildren().addAll(lblQuickTitle, qaStudents, qaBuildings, qaContracts, qaPayments);

        VBox accountCard = new VBox(14);
        accountCard.setPadding(new Insets(24));
        accountCard.setPrefWidth(290);
        accountCard.setStyle("-fx-background-color: white; -fx-background-radius: 14;");
        accountCard.setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.05)));

        Label lblAccTitle = new Label("Account Information");
        lblAccTitle.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        Label lblUserHeader = new Label("User:");
        lblUserHeader.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        Label lblUserValue = new Label(username);
        lblUserValue.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-text-fill: #555555;");

        Label lblPosHeader = new Label("Position:");
        lblPosHeader.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #2C3E50;");
        Label lblPosValue = new Label(position);
        lblPosValue.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-text-fill: #555555;");

        VBox userBlock = new VBox(2, lblUserHeader, lblUserValue);
        VBox posBlock = new VBox(2, lblPosHeader, lblPosValue);

        accountCard.getChildren().addAll(lblAccTitle, userBlock, posBlock);

        bottomSection.getChildren().addAll(quickAccessCard, accountCard);

        homeContent.getChildren().addAll(welcomeBanner, statsRow, bottomSection);
        setCenterContent(homeContent);
    }

    private int getTableCount(String tableName) {
        String query = "SELECT COUNT(*) FROM " + tableName;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(query);
             ResultSet rs = pst.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception e) {
            System.out.println("Error counting " + tableName + ": " + e.getMessage());
        }
        return 0;
    }

    private VBox createStatCard(String iconText, String countValue, String labelText) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(20, 18, 20, 18));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;" +
                "-fx-border-color: " + GOLDEN_YELLOW + ";" +
                "-fx-border-width: 0 0 3 0;" +
                "-fx-border-radius: 12;"
        );
        card.setEffect(new DropShadow(8, Color.color(0, 0, 0, 0.05)));

        Label lblIcon = new Label(iconText);
        lblIcon.setStyle("-fx-font-size: 24px;");

        Label lblNumber = new Label(countValue);
        lblNumber.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";");

        Label lblDesc = new Label(labelText);
        lblDesc.setStyle("-fx-font-family: 'Montserrat'; -fx-font-size: 12px; -fx-text-fill: #7F8C8D;");

        card.getChildren().addAll(lblIcon, lblNumber, lblDesc);
        return card;
    }

    private Button createQuickAccessButton(String title) {
        Button btn = new Button(title);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(14, 18, 14, 18));

        String normal = "-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";" +
                        "-fx-background-color: #F7F9FC; -fx-background-radius: 8; -fx-border-color: " + GOLDEN_YELLOW + ";" +
                        "-fx-border-width: 0 0 0 4; -fx-border-radius: 8; -fx-cursor: hand;";
        String hover = "-fx-font-family: 'Montserrat'; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + NAVY_BLUE + ";" +
                       "-fx-background-color: #EEF2F8; -fx-background-radius: 8; -fx-border-color: " + NAVY_BLUE + ";" +
                       "-fx-border-width: 0 0 0 4; -fx-border-radius: 8; -fx-cursor: hand;";

        btn.setStyle(normal);
        btn.setOnMouseEntered(e -> btn.setStyle(hover));
        btn.setOnMouseExited(e -> btn.setStyle(normal));
        return btn;
    }

    private Button createSidebarButton(String text, boolean isActive) {
        Button btn = new Button(text);
        btn.setPrefWidth(205);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(10, 0, 10, 25));

        String defaultStyle = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 10;";
        String activeStyle = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-background-color: " + GOLDEN_YELLOW + "; -fx-text-fill: " + NAVY_BLUE + "; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 10;";

        btn.setStyle(isActive ? activeStyle : defaultStyle);
        return btn;
    }

    private void setActiveButton(Button activeBtn, String title, String subtitle) {
        String defaultStyle = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-background-color: transparent; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 10;";
        String activeStyle = "-fx-font-family: 'Montserrat'; -fx-font-size: 14px; -fx-background-color: " + GOLDEN_YELLOW + "; -fx-text-fill: " + NAVY_BLUE + "; -fx-font-weight: bold; -fx-cursor: hand; -fx-background-radius: 10;";

        for (Button b : navButtons) {
            b.setStyle(b == activeBtn ? activeStyle : defaultStyle);
        }
        topTitleLabel.setText(title);
        topSubtitleLabel.setText(subtitle);
    }

    public void setCenterContent(Node node) {
        mainContentWrapper.getChildren().setAll(node);
    }
}