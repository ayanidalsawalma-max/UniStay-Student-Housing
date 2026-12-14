package unistay;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginScreen extends Application {

    // نفس ألوان التصميم القديم
    private final String NAVY_BLUE = "#092F50";
    private final String GOLDEN_YELLOW = "#D9AD3D";

    @Override
    public void start(Stage primaryStage) {

        StackPane root = new StackPane();

        // ==========================================
        // Background
        // ==========================================
        try {
            InputStream bgStream =
                    getClass().getResourceAsStream("/housing.jpg");

            if (bgStream != null) {
                ImageView bgView =
                        new ImageView(new Image(bgStream));

                bgView.fitWidthProperty()
                        .bind(primaryStage.widthProperty());

                bgView.fitHeightProperty()
                        .bind(primaryStage.heightProperty());

                bgView.setPreserveRatio(false);

                root.getChildren().add(bgView);
            }

        } catch (Exception e) {
            System.out.println("Housing image not found");
        }

        // ==========================================
        // Login Box
        // ==========================================
        VBox loginBox = new VBox(15);

        loginBox.setAlignment(Pos.CENTER);

        loginBox.setMaxWidth(380);
        loginBox.setMaxHeight(540);

        loginBox.setStyle(
                "-fx-background-color: rgba(255,255,255,0.96);" +
                "-fx-padding: 40;" +
                "-fx-background-radius: 20;"
        );

        DropShadow shadow =
                new DropShadow(
                        20,
                        Color.color(0, 0, 0, 0.30)
                );

        loginBox.setEffect(shadow);

        // ==========================================
        // Logo
        // ==========================================
        try {
            InputStream logoStream =
                    getClass().getResourceAsStream(
                            "/assets/logo.png"
                    );

            if (logoStream != null) {

                ImageView logoView =
                        new ImageView(
                                new Image(logoStream)
                        );

                logoView.setFitWidth(190);
                logoView.setPreserveRatio(true);
                logoView.setSmooth(true);

                loginBox.getChildren().add(
                        logoView
                );
            }

        } catch (Exception e) {
            System.out.println("Logo not found");
        }

        // ==========================================
        // Titles
        // ==========================================
        Label welcomeLbl =
                new Label("Welcome Back");

        welcomeLbl.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-font-size: 22px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: " + NAVY_BLUE + ";"
        );

        Label subLbl =
                new Label("Login to your account");

        subLbl.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #999999;"
        );

        // ==========================================
        // Username
        // ==========================================
        TextField userField =
                new TextField();

        userField.setPromptText("Username");

        userField.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-font-size: 14px;" +
                "-fx-padding: 12;" +
                "-fx-background-color: #FAFAFA;" +
                "-fx-background-radius: 8;" +
                "-fx-border-radius: 8;" +
                "-fx-border-color: #D9D9D9;"
        );

        // ==========================================
        // Password
        // ==========================================
        PasswordField passField =
                new PasswordField();

        passField.setPromptText("Password");

        passField.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-font-size: 14px;" +
                "-fx-padding: 12;" +
                "-fx-background-color: #FAFAFA;" +
                "-fx-background-radius: 8;" +
                "-fx-border-radius: 8;" +
                "-fx-border-color: #D9D9D9;"
        );

        // ==========================================
        // Message
        // ==========================================
        Label messageLabel =
                new Label();

        messageLabel.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-text-fill: red;" +
                "-fx-font-size: 12px;"
        );

        // ==========================================
        // Login Button
        // ==========================================
        Button loginBtn =
                new Button("Login");

        loginBtn.setPrefWidth(280);

        loginBtn.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-background-color: " + NAVY_BLUE + ";" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-font-size: 15px;" +
                "-fx-padding: 12;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;"
        );

        loginBtn.setOnMouseEntered(e ->
                loginBtn.setStyle(
                        "-fx-font-family: 'Montserrat';" +
                        "-fx-background-color: " + GOLDEN_YELLOW + ";" +
                        "-fx-text-fill: " + NAVY_BLUE + ";" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 15px;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 8;" +
                        "-fx-cursor: hand;"
                )
        );

        loginBtn.setOnMouseExited(e ->
                loginBtn.setStyle(
                        "-fx-font-family: 'Montserrat';" +
                        "-fx-background-color: " + NAVY_BLUE + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 15px;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 8;" +
                        "-fx-cursor: hand;"
                )
        );

        
        // ==========================================
        // Login Database Logic
        // ==========================================
        loginBtn.setOnAction(e -> {

            String username =
                    userField.getText();

            String password =
                    passField.getText();

            if (
                    username.isEmpty()
                    ||
                    password.isEmpty()
            ) {

                messageLabel.setStyle(
                        "-fx-text-fill: red;"
                );

                messageLabel.setText(
                        "Please fill all fields!"
                );

                return;
            }

            try {

                Connection conn =
                        DBConnection.getConnection();

                String query =
                        "SELECT * FROM unistay.\"STAFF\" " +
                        "WHERE \"username\" = ? " +
                        "AND \"passwordHash\" = md5(?)";

                PreparedStatement pst =
                        conn.prepareStatement(query);

                pst.setString(
                        1,
                        username
                );

                pst.setString(
                        2,
                        password
                );

                ResultSet rs =
                        pst.executeQuery();

                if (rs.next()) {

                    String fName =
                            rs.getString(
                                    "firstName"
                            );

                    String lName =
                            rs.getString(
                                    "lastName"
                            );

                    String position =
                            rs.getString(
                                    "position"
                            );

                    DashboardScreen dashboard =
                            new DashboardScreen(
                                    fName,
                                    lName,
                                    position
                            );

                    Stage dashboardStage =
                            new Stage();

                    dashboard.start(
                            dashboardStage
                    );

                    primaryStage.close();

                } else {

                    messageLabel.setStyle(
                            "-fx-text-fill: red;"
                    );

                    messageLabel.setText(
                            "Invalid username or password."
                    );
                }

                conn.close();

            } catch (Exception ex) {

                messageLabel.setStyle(
                        "-fx-text-fill: red;"
                );

                messageLabel.setText(
                        "Database Error: "
                        +
                        ex.getMessage()
                );
            }
        });

        // ==========================================
        // Add Items
        // ==========================================
        loginBox.getChildren().addAll(
                welcomeLbl,
                subLbl,
                userField,
                passField,
                loginBtn,
               messageLabel
        );

        // الشاشة تظهر مباشرة
        loginBox.setVisible(false);
        loginBox.setOpacity(1.0);

        root.getChildren().add(
                loginBox
        );
Button enterBtn = new Button("Enter UniStay");
        enterBtn.setTranslateY(120);
        enterBtn.setStyle(
                "-fx-font-family: 'Montserrat';" +
                "-fx-background-color: #092F50;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 14 45;" +
                "-fx-background-radius: 10;" +
                "-fx-cursor: hand;"
        );

        enterBtn.setOnAction(e -> {
        enterBtn.setVisible(false);
        loginBox.setVisible(true);
        });

        root.getChildren().add(enterBtn);
        // ==========================================
        // Scene
        // ==========================================
        Scene scene =
                new Scene(
                        root,
                        900,
                        600
                );

        primaryStage.setTitle(
                "UniStay - An-Najah Housing"
        );

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(
            String[] args
    ) {
        launch(args);
    }
}