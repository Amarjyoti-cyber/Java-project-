import java.sql.Connection;

public class testConnection {

    public static void main(String[] args) {

        Connection con = DbConnection.getConnection();

        if (con != null) {
            System.out.println("JDBC Connection Successful!");
        } else {
            System.out.println("Connection Failed!");
        }
    }
}