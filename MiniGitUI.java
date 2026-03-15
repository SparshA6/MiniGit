import javax.swing.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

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

    private File repoRoot;
    // 🔥 Tab system
    private JTabbedPane tabbedPane;
    private JPanel defaultPanel;
    private Map<String, JTextArea> openEditors = new HashMap<>();
    private Map<String, File> openFiles = new HashMap<>();
    private Map<String, Component> openTabs = new HashMap<>();

    public MiniGitUI() {

        setTitle("MiniGit Editor");
        setSize(1100, 650);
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

        // 🔥 Tab system
        tabbedPane = new JTabbedPane();

        defaultPanel = new JPanel(new BorderLayout());
        JLabel welcomeLabel = new JLabel("Welcome to MiniGit", SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 24));
        defaultPanel.add(welcomeLabel, BorderLayout.CENTER);

        tabbedPane.add("Welcome", defaultPanel);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(fileTree),
                tabbedPane
        );
        splitPane.setDividerLocation(300);

        // Toolbar
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setBorder(BorderFactory.createEmptyBorder(5,5,5,5));

        JButton openFolderBtn = new JButton("📂 Open Folder");
        JButton newFileBtn = new JButton("📄 New File");
        JButton newFolderBtn = new JButton("📁 New Folder");
        JButton saveBtn = new JButton("💾 Save");

        toolBar.add(openFolderBtn);
        openFolderBtn.setFocusPainted(false);
        newFileBtn.setFocusPainted(false);
        newFolderBtn.setFocusPainted(false);
        saveBtn.setFocusPainted(false);

        toolBar.add(newFileBtn);
        toolBar.add(newFolderBtn);
        toolBar.add(saveBtn);

        add(toolBar, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        openFolderBtn.addActionListener(e -> openFolder());
        newFileBtn.addActionListener(e -> createFile());
        newFolderBtn.addActionListener(e -> createFolder());
        saveBtn.addActionListener(e -> saveFile());

        fileTree.addTreeSelectionListener(e -> openFile());

        addContextMenu();

        setVisible(true);

        File defaultRepo = new File("C:\\Mystudymaterial\\minigit\\test");

        if (defaultRepo.exists() && defaultRepo.isDirectory()) {
            repoRoot = defaultRepo;

            root =
                    new DefaultMutableTreeNode(
                            new FileNode(defaultRepo.getName(), true), true);

            treeModel.setRoot(root);
            loadFolder(root, defaultRepo);
            treeModel.reload();
        }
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

    private void openFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION)
            return;
        File selectedFolder = chooser.getSelectedFile();
        repoRoot = selectedFolder;
        DefaultMutableTreeNode root =
                new DefaultMutableTreeNode(
                        new FileNode(selectedFolder.getName(), true), true);
        treeModel.setRoot(root);
        loadFolder(root, selectedFolder);
        treeModel.reload();
    }
    private void loadFolder(DefaultMutableTreeNode parentNode, File folder) {

        File[] files = folder.listFiles();

        if (files == null) return;

        for (File file : files) {

            DefaultMutableTreeNode newNode =
                    new DefaultMutableTreeNode(
                            new FileNode(file.getName(), file.isDirectory()),
                            file.isDirectory());

            parentNode.add(newNode);

            if (file.isDirectory()) {
                loadFolder(newNode, file);
            }
        }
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

        if (selectedNode == null || selectedNode.getParent() == null) return;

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
            return;

        FileNode node = (FileNode) selectedNode.getUserObject();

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
            }

        } else {

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to delete?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION
            );

            if (confirm == JOptionPane.YES_OPTION) {
                treeModel.removeNodeFromParent(selectedNode);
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

    // 🔥 Open File in Tab
    private void openFile() {
        if (repoRoot == null) {
            JOptionPane.showMessageDialog(this, "Please open or initialize a repository first.");
            return;
        }

        DefaultMutableTreeNode selectedNode =
                (DefaultMutableTreeNode) fileTree.getLastSelectedPathComponent();

        if (selectedNode == null) return;

        FileNode node = (FileNode) selectedNode.getUserObject();
        if (node.isFolder) return;

        // 🔥 Build FULL PATH (identity key)
        StringBuilder fullPath = new StringBuilder(repoRoot.getAbsolutePath());

        TreeNode[] pathNodes = selectedNode.getPath();

        for (int i = 1; i < pathNodes.length; i++) {

            DefaultMutableTreeNode n = (DefaultMutableTreeNode) pathNodes[i];
            FileNode fn = (FileNode) n.getUserObject();

            fullPath.append(File.separator).append(fn.name);
        }

        String fullPathKey = fullPath.toString();
        String fileName = node.name;

        // 🔥 If already open → switch correctly
        if (openTabs.containsKey(fullPathKey)) {
            tabbedPane.setSelectedComponent(openTabs.get(fullPathKey));
            return;
        }

        if (tabbedPane.getTabCount() == 1 &&
                tabbedPane.getTitleAt(0).equals("Welcome")) {
            tabbedPane.remove(0);
        }

        JTextArea editor = new JTextArea();

        // Font for code
        editor.setFont(new Font("Consolas", Font.PLAIN, 15));

        // Colors (VS Code style)
        //editor.setBackground(new Color(30,30,30));
        //editor.setForeground(new Color(220,220,220));
        editor.setCaretColor(Color.BLACK);

        // Spacing
        editor.setTabSize(4);
        editor.setLineWrap(false);

        // Padding
        editor.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        JScrollPane scrollPane = new JScrollPane(editor);

        File file = new File(fullPathKey);

        try {
            if (file.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(file));
                editor.read(reader, null);
                reader.close();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        tabbedPane.addTab(fileName, scrollPane);
        int index = tabbedPane.indexOfComponent(scrollPane);

        // 🔥 NOW createClosableTab IS USED AGAIN
        tabbedPane.setTabComponentAt(index,
                createClosableTab(fileName, scrollPane, fullPathKey));

        tabbedPane.setSelectedComponent(scrollPane);
        editor.requestFocusInWindow();

        openEditors.put(fullPathKey, editor);
        openFiles.put(fullPathKey, file);
        openTabs.put(fullPathKey, scrollPane);
    }
    // 🔥 Closable Tab
    private JPanel createClosableTab(String title,
                                  Component component,
                                  String fullPathKey) {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panel.setOpaque(false);

        JLabel label = new JLabel(title);

        JButton closeButton = new JButton("✖");
        closeButton.setBorderPainted(false);
        closeButton.setContentAreaFilled(false);
        closeButton.setFocusPainted(false);
        closeButton.setForeground(Color.RED);
        closeButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        closeButton.addActionListener(e -> {

            tabbedPane.remove(component);

            openEditors.remove(fullPathKey);
            openFiles.remove(fullPathKey);
            openTabs.remove(fullPathKey);

            if (tabbedPane.getTabCount() == 0) {
                tabbedPane.add("Welcome", defaultPanel);
            }
        });

        panel.add(label);
        panel.add(closeButton);

        return panel;
    }
    // 🔥 Save Active Tab
    private void saveFile() {

        int index = tabbedPane.getSelectedIndex();
        if (index == -1) return;

        String tabTitle = tabbedPane.getTitleAt(index);

        if (tabTitle.equals("Welcome")) {
            JOptionPane.showMessageDialog(this, "No file selected!");
            return;
        }

        Component comp = tabbedPane.getComponentAt(index);

        // 🔥 Find correct fullPathKey by matching component
        String fullPathKey = null;

        for (Map.Entry<String, JTextArea> entry : openEditors.entrySet()) {
            JScrollPane sp = (JScrollPane) comp;
            JTextArea area = entry.getValue();

            if (sp.getViewport().getView() == area) {
                fullPathKey = entry.getKey();
                break;
            }
        }

        if (fullPathKey == null) return;

        JTextArea editor = openEditors.get(fullPathKey);
        File file = openFiles.get(fullPathKey);

        try {
            if (file.getParentFile() != null)
                file.getParentFile().mkdirs();

            BufferedWriter writer = new BufferedWriter(new FileWriter(file));
            editor.write(writer);
            writer.close();

            JOptionPane.showMessageDialog(this,
                    "File saved at:\n" + file.getPath());

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MiniGitUI::new);
    }
}