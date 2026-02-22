import javax.swing.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;

public class MiniGitUI extends JFrame {

    static class FileNode {
        String name;
        boolean isFolder;

        public FileNode(String name, boolean isFolder) {
            this.name = name;
            this.isFolder = isFolder;
        }

        public String toString() {
            return name;
        }
    }

    private JTree fileTree;
    private DefaultTreeModel treeModel;
    private JTextArea editor;
    private File currentFile = null;

    public MiniGitUI() {

        setTitle("MiniGit Editor");
        setSize(1000, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        DefaultMutableTreeNode root =
                new DefaultMutableTreeNode(new FileNode("Repository", true), true);

        treeModel = new DefaultTreeModel(root) {
            @Override
            public boolean isLeaf(Object node) {
                DefaultMutableTreeNode treeNode = (DefaultMutableTreeNode) node;
                FileNode fileNode = (FileNode) treeNode.getUserObject();
                return !fileNode.isFolder;
            }
        };

        fileTree = new JTree(treeModel);

        // Proper icons
        fileTree.setCellRenderer(new DefaultTreeCellRenderer() {
            Icon folderIcon = UIManager.getIcon("FileView.directoryIcon");
            Icon fileIcon = UIManager.getIcon("FileView.fileIcon");

            @Override
            public Component getTreeCellRendererComponent(
                    JTree tree, Object value, boolean selected,
                    boolean expanded, boolean leaf, int row, boolean hasFocus) {

                super.getTreeCellRendererComponent(
                        tree, value, selected, expanded, leaf, row, hasFocus);

                DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
                FileNode fileNode = (FileNode) node.getUserObject();

                setIcon(fileNode.isFolder ? folderIcon : fileIcon);

                return this;
            }
        });

        editor = new JTextArea();

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(fileTree),
                new JScrollPane(editor)
        );
        splitPane.setDividerLocation(300);

        JToolBar toolBar = new JToolBar();
        JButton newFileBtn = new JButton("New File");
        JButton newFolderBtn = new JButton("New Folder");
        JButton saveBtn = new JButton("Save");

        toolBar.add(newFileBtn);
        toolBar.add(newFolderBtn);
        toolBar.add(saveBtn);

        add(toolBar, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        newFileBtn.addActionListener(e -> createFile());
        newFolderBtn.addActionListener(e -> createFolder());
        saveBtn.addActionListener(e -> saveFile());

        fileTree.addTreeSelectionListener(e -> openFile());

        // 🔥 Right Click Menu
        addContextMenu();

        setVisible(true);
    }

    // 🔥 Duplicate Check
    private boolean nameExists(DefaultMutableTreeNode parent, String name) {

        for (int i = 0; i < parent.getChildCount(); i++) {
            DefaultMutableTreeNode child =
                    (DefaultMutableTreeNode) parent.getChildAt(i);

            FileNode childNode = (FileNode) child.getUserObject();

            if (childNode.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    // 🔥 Create File
    private void createFile() {
        createNode(false);
    }

    // 🔥 Create Folder
    private void createFolder() {
        createNode(true);
    }

    private void createNode(boolean isFolder) {

        String name = JOptionPane.showInputDialog(this,
                isFolder ? "Enter folder name:" : "Enter file name:");

        if (name == null || name.trim().isEmpty()) return;

        DefaultMutableTreeNode selectedNode =
                (DefaultMutableTreeNode) fileTree.getLastSelectedPathComponent();

        if (selectedNode == null)
            selectedNode = (DefaultMutableTreeNode) treeModel.getRoot();

        FileNode parentNode = (FileNode) selectedNode.getUserObject();

        if (!parentNode.isFolder)
            selectedNode = (DefaultMutableTreeNode) selectedNode.getParent();

        if (nameExists(selectedNode, name)) {
            JOptionPane.showMessageDialog(this,
                    "Name already exists in this directory!",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        DefaultMutableTreeNode newNode =
                new DefaultMutableTreeNode(new FileNode(name, isFolder), isFolder);

        treeModel.insertNodeInto(newNode, selectedNode, selectedNode.getChildCount());
        fileTree.expandPath(new TreePath(selectedNode.getPath()));
    }

    // 🔥 Rename
    private void renameNode() {

        DefaultMutableTreeNode selectedNode =
                (DefaultMutableTreeNode) fileTree.getLastSelectedPathComponent();

        if (selectedNode == null || selectedNode.getParent() == null) return; // root

        FileNode node = (FileNode) selectedNode.getUserObject();

        String newName = JOptionPane.showInputDialog(this,
                "Enter new name:", node.name);

        if (newName == null || newName.trim().isEmpty()) return;

        DefaultMutableTreeNode parent =
                (DefaultMutableTreeNode) selectedNode.getParent();

        if (nameExists(parent, newName)) {
            JOptionPane.showMessageDialog(this,
                    "Name already exists in this directory!",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        node.name = newName;
        treeModel.nodeChanged(selectedNode);
    }

    // 🔥 Delete
    private void deleteNode() {

        DefaultMutableTreeNode selectedNode =
                (DefaultMutableTreeNode) fileTree.getLastSelectedPathComponent();

        if (selectedNode == null || selectedNode.getParent() == null)
            return; // Prevent deleting root

        FileNode node = (FileNode) selectedNode.getUserObject();

        // 🔥 If folder and not empty → special warning
        if (node.isFolder && selectedNode.getChildCount() > 0) {

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "This folder contains files and subfolders.\n" +
                    "Are you sure you want to delete everything?",
                    "Delete Non-Empty Folder",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (confirm == JOptionPane.YES_OPTION) {
                treeModel.removeNodeFromParent(selectedNode);
                editor.setText("");
                currentFile = null;
            }
            
        } else {

            // Normal file or empty folder
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to delete?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirm == JOptionPane.YES_OPTION) {
                treeModel.removeNodeFromParent(selectedNode);
                editor.setText("");
                currentFile = null;
            }
        }
    }

    // 🔥 Context Menu
    private void addContextMenu() {

        JPopupMenu menu = new JPopupMenu();

        JMenuItem renameItem = new JMenuItem("Rename");
        JMenuItem deleteItem = new JMenuItem("Delete");

        menu.add(renameItem);
        menu.add(deleteItem);

        renameItem.addActionListener(e -> renameNode());
        deleteItem.addActionListener(e -> deleteNode());

        fileTree.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {

                    TreePath path = fileTree.getPathForLocation(e.getX(), e.getY());

                    if (path != null) {
                        fileTree.setSelectionPath(path);
                        menu.show(fileTree, e.getX(), e.getY());
                    }
                }
            }
        });
    }

    // 🔥 Open File
    private void openFile() {

        DefaultMutableTreeNode selectedNode =
                (DefaultMutableTreeNode) fileTree.getLastSelectedPathComponent();

        if (selectedNode == null) return;

        FileNode node = (FileNode) selectedNode.getUserObject();

        if (node.isFolder) {
            editor.setText("");
            currentFile = null;
            return;
        }

        editor.setText("");
        currentFile = new File(node.name);

        try {
            if (currentFile.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(currentFile));
                editor.read(reader, null);
                reader.close();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void saveFile() {

        if (currentFile == null) {
            JOptionPane.showMessageDialog(this, "Select a file first!");
            return;
        }

        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(currentFile));
            editor.write(writer);
            writer.close();
            JOptionPane.showMessageDialog(this, "File saved!");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MiniGitUI::new);
    }
}