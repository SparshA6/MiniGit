import java.sql.*;

public class CreateUser {

    public static int createUser(String username,
                                 String email,
                                 String passwordHash) {

        try (Connection con = DatabaseUtil.getConnection()) {

            con.setAutoCommit(false);

            // 1️⃣ Get next user_id from sequence
            int userId = getNextVal(con, "user_seq");

            // 2️⃣ Insert user
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO USERS VALUES (?, ?, ?, ?, SYSDATE)");

            ps.setInt(1, userId);
            ps.setString(2, username);
            ps.setString(3, email);
            ps.setString(4, passwordHash);

            ps.executeUpdate();

            con.commit();

            System.out.println("User created with ID: " + userId);

            return userId;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return -1;
    }

    // 🔹 Helper method to get sequence value
    private static int getNextVal(Connection con, String sequenceName)
            throws SQLException {

        String sql = "SELECT " + sequenceName + ".NEXTVAL FROM dual";

        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            rs.next();
            return rs.getInt(1);
        }
    }
}