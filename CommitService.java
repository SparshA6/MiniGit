import java.sql.*;

public class CommitService {

    public static void commitFile(int repoId,
                                  String branchName,
                                  int authorId,
                                  String fileName,
                                  String content,
                                  String fileHash,
                                  String message) {

        try (Connection con = DatabaseUtil.getConnection()) {

            con.setAutoCommit(false);

            // 1️⃣ Check if blob already exists
            int blobId = getExistingBlob(con, fileHash);

            if (blobId == -1) {
                blobId = getNextVal(con, "blob_seq");

                PreparedStatement psBlob = con.prepareStatement(
                        "INSERT INTO BLOBS VALUES (?, ?, ?)");
                psBlob.setInt(1, blobId);
                psBlob.setString(2, content);
                psBlob.setString(3, fileHash);
                psBlob.executeUpdate();
            }

            // 2️⃣ Get current branch head commit
            PreparedStatement psHead = con.prepareStatement(
                    "SELECT head_commit_id FROM BRANCHES WHERE branch_name = ?");
            psHead.setString(1, branchName);
            ResultSet rsHead = psHead.executeQuery();
            rsHead.next();
            int currentCommitId = rsHead.getInt(1);

            // 3️⃣ Get root tree of current commit
            PreparedStatement psRoot = con.prepareStatement(
                    "SELECT root_tree_id FROM COMMITS WHERE commit_id = ?");
            psRoot.setInt(1, currentCommitId);
            ResultSet rsRoot = psRoot.executeQuery();
            rsRoot.next();
            int oldRootTreeId = rsRoot.getInt(1);

            // 4️⃣ Create new root tree
            int newRootTreeId = getNextVal(con, "tree_seq");

            PreparedStatement psNewTree = con.prepareStatement(
                    "INSERT INTO TREES VALUES (?, ?)");
            psNewTree.setInt(1, newRootTreeId);
            psNewTree.setInt(2, repoId);
            psNewTree.executeUpdate();

            // 5️⃣ Copy old tree entries (simple snapshot clone)
            PreparedStatement psCopy = con.prepareStatement(
                    "INSERT INTO TREE_ENTRIES " +
                    "SELECT ?, entry_type, blob_id, child_tree_id, entry_name " +
                    "FROM TREE_ENTRIES WHERE parent_tree_id = ?");
            psCopy.setInt(1, newRootTreeId);
            psCopy.setInt(2, oldRootTreeId);
            psCopy.executeUpdate();

            // 6️⃣ Insert or replace file entry
            PreparedStatement psDelete = con.prepareStatement(
                    "DELETE FROM TREE_ENTRIES WHERE parent_tree_id = ? AND entry_name = ?");
            psDelete.setInt(1, newRootTreeId);
            psDelete.setString(2, fileName);
            psDelete.executeUpdate();

            PreparedStatement psEntry = con.prepareStatement(
                    "INSERT INTO TREE_ENTRIES VALUES (?, 'BLOB', ?, NULL, ?)");
            psEntry.setInt(1, newRootTreeId);
            psEntry.setInt(2, blobId);
            psEntry.setString(3, fileName);
            psEntry.executeUpdate();

            // 7️⃣ Create new commit
            int newCommitId = getNextVal(con, "commit_seq");

            PreparedStatement psCommit = con.prepareStatement(
                    "INSERT INTO COMMITS VALUES (?, ?, ?, ?, SYSDATE, ?)");
            psCommit.setInt(1, newCommitId);
            psCommit.setInt(2, repoId);
            psCommit.setInt(3, authorId);
            psCommit.setString(4, message);
            psCommit.setInt(5, newRootTreeId);
            psCommit.executeUpdate();

            // 8️⃣ Insert parent relationship
            PreparedStatement psParent = con.prepareStatement(
                    "INSERT INTO COMMIT_PARENTS VALUES (?, ?)");
            psParent.setInt(1, newCommitId);
            psParent.setInt(2, currentCommitId);
            psParent.executeUpdate();

            // 9️⃣ Update branch pointer
            PreparedStatement psUpdate = con.prepareStatement(
                    "UPDATE BRANCHES SET head_commit_id = ? WHERE branch_name = ?");
            psUpdate.setInt(1, newCommitId);
            psUpdate.setString(2, branchName);
            psUpdate.executeUpdate();

            con.commit();

            System.out.println("Commit successful. Commit ID: " + newCommitId);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 🔹 Get sequence value
    private static int getNextVal(Connection con, String seq) throws SQLException {
        String sql = "SELECT " + seq + ".NEXTVAL FROM dual";
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // 🔹 Check for existing blob (deduplication)
    private static int getExistingBlob(Connection con, String fileHash) throws SQLException {

        PreparedStatement ps = con.prepareStatement(
                "SELECT blob_id FROM BLOBS WHERE file_hash = ?");
        ps.setString(1, fileHash);

        ResultSet rs = ps.executeQuery();

        if (rs.next()) {
            return rs.getInt(1);
        }

        return -1;
    }
}