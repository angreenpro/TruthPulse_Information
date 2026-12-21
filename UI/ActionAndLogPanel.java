package UI;

import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.Topic;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import models.Post;
import services.SocialNetwork;

/**
 * Panel bên phải gồm 4 tab: Tạo User & Follow, User tạo Post, Nhật ký BFS, và Thống kê / Tìm kiếm.
 */
public class ActionAndLogPanel extends JPanel {
    private static final String NO_LINK_OPTION = "(Không nối)";

    private final TruthPulseFrame frame;
    private final JTabbedPane tabbedPane;
    private boolean updatingCombos = false;

    // Tab 1: Tạo User & Follow
    private final JComboBox<String> newUserRoleCombo;
    private final JTextField newUsernameField;
    private final CardLayout roleParamsLayout;
    private final JPanel roleParamsPanel;
    private final JSpinner normalAlertnessSpinner;
    private final JSpinner kolAlertnessSpinner;
    private final JSpinner kolBonusSpinner;
    private final JTextField botTagField;
    private final JSpinner botProbSpinner;
    private final JTextField checkerOrgField;
    private final JComboBox<String> initialFollowSourceCombo;
    private final JComboBox<String> initialFollowerCombo;
    private final JButton createUserButton;

    private final JComboBox<String> followAuthorCombo;
    private final JComboBox<String> followTargetCombo;
    private final JButton addFollowButton;

    private final DefaultTableModel userTableModel;
    private final JTable userListTable;
    private final JButton selectUserToPostButton;
    private int customUserCounter = 1;

    // Tab 2: User tạo Post
    private final JComboBox<String> authorCombo;
    private final JButton suggestContentButton;
    private final JLabel authorInfoLabel;
    private final JTextField postIdField;
    private final JTextArea contentArea;
    private final JComboBox<Topic> topicCombo;
    private final JSpinner scoreSpinner;
    private final JCheckBox fakeCheck;
    private final JCheckBox resetBeforePublishCheck;
    private final JButton publishButton;
    private int customPostCounter = 1;

    // Tab 3: Nhật ký BFS
    private final DefaultTableModel tableModel;
    private final JTable reactionTable;
    private final JTextArea logArea;

    // Tab 4: Thống kê
    private final JComboBox<PostStatus> filterStatusCombo;
    private final JSpinner minViralitySpinner;
    private final JCheckBox filterFakeCheck;
    private final JTextArea statsArea;

