import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class TestConnection {

    // Database credentials
    private static final String URL =
            "jdbc:oracle:thin:@localhost:1521/XEPDB1";
    private static final String USER = "minigit";
    private static final String PASSWORD = "minigit";

    public static void main(String[] args) {

        Connection con = null;

        try {
            // Load Oracle JDBC Driver (Optional for newer versions, but safe)
            Class.forName("oracle.jdbc.driver.OracleDriver");

            // Establish connection
            con = DriverManager.getConnection(URL, USER, PASSWORD);

            System.out.println("Connected to Oracle successfully!");

        } catch (ClassNotFoundException e) {
            System.out.println("Oracle JDBC Driver not found!");
            e.printStackTrace();

        } catch (SQLException e) {
            System.out.println("Database connection failed!");
            e.printStackTrace();

        } finally {
            // Close connection safely
            if (con != null) {
                try {
                    con.close();
                    System.out.println("Connection closed.");
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}