import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {

    private static final String URL =
        "jdbc:mysql://localhost:3306/campus_lost_found";

    private static final String USER = "root";

    private static final String PASSWORD = "amarjyoti18";

    public static Connection getConnection() {

        try {
            Connection connection = DriverManager.getConnection(
                URL, USER, PASSWORD
            );

            System.out.println("Database Connected Successfully!");

            return connection;

        } catch (SQLException e) {

            System.out.println("Database Connection Failed!");
            e.printStackTrace();

            return null;
        }
    }
}