    public ActionAndLogPanel(TruthPulseFrame frame) {
        super(new BorderLayout());
        this.frame = Objects.requireNonNull(frame, "TruthPulseFrame khong duoc null");
        setPreferredSize(new Dimension(480, 620));
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0xD0, 0xD7, 0xDE)));

        tabbedPane = new JTabbedPane();

        // ---------------- Tab 1: Tạo User & Follow ----------------
        newUserRoleCombo = new JComboBox<>(new String[]{
            "NORMAL_USER", "KOL_USER", "BOT_USER", "FACT_CHECKER"
        });
        newUsernameField = new JTextField(nextUsername());

        roleParamsLayout = new CardLayout();
        roleParamsPanel = new JPanel(roleParamsLayout);
        normalAlertnessSpinner = new JSpinner(new SpinnerNumberModel(60, -50, 999, 5));
        kolAlertnessSpinner = new JSpinner(new SpinnerNumberModel(60, -50, 999, 5));
        kolBonusSpinner = new JSpinner(new SpinnerNumberModel(15, -10, 100, 5));
        botTagField = new JTextField("FakeNet_UI");
        botProbSpinner = new JSpinner(new SpinnerNumberModel(0.30, -0.5, 2.0, 0.05));
        checkerOrgField = new JTextField("VNCheck_Community");

        buildRoleCards();
        newUserRoleCombo.addActionListener(e -> {
            Object role = newUserRoleCombo.getSelectedItem();
            if (role != null) {
                roleParamsLayout.show(roleParamsPanel, role.toString());
            }
        });

        initialFollowSourceCombo = new JComboBox<>();
        initialFollowerCombo = new JComboBox<>();
        createUserButton = new JButton("+ Tạo User");
        createUserButton.addActionListener(e -> onCreateUserClicked());

        followAuthorCombo = new JComboBox<>();
        followTargetCombo = new JComboBox<>();
        addFollowButton = new JButton("+ Kết nối Follow");
        addFollowButton.addActionListener(e -> onAddFollowClicked());

        String[] userCols = {"Tài khoản", "Vai trò", "Uy tín", "Số Follower"};
        userTableModel = new DefaultTableModel(userCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        userListTable = new JTable(userTableModel);
        userListTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userListTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && userListTable.getSelectedRow() >= 0) {
                String selected = String.valueOf(
                        userTableModel.getValueAt(userListTable.getSelectedRow(), 0));
                selectAuthor(selected);
                frame.onAuthorComboSelected(selected);
            }
        });

        selectUserToPostButton = new JButton("Chọn User này để tạo Post");
        selectUserToPostButton.addActionListener(e -> {
            int row = userListTable.getSelectedRow();
            if (row >= 0) {
                String username = String.valueOf(userTableModel.getValueAt(row, 0));
                showPublishTabForUser(username);
                frame.onAuthorComboSelected(username);
            }
        });

        tabbedPane.addTab("Tạo User & Follow", buildCreateUserTab());

        // ---------------- Tab 2: User tạo Post ----------------
        authorCombo = new JComboBox<>();
        authorCombo.addActionListener(e -> {
            if (!updatingCombos && authorCombo.getSelectedItem() != null) {
                String selected = authorCombo.getSelectedItem().toString();
                refreshAuthorInfo(frame.getNetwork());
                frame.onAuthorComboSelected(selected);
            }
        });

        suggestContentButton = new JButton("Gợi ý theo vai trò");
        suggestContentButton.addActionListener(e -> applyRoleSuggestion());

        authorInfoLabel = new JLabel("Chọn tài khoản để xem thông tin.");
        authorInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        postIdField = new JTextField(nextPostId());
        contentArea = new JTextArea("Tin nóng chưa kiểm chứng đang lan truyền trên mạng!", 3, 20);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        topicCombo = new JComboBox<>(Topic.values());
        scoreSpinner = new JSpinner(new SpinnerNumberModel(70, 0, 200, 1));
        scoreSpinner.setToolTipText("Giá trị ngoài 1..100 sẽ ném InvalidPostScoreException");
        fakeCheck = new JCheckBox("Tin giả (isActuallyFake)", true);
        resetBeforePublishCheck = new JCheckBox("Reset trạng thái đã xem của mạng trước khi đăng", false);
        publishButton = new JButton("Đăng & Phát tán (BFS)");
        publishButton.addActionListener(e -> onPublishClicked());

        tabbedPane.addTab("User tạo Post", buildPublishTab());

        // ---------------- Tab 3: Nhật ký BFS ----------------
        String[] columns = {"#", "Bài", "Tài khoản", "Vai trò", "Hành động", "Cảm xúc", "Bình luận", "Độ nóng", "Trạng thái"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        reactionTable = new JTable(tableModel);
        reactionTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] colWidths = {30, 72, 120, 96, 115, 70, 82, 60, 100};
        for (int i = 0; i < colWidths.length; i++) {
            reactionTable.getColumnModel().getColumn(i).setPreferredWidth(colWidths[i]);
        }

        logArea = new JTextArea();
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(reactionTable),
                new JScrollPane(logArea));
        splitPane.setResizeWeight(0.65);
        tabbedPane.addTab("Nhật ký BFS", splitPane);

        // ---------------- Tab 4: Thống kê ----------------
        filterStatusCombo = new JComboBox<>(PostStatus.values());
        minViralitySpinner = new JSpinner(new SpinnerNumberModel(50, 0, 100, 5));
        filterFakeCheck = new JCheckBox("Tin giả", true);
        statsArea = new JTextArea();
        statsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        statsArea.setEditable(false);

        tabbedPane.addTab("Thống kê", buildStatsTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private void buildRoleCards() {
        // Card NORMAL_USER
        JPanel normalCard = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(normalCard, gbc, 0, "Cảnh giác (0..100):", normalAlertnessSpinner);
        roleParamsPanel.add(normalCard, "NORMAL_USER");

        // Card KOL_USER
        JPanel kolCard = new JPanel(new GridBagLayout());
        GridBagConstraints kgbc = new GridBagConstraints();
        kgbc.insets = new Insets(2, 2, 2, 2);
        kgbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(kolCard, kgbc, 0, "Cảnh giác (0..100):", kolAlertnessSpinner);
        addFormRow(kolCard, kgbc, 1, "Khuếch đại (+bonus):", kolBonusSpinner);
        roleParamsPanel.add(kolCard, "KOL_USER");

        // Card BOT_USER
        JPanel botCard = new JPanel(new GridBagLayout());
        GridBagConstraints bgbc = new GridBagConstraints();
        bgbc.insets = new Insets(2, 2, 2, 2);
        bgbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(botCard, bgbc, 0, "Nhãn mạng Bot:", botTagField);
        addFormRow(botCard, bgbc, 1, "XS share khi cảnh báo:", botProbSpinner);
        roleParamsPanel.add(botCard, "BOT_USER");

        // Card FACT_CHECKER
        JPanel checkerCard = new JPanel(new GridBagLayout());
        GridBagConstraints cgbc = new GridBagConstraints();
        cgbc.insets = new Insets(2, 2, 2, 2);
        cgbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(checkerCard, cgbc, 0, "Tổ chức kiểm chứng:", checkerOrgField);
        roleParamsPanel.add(checkerCard, "FACT_CHECKER");
    }

    private JPanel buildCreateUserTab() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel topForms = new JPanel();
        topForms.setLayout(new BoxLayout(topForms, BoxLayout.Y_AXIS));

        // Khung 1: Tạo tài khoản mới
        JPanel createPanel = new JPanel(new GridBagLayout());
        createPanel.setBorder(BorderFactory.createTitledBorder("Tạo tài khoản mới"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addFormRow(createPanel, gbc, row++, "Loại tài khoản:", newUserRoleCombo);
        addFormRow(createPanel, gbc, row++, "Username:", newUsernameField);

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        createPanel.add(roleParamsPanel, gbc);
        gbc.gridwidth = 1;

        addFormRow(createPanel, gbc, row++, "Theo dõi ai:", initialFollowSourceCombo);
        addFormRow(createPanel, gbc, row++, "Ai theo dõi User này:", initialFollowerCombo);

        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        createPanel.add(createUserButton, gbc);

        // Khung 2: Nối thêm quan hệ Follow
        JPanel followPanel = new JPanel(new GridBagLayout());
        followPanel.setBorder(BorderFactory.createTitledBorder("Nối thêm quan hệ Follow"));
        GridBagConstraints fgbc = new GridBagConstraints();
        fgbc.insets = new Insets(4, 4, 4, 4);
        fgbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(followPanel, fgbc, 0, "Nguồn tin (Author):", followAuthorCombo);
        addFormRow(followPanel, fgbc, 1, "Người theo dõi (Follower):", followTargetCombo);

        fgbc.gridx = 1;
        fgbc.gridy = 2;
        fgbc.fill = GridBagConstraints.NONE;
        fgbc.anchor = GridBagConstraints.EAST;
        followPanel.add(addFollowButton, fgbc);

        topForms.add(createPanel);
        topForms.add(followPanel);

        // Khung 3: Danh sách User trong mạng
        JPanel listPanel = new JPanel(new BorderLayout(0, 4));
        listPanel.setBorder(BorderFactory.createTitledBorder("Danh sách User trong mạng"));
        listPanel.add(new JScrollPane(userListTable), BorderLayout.CENTER);

        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        btnBar.add(selectUserToPostButton);
        listPanel.add(btnBar, BorderLayout.SOUTH);

        root.add(topForms, BorderLayout.NORTH);
        root.add(listPanel, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildPublishTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        int row = 0;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(new JLabel("Tác giả (User):"), gbc);

        JPanel authorRow = new JPanel(new BorderLayout(6, 0));
        authorRow.add(authorCombo, BorderLayout.CENTER);
        authorRow.add(suggestContentButton, BorderLayout.EAST);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(authorRow, gbc);
        row++;

        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        JPanel infoBox = new JPanel(new BorderLayout());
        infoBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD0, 0xD7, 0xDE)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        infoBox.setBackground(new Color(0xF6, 0xF8, 0xFA));
        infoBox.add(authorInfoLabel, BorderLayout.CENTER);
        panel.add(infoBox, gbc);
        gbc.gridwidth = 1;

        addFormRow(panel, gbc, row++, "Mã bài viết:", postIdField);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(new JLabel("Nội dung:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(new JScrollPane(contentArea), gbc);
        row++;

        addFormRow(panel, gbc, row++, "Chủ đề:", topicCombo);
        addFormRow(panel, gbc, row++, "Độ nóng (1..100):", scoreSpinner);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.weightx = 1.0;
        panel.add(fakeCheck, gbc);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.weightx = 1.0;
        panel.add(resetBeforePublishCheck, gbc);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(publishButton, gbc);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weighty = 1.0;
        panel.add(new JPanel(), gbc);

        return panel;
    }

    private static void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(comp, gbc);
    }

    private JPanel buildStatsTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel filterPanel = new JPanel();
        filterPanel.setLayout(new BoxLayout(filterPanel, BoxLayout.Y_AXIS));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        JButton filterStatusBtn = new JButton("Lọc theo trạng thái");
        filterStatusBtn.addActionListener(e -> showFilteredByStatus());
        row1.add(filterStatusCombo);
        row1.add(filterStatusBtn);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        JButton filterViralityBtn = new JButton("Lọc theo độ nóng");
        filterViralityBtn.addActionListener(e -> showFilteredByVirality());
        JButton refreshStatsBtn = new JButton("Làm mới thống kê");
        refreshStatsBtn.addActionListener(e -> refreshStatistics(frame.getNetwork()));
        row2.add(new JLabel("Tối thiểu:"));
        row2.add(minViralitySpinner);
        row2.add(filterFakeCheck);
        row2.add(filterViralityBtn);

        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row3.add(refreshStatsBtn);

        filterPanel.add(row1);
        filterPanel.add(row2);
        filterPanel.add(row3);

        panel.add(filterPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(statsArea), BorderLayout.CENTER);
        return panel;
    }

    private void onCreateUserClicked() {
        String role = String.valueOf(newUserRoleCombo.getSelectedItem());
        String username = newUsernameField.getText().trim();
        String param1;
        String param2 = null;

        switch (role) {
            case "NORMAL_USER" -> param1 = String.valueOf(normalAlertnessSpinner.getValue());
            case "KOL_USER" -> {
                param1 = String.valueOf(kolAlertnessSpinner.getValue());
                param2 = String.valueOf(kolBonusSpinner.getValue());
            }
            case "BOT_USER" -> {
                param1 = botTagField.getText().trim();
                param2 = String.format(Locale.US, "%.2f", ((Number) botProbSpinner.getValue()).doubleValue());
            }
            case "FACT_CHECKER" -> param1 = checkerOrgField.getText().trim();
            default -> param1 = "";
        }

        String followSource = comboValueOrNull(initialFollowSourceCombo);
        String initialFollower = comboValueOrNull(initialFollowerCombo);
        frame.createCustomUser(role, username, param1, param2, followSource, initialFollower);
    }

    private void onAddFollowClicked() {
        String author = comboValueOrNull(followAuthorCombo);
        String follower = comboValueOrNull(followTargetCombo);
        frame.addFollowRelation(author == null ? "" : author, follower == null ? "" : follower);
    }

    private static String comboValueOrNull(JComboBox<String> combo) {
        Object sel = combo.getSelectedItem();
        if (sel == null) {
            return null;
        }
        String text = sel.toString();
        return NO_LINK_OPTION.equals(text) ? null : text;
    }

    private void applyRoleSuggestion() {
        Object selected = authorCombo.getSelectedItem();
        if (selected == null) {
            return;
        }
        String username = selected.toString();
        User user = frame.getNetwork().getUsersMap().get(username);
        if (user == null) {
            return;
        }
        switch (user.getRoleName()) {
            case "BOT_USER" -> {
                contentArea.setText("Tin soc giat gan: Phat hien bi mat gay chan dong du luan!");
                topicCombo.setSelectedItem(Topic.POLITICS);
                scoreSpinner.setValue(75);
                fakeCheck.setSelected(true);
            }
            case "KOL_USER" -> {
                contentArea.setText("Xu huong nong: Chia se trai nghiem tai chinh dang thu hut hang nghin nguoi!");
                topicCombo.setSelectedItem(Topic.FINANCE);
                scoreSpinner.setValue(72);
                fakeCheck.setSelected(true);
            }
            case "FACT_CHECKER" -> {
                contentArea.setText("Thong cao chinh thuc: Xac minh du lieu khoa hoc tu nguon tin cay.");
                topicCombo.setSelectedItem(Topic.HEALTH);
                scoreSpinner.setValue(65);
                fakeCheck.setSelected(false);
            }
            default -> {
                contentArea.setText("Nghe noi co thay doi moi anh huong truc tiep den cuoc song hang ngay.");
                topicCombo.setSelectedItem(Topic.GENERAL);
                scoreSpinner.setValue(65);
                fakeCheck.setSelected(true);
            }
        }
    }

    private void onPublishClicked() {
        Object selectedAuthor = authorCombo.getSelectedItem();
        String author = selectedAuthor == null ? "" : selectedAuthor.toString();
        String postId = postIdField.getText().trim();
        String content = contentArea.getText().trim();
        Topic topic = (Topic) topicCombo.getSelectedItem();
        int score = ((Number) scoreSpinner.getValue()).intValue();
        boolean isFake = fakeCheck.isSelected();
        boolean resetBeforePublish = resetBeforePublishCheck.isSelected();
        frame.publishCustomPost(author, postId, content, topic, score, isFake, resetBeforePublish);
    }

    private void showFilteredByStatus() {
        SocialNetwork network = frame.getNetwork();
        PostStatus status = (PostStatus) filterStatusCombo.getSelectedItem();
        if (status == null) {
            return;
        }
        List<Post> matched = network.findPosts(status);
        StringBuilder sb = new StringBuilder();
        sb.append("=== LỌC THEO TRẠNG THÁI: ").append(status).append(" (").append(matched.size()).append(" bài) ===\n\n");
        appendPostListDetails(sb, matched, network);
        statsArea.setText(sb.toString());
        statsArea.setCaretPosition(0);
    }

    private void showFilteredByVirality() {
        SocialNetwork network = frame.getNetwork();
        int min = ((Number) minViralitySpinner.getValue()).intValue();
        boolean fake = filterFakeCheck.isSelected();
        List<Post> matched = network.findPosts(min, fake);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US, "=== LỌC ĐỘ NÓNG >= %d & FAKE=%s (%d bài) ===%n%n",
                min, fake, matched.size()));
        appendPostListDetails(sb, matched, network);
        statsArea.setText(sb.toString());
        statsArea.setCaretPosition(0);
    }

    private String nextUsername() {
        return String.format("User_Moi_%02d", customUserCounter);
    }

    private String nextPostId() {
        return String.format("POST_UI_%02d", customPostCounter);
    }

    public void onUserCreatedSucceeded() {
        customUserCounter++;
        newUsernameField.setText(nextUsername());
    }

    public void onPublishSucceeded() {
        customPostCounter++;
        postIdField.setText(nextPostId());
    }

    public void showCreateUserTab() {
        tabbedPane.setSelectedIndex(0);
    }

    public void showPublishTabForUser(String username) {
        selectAuthor(username);
        tabbedPane.setSelectedIndex(1);
    }

    public void selectAuthor(String username) {
        if (username == null) {
            return;
        }
        updatingCombos = true;
        try {
            authorCombo.setSelectedItem(username);
        } finally {
            updatingCombos = false;
        }
        refreshAuthorInfo(frame.getNetwork());
    }

    public void refreshAuthors(Collection<User> users) {
        refreshUsers(users);
    }

    public void refreshUsers(Collection<User> users) {
        updatingCombos = true;
        try {
            Object prevAuthor = authorCombo.getSelectedItem();
            Object prevFollowSource = initialFollowSourceCombo.getSelectedItem();
            Object prevFollower = initialFollowerCombo.getSelectedItem();
            Object prevFollowAuth = followAuthorCombo.getSelectedItem();
            Object prevFollowTarget = followTargetCombo.getSelectedItem();

            authorCombo.removeAllItems();
            initialFollowSourceCombo.removeAllItems();
            initialFollowerCombo.removeAllItems();
            followAuthorCombo.removeAllItems();
            followTargetCombo.removeAllItems();

            initialFollowSourceCombo.addItem(NO_LINK_OPTION);
            initialFollowerCombo.addItem(NO_LINK_OPTION);

            userTableModel.setRowCount(0);

            if (users != null) {
                for (User u : users) {
                    String uname = u.getUsername();
                    authorCombo.addItem(uname);
                    initialFollowSourceCombo.addItem(uname);
                    initialFollowerCombo.addItem(uname);
                    followAuthorCombo.addItem(uname);
                    followTargetCombo.addItem(uname);

                    userTableModel.addRow(new Object[]{
                        uname,
                        u.getRoleName(),
                        String.format(Locale.US, "%.1f", u.getCredibilityWeight()),
                        u.getFollowerCount()
                    });
                }
            }

            restoreSelection(authorCombo, prevAuthor);
            restoreSelection(initialFollowSourceCombo, prevFollowSource);
            restoreSelection(initialFollowerCombo, prevFollower);
            restoreSelection(followAuthorCombo, prevFollowAuth);
            restoreSelection(followTargetCombo, prevFollowTarget);
        } finally {
            updatingCombos = false;
        }
        refreshAuthorInfo(frame.getNetwork());
    }

    private static void restoreSelection(JComboBox<String> combo, Object previous) {
        if (previous == null) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (previous.equals(combo.getItemAt(i))) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    public void refreshAuthorInfo(SocialNetwork network) {
        if (network == null) {
            return;
        }
        Object sel = authorCombo.getSelectedItem();
        if (sel == null) {
            authorInfoLabel.setText("Chưa có tài khoản trong mạng.");
            return;
        }
        User user = network.getUsersMap().get(sel.toString());
        if (user == null) {
            authorInfoLabel.setText("Không tìm thấy thông tin tài khoản.");
            return;
        }
        String followersText = user.getFollowers().isEmpty()
                ? "<span style='color:#D97706'>User này chưa có ai theo dõi – bài đăng sẽ chưa lan truyền cho ai</span>"
                : escapeHtml(user.getFollowers().stream().map(User::getUsername).collect(Collectors.joining(", ")));

        authorInfoLabel.setText(String.format(Locale.US,
                "<html><b>%s</b> (%s | Uy tín: %.1f)<br/>Followers Layer 1 (%d): %s</html>",
                escapeHtml(user.getUsername()),
                escapeHtml(user.getRoleName()),
                user.getCredibilityWeight(),
                user.getFollowerCount(),
                followersText));
    }

    private static String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public void clearReactionLog() {
        tableModel.setRowCount(0);
        logArea.setText("");
    }

    public void addReactionRow(SimulationEvent event) {
        if (event == null) {
            return;
        }
        int rowIndex = tableModel.getRowCount() + 1;
        String actionText = event.reaction() != null ? event.reaction().name() : "-";
        String interText = event.interaction() != null ? event.interaction().name() : "-";
        String stanceText = event.stance() != null ? event.stance().name() : "-";
        String statusText = event.status() != null ? event.status().name() : "-";

        tableModel.addRow(new Object[]{
            rowIndex,
            event.postId(),
            event.username(),
            event.userRole(),
            actionText,
            interText,
            stanceText,
            event.effectiveVirality(),
            statusText
        });
        int lastRow = tableModel.getRowCount() - 1;
        if (lastRow >= 0) {
            Rectangle rect = reactionTable.getCellRect(lastRow, 0, true);
            reactionTable.scrollRectToVisible(rect);
        }
    }

    public void appendLog(String line) {
        if (line == null || line.isEmpty()) {
            return;
        }
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    public void refreshStatistics(SocialNetwork network) {
        Objects.requireNonNull(network, "SocialNetwork khong duoc null");
        StringBuilder sb = new StringBuilder();
        sb.append("=== THỐNG KÊ MẠNG XÃ HỘI ===\n");
        sb.append(String.format(Locale.US, "Tỷ lệ miễn dịch toàn mạng: %.1f%%%n",
                network.calculateNetworkImmunityRate()));

        List<User> topGullible = network.getTopGullibleUsers(5);
        sb.append("\nTop tài khoản chia sẻ tin giả (tối đa 5):\n");
        if (topGullible.isEmpty()) {
            sb.append("  (Chưa có tài khoản nào chia sẻ tin giả)\n");
        } else {
            for (User u : topGullible) {
                sb.append(String.format("  - %s (%s): %d lần%n",
                        u.getUsername(), u.getRoleName(), u.getSharedFakeNewsCount()));
            }
        }

        List<Post> posts = network.getPosts();
        sb.append("\nDanh sách bài viết (").append(posts.size()).append("):\n");
        if (posts.isEmpty()) {
            sb.append("  (Chưa có bài viết nào được phát tán)\n");
        } else {
            appendPostListDetails(sb, posts, network);
        }

        statsArea.setText(sb.toString());
        statsArea.setCaretPosition(0);
    }

    private static void appendPostListDetails(StringBuilder sb, List<Post> posts, SocialNetwork network) {
        for (Post p : posts) {
            Map<InteractionType, Long> interStats = p.getInteractionStats();
            Map<CommentStance, Long> cmtStats = network.getCommentStanceStats(p);
            sb.append(String.format(Locale.US,
                    "- [%s] tác giả=%s | %s | gốc=%d -> eff=%d | shares=%d | reports=%d | nghi vấn=%.1f%n",
                    p.getPostId(),
                    p.getAuthorUsername(),
                    p.getStatus(),
                    p.getViralityScore(),
                    p.getEffectiveVirality(),
                    p.getShareCount(),
                    p.getReportCount(),
                    p.getLastSuspicionScore()));
            sb.append("    Cảm xúc: ").append(interStats).append('\n');
            sb.append("    Bình luận: ").append(cmtStats).append('\n');
        }
    }

    public void setRunning(boolean running) {
        boolean enabled = !running;
        createUserButton.setEnabled(enabled);
        addFollowButton.setEnabled(enabled);
        publishButton.setEnabled(enabled);
        selectUserToPostButton.setEnabled(enabled);
    }
}
