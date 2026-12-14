package unistay;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DBConnection {

    private static final String URL =
            "jdbc:postgresql://localhost:5432/student_housing_db";

    private static final String USER = "alaasawalma";

    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {

        Connection connection =
                DriverManager.getConnection(URL, USER, PASSWORD);

        try (Statement statement = connection.createStatement()) {

            statement.execute(
                    "SET search_path TO unistay, public"
            );
        }

        return connection;
    }
}