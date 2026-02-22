import java.sql.*;

public class CreateRepo {

    public static void createRepository(String repoName, int ownerId) {

        try (Connection con = DatabaseUtil.getConnection()) {

            con.setAutoCommit(false);

            // 1️⃣ Get repo_id from sequence
            int repoId = getNextVal(con, "repo_seq");

            // 2️⃣ Insert Repository
            PreparedStatement psRepo = con.prepareStatement(
                "INSERT INTO REPOSITORIES VALUES (?, ?, ?, 'N', SYSDATE)");
            psRepo.setInt(1, repoId);
            psRepo.setString(2, repoName);
            psRepo.setInt(3, ownerId);
            psRepo.executeUpdate();

            // 3️⃣ Add Owner as ADMIN
            PreparedStatement psCollab = con.prepareStatement(
                "INSERT INTO COLLABORATORS VALUES (?, ?, 'ADMIN')");
            psCollab.setInt(1, repoId);
            psCollab.setInt(2, ownerId);
            psCollab.executeUpdate();

            // 4️⃣ Create Root Tree
            int rootTreeId = getNextVal(con, "tree_seq");

            PreparedStatement psTree = con.prepareStatement(
                "INSERT INTO TREES VALUES (?, ?)");
            psTree.setInt(1, rootTreeId);
            psTree.setInt(2, repoId);
            psTree.executeUpdate();

            // 5️⃣ Create Initial Commit
            int commitId = getNextVal(con, "commit_seq");

            PreparedStatement psCommit = con.prepareStatement(
                "INSERT INTO COMMITS VALUES (?, ?, ?, ?, SYSDATE, ?)");
            psCommit.setInt(1, commitId);
            psCommit.setInt(2, repoId);
            psCommit.setInt(3, ownerId);
            psCommit.setString(4, "Initial commit");
            psCommit.setInt(5, rootTreeId);
            psCommit.executeUpdate();

            // 6️⃣ Create main branch
            int branchId = getNextVal(con, "branch_seq");

            PreparedStatement psBranch = con.prepareStatement(
                "INSERT INTO BRANCHES VALUES (?, ?, 'main', ?, SYSDATE)");
            psBranch.setInt(1, branchId);
            psBranch.setInt(2, repoId);
            psBranch.setInt(3, commitId);
            psBranch.executeUpdate();

            con.commit();

            System.out.println("Repository created successfully with ID: " + repoId);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 🔹 Helper method to fetch sequence value
    private static int getNextVal(Connection con, String sequenceName) throws SQLException {

        String sql = "SELECT " + sequenceName + ".NEXTVAL FROM dual";
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            rs.next();
            return rs.getInt(1);
        }
    }
}