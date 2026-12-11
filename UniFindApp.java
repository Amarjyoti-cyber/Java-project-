import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.prefs.Preferences;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableModel;

public final class UniFindApp extends JFrame {
    private static final String THEME_WARM = "Warm Beige & Brown";
    private static final String THEME_SAND = "Soft Sand & Brown";
    private static final Preferences APP_PREFERENCES =
        Preferences.userNodeForPackage(UniFindApp.class);
    private static String currentTheme = THEME_WARM;

    private static Color MAIN_BACKGROUND = new Color(232, 220, 200);
    private static Color SIDEBAR_SURFACE = new Color(214, 194, 168);
    private static Color HEADER = new Color(200, 179, 151);
    private static Color CARD = new Color(220, 203, 181);
    private static Color SECONDARY_SURFACE = new Color(239, 229, 215);
    private static Color PRIMARY_BUTTON = new Color(168, 137, 104);
    private static Color ACTIVE_NAV = new Color(111, 80, 56);
    private static Color TEXT = new Color(23, 19, 15);
    private static Color MUTED = new Color(81, 64, 47);
    private static Color BORDER = new Color(187, 165, 138);

    private static final String[] ITEM_CATEGORIES = {
        "Accessories", "Bags & Backpacks", "Books & Stationery", "Clothing",
        "Electronics", "ID Cards & Documents", "Jewelry & Watches", "Keys",
        "Sports Equipment", "Umbrellas", "Water Bottles", "Other"
    };

    private final ItemService itemService = new ItemService();
    private final Map<String, JButton> navigationButtons = new LinkedHashMap<>();
    private final Map<String, JLabel> dashboardCountValues = new LinkedHashMap<>();
    private final JPanel pageHost = new JPanel(new CardLayout());
    private final JLabel pageTitle = new JLabel("Dashboard");
    private JLabel dashboardStatusLabel;
    private JTextField globalSearchField;
    private String currentSearchTerm = "";
    private boolean adminUserDetailsUnlocked;

    public UniFindApp() {
        super("UniFind | Campus Lost & Found Portal");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 700));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(MAIN_BACKGROUND);

        add(createSidebar(), BorderLayout.WEST);
        add(createMainArea(), BorderLayout.CENTER);
        showPage("Dashboard");
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(252, 0));
        sidebar.setBackground(SIDEBAR_SURFACE);
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 12, 14, 12));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 11, 6));
        brand.setOpaque(false);

        JLabel brandMark = new JLabel("UF", SwingConstants.CENTER);
        brandMark.setOpaque(true);
        brandMark.setBackground(PRIMARY_BUTTON);
        brandMark.setForeground(TEXT);
        brandMark.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brandMark.setPreferredSize(new Dimension(42, 42));
        brandMark.setBorder(BorderFactory.createLineBorder(BORDER));

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));

        JLabel name = new JLabel("UniFind");
        name.setForeground(TEXT);
        name.setFont(new Font("Segoe UI", Font.BOLD, 17));

        JLabel subtitle = new JLabel("Campus Lost & Found Portal");
        subtitle.setForeground(TEXT);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 10));

        brandText.add(name);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(subtitle);
        brand.add(brandMark);
        brand.add(brandText);

        JPanel navigation = new JPanel();
        navigation.setBackground(SIDEBAR_SURFACE);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));

        addNavigationSection(navigation, "WORKSPACE", new String[][] {
            {"Dashboard", "dashboard"},
            {"Lost Items", "lost"},
            {"Found Items", "found"},
            {"Report Item", "report"},
            {"Manage Claims", "claims"}
        });
        addNavigationSection(navigation, "ADMINISTRATION", new String[][] {
            {"Manage Users", "users"},
            {"Reports & Analytics", "analytics"},
            {"Activity Logs", "activity"},
            {"Settings", "settings"}
        });
        addNavigationSection(navigation, "LIBRARY & SUPPORT", new String[][] {
            {"All Items", "layers"},
            {"Saved Items", "bookmark"},
            {"How It Works", "book"},
            {"Help & FAQs", "help"},
            {"About", "info"}
        });

        JScrollPane navigationScroll = new JScrollPane(navigation);
        navigationScroll.setBorder(null);
        navigationScroll.setHorizontalScrollBarPolicy(
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        navigationScroll.setBackground(SIDEBAR_SURFACE);
        navigationScroll.getViewport().setBackground(SIDEBAR_SURFACE);
        navigationScroll.getVerticalScrollBar().setUI(new ThemeScrollBarUI());
        navigationScroll.getVerticalScrollBar().setBackground(SIDEBAR_SURFACE);
        navigationScroll.getVerticalScrollBar().setForeground(SECONDARY_SURFACE);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 8));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));

        JLabel footerMark = new JLabel("UF", SwingConstants.CENTER);
        footerMark.setOpaque(true);
        footerMark.setBackground(PRIMARY_BUTTON);
        footerMark.setForeground(TEXT);
        footerMark.setFont(new Font("Segoe UI", Font.BOLD, 10));
        footerMark.setPreferredSize(new Dimension(30, 30));

        JLabel footerText = new JLabel("UniFind  ·  Desktop");
        footerText.setForeground(TEXT);
        footerText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.add(footerMark);
        footer.add(footerText);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navigationScroll, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavigationSection(
            JPanel navigation, String section, String[][] entries) {
        JLabel heading = new JLabel(section);
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 10));
        heading.setBorder(BorderFactory.createEmptyBorder(15, 10, 7, 0));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.add(heading);

        for (String[] entry : entries) {
            JButton button = new JButton(entry[0], new NavigationIcon(entry[1]));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setIconTextGap(12);
            button.setForeground(MUTED);
            button.setBackground(SIDEBAR_SURFACE);
            button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setOpaque(true);
            button.addActionListener(event -> showPage(entry[0]));

            navigationButtons.put(entry[0], button);
            navigation.add(button);
            navigation.add(Box.createVerticalStrut(2));
        }
    }

    private JPanel createMainArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(MAIN_BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            BorderFactory.createEmptyBorder(14, 24, 14, 24)
        ));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));

        JLabel breadcrumb = new JLabel("UNIFIND  /  WORKSPACE");
        breadcrumb.setForeground(MUTED);
        breadcrumb.setFont(new Font("Segoe UI", Font.BOLD, 9));
        pageTitle.setForeground(TEXT);
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));

        titleBlock.add(breadcrumb);
        titleBlock.add(Box.createVerticalStrut(3));
        titleBlock.add(pageTitle);

        globalSearchField = createTextField();
        globalSearchField.setToolTipText(
            "Search item name, category, description, location, or status"
        );
        globalSearchField.setPreferredSize(new Dimension(250, 36));
        globalSearchField.addActionListener(event -> performSearch());
        JButton searchButton = createActionButton("Search");
        searchButton.addActionListener(event -> performSearch());

        JLabel profile = new JLabel("UF   Admin workspace");
        profile.setForeground(TEXT);
        profile.setFont(new Font("Segoe UI", Font.BOLD, 11));

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        headerRight.setOpaque(false);
        headerRight.add(globalSearchField);
        headerRight.add(searchButton);
        headerRight.add(profile);

        header.add(titleBlock, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);

        pageHost.setBackground(MAIN_BACKGROUND);
        pageHost.setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));

        main.add(header, BorderLayout.NORTH);
        main.add(pageHost, BorderLayout.CENTER);
        return main;
    }

    private void showPage(String title) {
        pageTitle.setText(title);

        for (Map.Entry<String, JButton> entry : navigationButtons.entrySet()) {
            boolean active = entry.getKey().equals(title);
            JButton button = entry.getValue();
            button.setBackground(active ? CARD : SIDEBAR_SURFACE);
            button.setForeground(active ? TEXT : MUTED);
            button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(
                    0, 3, 0, 0, active ? ACTIVE_NAV : SIDEBAR_SURFACE
                ),
                BorderFactory.createEmptyBorder(10, 9, 10, 10)
            ));
        }

        pageHost.removeAll();
        if ("Dashboard".equals(title)) {
            pageHost.add(createDashboard(), BorderLayout.CENTER);
            loadDashboardCounts();
        } else if ("Lost Items".equals(title)) {
            pageHost.add(createItemTablePage("LOST", null), BorderLayout.CENTER);
        } else if ("Found Items".equals(title)) {
            pageHost.add(createItemTablePage("FOUND", null), BorderLayout.CENTER);
        } else if ("All Items".equals(title)) {
            pageHost.add(createItemTablePage("ALL", null), BorderLayout.CENTER);
        } else if ("Search Results".equals(title)) {
            pageHost.add(
                createItemTablePage("SEARCH", currentSearchTerm),
                BorderLayout.CENTER
            );
        } else if ("Report Item".equals(title)) {
            pageHost.add(createReportItemPage(), BorderLayout.CENTER);
        } else if ("Manage Claims".equals(title)) {
            pageHost.add(createClaimsPage(), BorderLayout.CENTER);
        } else if ("Manage Users".equals(title)) {
            pageHost.add(createUsersPage(), BorderLayout.CENTER);
        } else if ("Reports & Analytics".equals(title)) {
            pageHost.add(createAnalyticsPage(), BorderLayout.CENTER);
        } else if ("Activity Logs".equals(title)) {
            pageHost.add(createActivityLogsPage(), BorderLayout.CENTER);
        } else if ("Settings".equals(title)) {
            pageHost.add(createSettingsPage(), BorderLayout.CENTER);
        } else if ("Saved Items".equals(title)) {
            pageHost.add(createSavedItemsPage(), BorderLayout.CENTER);
        } else if ("How It Works".equals(title)) {
            pageHost.add(createHowItWorksPage(), BorderLayout.CENTER);
        } else if ("Help & FAQs".equals(title)) {
            pageHost.add(createFaqPage(), BorderLayout.CENTER);
        } else if ("About".equals(title)) {
            pageHost.add(createAboutPage(), BorderLayout.CENTER);
        } else {
            pageHost.add(createUnknownPage(title), BorderLayout.CENTER);
        }

        pageHost.revalidate();
        pageHost.repaint();
    }

    private void performSearch() {
        String query = globalSearchField.getText().trim();
        if (query.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Enter a search term.",
                "Search items",
                JOptionPane.INFORMATION_MESSAGE
            );
            globalSearchField.requestFocusInWindow();
            return;
        }

        currentSearchTerm = query;
        showPage("Search Results");
    }

    private JPanel createDashboard() {
        dashboardCountValues.clear();
        JPanel dashboard = new JPanel();
        dashboard.setOpaque(false);
        dashboard.setLayout(new BoxLayout(dashboard, BoxLayout.Y_AXIS));

        JPanel welcome = new JPanel(new BorderLayout());
        welcome.setOpaque(false);
        welcome.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        JPanel welcomeText = new JPanel();
        welcomeText.setOpaque(false);
        welcomeText.setLayout(new BoxLayout(welcomeText, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Campus inventory snapshot");
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JLabel description = new JLabel(
            "A desktop workspace for campus lost-and-found operations."
        );
        description.setForeground(MUTED);
        description.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        dashboardStatusLabel = new JLabel("Loading live database statistics...");
        dashboardStatusLabel.setForeground(MUTED);
        dashboardStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));

        welcomeText.add(heading);
        welcomeText.add(Box.createVerticalStrut(5));
        welcomeText.add(description);
        welcomeText.add(Box.createVerticalStrut(3));
        welcomeText.add(dashboardStatusLabel);
        welcome.add(welcomeText, BorderLayout.WEST);

        JButton refreshButton = createActionButton("Refresh");
        refreshButton.addActionListener(event -> loadDashboardCounts());
        welcome.add(refreshButton, BorderLayout.EAST);

        JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 0));
        metrics.setOpaque(false);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        metrics.setAlignmentX(Component.LEFT_ALIGNMENT);
        metrics.add(createMetricCard("TOTAL ITEMS"));
        metrics.add(createMetricCard("LOST ITEMS"));
        metrics.add(createMetricCard("FOUND ITEMS"));
        metrics.add(createMetricCard("PENDING CLAIMS"));

        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 0));
        lower.setOpaque(false);
        lower.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        lower.add(createRecentItemsPanel());
        lower.add(createActivityPanel());

        dashboard.add(welcome);
        dashboard.add(metrics);
        dashboard.add(lower);
        dashboard.add(Box.createVerticalGlue());
        return dashboard;
    }

    private JPanel createMetricCard(String label) {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(14, 15, 12, 12)
        ));

        JLabel caption = new JLabel(label);
        caption.setForeground(MUTED);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 10));

        JLabel value = new JLabel("—");
        value.setForeground(TEXT);
        value.setFont(new Font("Segoe UI", Font.BOLD, 25));
        dashboardCountValues.put(label, value);

        JLabel note = new JLabel("Live MySQL count");
        note.setForeground(MUTED);
        note.setFont(new Font("Segoe UI", Font.PLAIN, 9));

        card.add(caption);
        card.add(Box.createVerticalStrut(5));
        card.add(value);
        card.add(Box.createVerticalStrut(2));
        card.add(note);
        return card;
    }

    private JButton createActionButton(String label) {
        JButton button = new JButton(label);
        button.setBackground(PRIMARY_BUTTON);
        button.setForeground(TEXT);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(8, 14, 8, 14)
        ));
        return button;
    }

    private JPanel createItemTablePage(String itemType, String searchTerm) {
        String title = "LOST".equals(itemType) ? "Lost Items"
            : "FOUND".equals(itemType) ? "Found Items"
            : "ALL".equals(itemType) ? "All Items"
            : "Search Results";
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel headingText = new JPanel();
        headingText.setOpaque(false);
        headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(TEXT);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        String detailText = "SEARCH".equals(itemType)
            ? "Matching live records for: " + searchTerm
            : "Live records from the campus database";
        JLabel detailLabel = new JLabel(detailText);
        detailLabel.setForeground(MUTED);
        detailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        headingText.add(titleLabel);
        headingText.add(Box.createVerticalStrut(4));
        headingText.add(detailLabel);

        JButton refreshButton = createActionButton("Refresh");
        JButton saveButton = createActionButton("Save Selected");
        JButton resolveButton = createActionButton("Mark Resolved");
        JPanel headingActions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 6, 0)
        );
        headingActions.setOpaque(false);
        headingActions.add(resolveButton);
        headingActions.add(saveButton);
        headingActions.add(refreshButton);
        heading.add(headingText, BorderLayout.WEST);
        heading.add(headingActions, BorderLayout.EAST);

        DefaultTableModel model = createTableModel(new String[] {
            "ID", "ITEM", "CATEGORY", "DESCRIPTION", "LOCATION", "DATE", "STATUS"
        });
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);

        JLabel status = new JLabel("Loading live records...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        refreshButton.addActionListener(
            event -> loadItems(
                itemType, searchTerm, model, status, refreshButton
            )
        );
        saveButton.addActionListener(
            event -> saveSelectedItem(table, model, status, saveButton)
        );
        resolveButton.addActionListener(
            event -> markSelectedItemResolved(
                table, model, itemType, searchTerm, status, resolveButton,
                refreshButton
            )
        );
        page.add(heading, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        loadItems(itemType, searchTerm, model, status, refreshButton);
        return page;
    }

    private void saveSelectedItem(
            JTable table, DefaultTableModel model, JLabel status,
            JButton saveButton) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(
                this,
                "Select an item before saving it.",
                "No item selected",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        int itemId = ((Number) model.getValueAt(modelRow, 0)).intValue();
        saveButton.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return itemService.saveItem(itemService.getFirstUserId(), itemId);
            }

            @Override
            protected void done() {
                saveButton.setEnabled(true);
                try {
                    boolean saved = get();
                    status.setText(saved
                        ? "Item saved to the default registered account."
                        : "This item is already saved.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Saving the item was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not save item: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void markSelectedItemResolved(
            JTable table, DefaultTableModel model, String itemType,
            String searchTerm, JLabel status, JButton resolveButton,
            JButton refreshButton) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(
                this,
                "Select an item before changing its status.",
                "No item selected",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        if (APP_PREFERENCES.getBoolean("confirmStatusChanges", true)) {
            int choice = JOptionPane.showConfirmDialog(
                this,
                "Mark the selected item as resolved?",
                "Confirm status change",
                JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        int modelRow = table.convertRowIndexToModel(selectedRow);
        int itemId = ((Number) model.getValueAt(modelRow, 0)).intValue();
        resolveButton.setEnabled(false);
        refreshButton.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return itemService.updateItemStatusWithAudit(
                    itemId, "RESOLVED"
                );
            }

            @Override
            protected void done() {
                resolveButton.setEnabled(true);
                refreshButton.setEnabled(true);
                try {
                    boolean updated = get();
                    status.setText(updated
                        ? "Item marked resolved; activity was recorded."
                        : "Item is already resolved.");
                    loadItems(
                        itemType, searchTerm, model, status, refreshButton
                    );
                    loadDashboardCounts();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Status update was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not update item: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private DefaultTableModel createTableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        table.setBackground(CARD);
        table.setForeground(TEXT);
        table.setSelectionBackground(SECONDARY_SURFACE);
        table.setSelectionForeground(TEXT);
        table.setGridColor(BORDER);
        table.setShowGrid(true);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 9));
        table.getTableHeader().setForeground(MUTED);
        table.getTableHeader().setBackground(HEADER);
        table.getTableHeader().setBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER)
        );
        return table;
    }

    private void styleScrollPane(JScrollPane scroll, Color surface) {
        scroll.setBackground(surface);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(surface);
        scroll.getVerticalScrollBar().setUI(new ThemeScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new ThemeScrollBarUI());
        scroll.getVerticalScrollBar().setBackground(surface);
        scroll.getVerticalScrollBar().setForeground(SECONDARY_SURFACE);
        scroll.getHorizontalScrollBar().setBackground(surface);
        scroll.getHorizontalScrollBar().setForeground(SECONDARY_SURFACE);
    }

    private void loadItems(
            String itemType, String searchTerm, DefaultTableModel model,
            JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading live records...");

        new SwingWorker<List<Item>, Void>() {
            @Override
            protected List<Item> doInBackground() throws Exception {
                if ("SEARCH".equals(itemType)) {
                    return itemService.searchItems(searchTerm);
                }
                if ("ALL".equals(itemType)) {
                    return itemService.getAllItems();
                }
                return itemService.getItemsByType(itemType);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<Item> items = get();
                    model.setRowCount(0);
                    for (Item item : items) {
                        model.addRow(new Object[] {
                            item.getItemId(),
                            item.getItemName(),
                            item.getCategory(),
                            item.getDescription(),
                            item.getLocation(),
                            item.getItemDate(),
                            item.getStatus()
                        });
                    }
                    String recordType = "SEARCH".equals(itemType)
                        ? "matching"
                        : "ALL".equals(itemType)
                            ? "item"
                            : itemType.toLowerCase();
                    status.setText(items.isEmpty()
                        ? "No " + recordType + " records found."
                        : "Showing " + items.size() + " live "
                            + recordType + " records.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load records: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void loadDashboardCounts() {
        if (dashboardStatusLabel == null) {
            return;
        }

        dashboardStatusLabel.setText("Loading live database statistics...");
        for (JLabel value : dashboardCountValues.values()) {
            value.setText("...");
        }

        new SwingWorker<ItemService.DashboardCounts, Void>() {
            @Override
            protected ItemService.DashboardCounts doInBackground()
                    throws Exception {
                return itemService.getDashboardCounts();
            }

            @Override
            protected void done() {
                try {
                    ItemService.DashboardCounts counts = get();
                    setDashboardCount("TOTAL ITEMS", counts.getTotalItems());
                    setDashboardCount("LOST ITEMS", counts.getLostItems());
                    setDashboardCount("FOUND ITEMS", counts.getFoundItems());
                    setDashboardCount(
                        "PENDING CLAIMS", counts.getPendingClaims()
                    );
                    dashboardStatusLabel.setText("Live counts from MySQL");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    setDashboardLoadError("Loading statistics was interrupted.");
                } catch (ExecutionException exception) {
                    setDashboardLoadError(
                        "Database error: " + getErrorMessage(exception)
                    );
                }
            }
        }.execute();
    }

    private void setDashboardCount(String label, int count) {
        JLabel value = dashboardCountValues.get(label);
        if (value != null) {
            value.setText(Integer.toString(count));
        }
    }

    private void setDashboardLoadError(String message) {
        for (JLabel value : dashboardCountValues.values()) {
            value.setText("—");
        }
        dashboardStatusLabel.setText(message);
    }

    private String getErrorMessage(Exception exception) {
        Throwable cause = exception instanceof ExecutionException
            ? exception.getCause()
            : exception;
        if (cause == null || cause.getMessage() == null
                || cause.getMessage().trim().isEmpty()) {
            return "Unexpected database error.";
        }
        return cause.getMessage();
    }

    private JPanel createReportItemPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Report an Item");
        title.setForeground(TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel subtitle = new JLabel(
            "Add a lost or found item to the campus database."
        );
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);

        JTextField nameField = createTextField();
        JComboBox<String> categoryField = new JComboBox<>(ITEM_CATEGORIES);
        categoryField.setEditable(true);
        categoryField.setSelectedIndex(-1);
        categoryField.setBackground(SECONDARY_SURFACE);
        categoryField.setForeground(TEXT);
        categoryField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        Component categoryEditor = categoryField.getEditor().getEditorComponent();
        if (categoryEditor instanceof JTextField) {
            styleTextField((JTextField) categoryEditor);
        }

        JTextArea descriptionField = new JTextArea(5, 30);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        descriptionField.setBackground(SECONDARY_SURFACE);
        descriptionField.setForeground(TEXT);
        descriptionField.setCaretColor(TEXT);
        descriptionField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        descriptionField.setBorder(
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        );
        JScrollPane descriptionScroll = new JScrollPane(descriptionField);
        styleScrollPane(descriptionScroll, SECONDARY_SURFACE);

        JTextField locationField = createTextField();
        JTextField dateField = createTextField();
        dateField.setText(LocalDate.now().toString());
        JComboBox<String> typeField = new JComboBox<>(
            new String[] {"LOST", "FOUND"}
        );
        typeField.setBackground(SECONDARY_SURFACE);
        typeField.setForeground(TEXT);
        typeField.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JPanel form = new JPanel();
        form.setBackground(CARD);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(20, 22, 20, 22)
        ));
        addFormField(form, "Item name *", nameField);
        addFormField(form, "Category *", categoryField);
        addFormField(form, "Description", descriptionScroll);
        addFormField(form, "Location *", locationField);
        addFormField(form, "Date (YYYY-MM-DD) *", dateField);
        addFormField(form, "Item type *", typeField);

        JButton submitButton = createActionButton("Submit Report");
        submitButton.addActionListener(event -> submitReport(
            nameField, categoryField, descriptionField, locationField,
            dateField, typeField, submitButton
        ));
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionRow.add(submitButton);
        form.add(actionRow);

        JScrollPane formScroll = new JScrollPane(form);
        styleScrollPane(formScroll, CARD);
        page.add(heading, BorderLayout.NORTH);
        page.add(formScroll, BorderLayout.CENTER);
        return page;
    }

    private JTextField createTextField() {
        JTextField field = new JTextField();
        styleTextField(field);
        return field;
    }

    private void styleTextField(JTextField field) {
        field.setBackground(SECONDARY_SURFACE);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
    }

    private void addFormField(JPanel form, String labelText, Component input) {
        JPanel row = new JPanel(new BorderLayout(0, 5));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        JLabel label = new JLabel(labelText);
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        row.add(label, BorderLayout.NORTH);
        row.add(input, BorderLayout.CENTER);
        form.add(row);
        form.add(Box.createVerticalStrut(12));
    }

    private void submitReport(
            JTextField nameField, JComboBox<String> categoryField,
            JTextArea descriptionField, JTextField locationField,
            JTextField dateField, JComboBox<String> typeField,
            JButton submitButton) {
        String itemName = nameField.getText().trim();
        Object categoryValue = categoryField.getEditor().getItem();
        String category = categoryValue == null
            ? ""
            : categoryValue.toString().trim();
        String description = descriptionField.getText().trim();
        String location = locationField.getText().trim();
        String itemType = String.valueOf(typeField.getSelectedItem());

        if (itemName.isEmpty() || category.isEmpty() || location.isEmpty()
                || dateField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Please fill in the item name, category, location, and date.",
                "Missing required information",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        final LocalDate itemDate;
        try {
            itemDate = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException exception) {
            JOptionPane.showMessageDialog(
                this,
                "Enter a valid date in YYYY-MM-DD format.",
                "Invalid date",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        submitButton.setEnabled(false);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                int userId = itemService.getFirstUserId();
                Item item = new Item(
                    userId, itemName, category, description, location,
                    itemDate.toString(), itemType, itemType
                );
                return itemService.createItem(item);
            }

            @Override
            protected void done() {
                submitButton.setEnabled(true);
                try {
                    int itemId = get();
                    JOptionPane.showMessageDialog(
                        UniFindApp.this,
                        "Item reported successfully. Item ID: " + itemId,
                        "Report saved",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                    nameField.setText("");
                    categoryField.setSelectedIndex(-1);
                    categoryField.getEditor().setItem("");
                    descriptionField.setText("");
                    locationField.setText("");
                    dateField.setText(LocalDate.now().toString());
                    typeField.setSelectedIndex(0);
                    loadDashboardCounts();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showReportError("Report submission was interrupted.");
                } catch (ExecutionException exception) {
                    showReportError(getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void showReportError(String message) {
        JOptionPane.showMessageDialog(
            this,
            "The item was not saved. " + message,
            "Report failed",
            JOptionPane.ERROR_MESSAGE
        );
    }

    private JPanel createClaimsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel headingText = new JPanel();
        headingText.setOpaque(false);
        headingText.setLayout(new BoxLayout(headingText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Manage Claims");
        title.setForeground(TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel subtitle = new JLabel("Review and update claim statuses.");
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        headingText.add(title);
        headingText.add(Box.createVerticalStrut(4));
        headingText.add(subtitle);

        JButton refreshButton = createActionButton("Refresh");
        heading.add(headingText, BorderLayout.WEST);
        heading.add(refreshButton, BorderLayout.EAST);

        DefaultTableModel model = createTableModel(new String[] {
            "CLAIM ID", "ITEM ID", "ITEM", "USER ID",
            "CLAIM DESCRIPTION", "DATE", "STATUS"
        });
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);

        JLabel statusMessage = new JLabel("Loading claims...");
        statusMessage.setForeground(MUTED);
        statusMessage.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JComboBox<String> statusField = new JComboBox<>(
            new String[] {"PENDING", "APPROVED", "REJECTED"}
        );
        statusField.setBackground(SECONDARY_SURFACE);
        statusField.setForeground(TEXT);
        statusField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JButton updateButton = createActionButton("Update Status");
        updateButton.setEnabled(false);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            int selectedRow = table.getSelectedRow();
            updateButton.setEnabled(selectedRow >= 0);
            if (selectedRow >= 0) {
                int modelRow = table.convertRowIndexToModel(selectedRow);
                statusField.setSelectedItem(model.getValueAt(modelRow, 6));
            }
        });

        updateButton.addActionListener(event -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow < 0) {
                JOptionPane.showMessageDialog(
                    this,
                    "Select a claim before updating its status.",
                    "No claim selected",
                    JOptionPane.INFORMATION_MESSAGE
                );
                return;
            }

            int modelRow = table.convertRowIndexToModel(selectedRow);
            int claimId = ((Number) model.getValueAt(modelRow, 0)).intValue();
            String nextStatus = String.valueOf(statusField.getSelectedItem());
            updateButton.setEnabled(false);
            refreshButton.setEnabled(false);

            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    return itemService.updateClaimStatus(claimId, nextStatus);
                }

                @Override
                protected void done() {
                    refreshButton.setEnabled(true);
                    try {
                        boolean changed = get();
                        JOptionPane.showMessageDialog(
                            UniFindApp.this,
                            changed
                                ? "Claim status updated."
                                : "The claim already has that status.",
                            "Manage Claims",
                            JOptionPane.INFORMATION_MESSAGE
                        );
                        loadClaims(model, statusMessage, refreshButton);
                        loadDashboardCounts();
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        updateButton.setEnabled(table.getSelectedRow() >= 0);
                        showClaimError("Claim update was interrupted.");
                    } catch (ExecutionException exception) {
                        updateButton.setEnabled(table.getSelectedRow() >= 0);
                        showClaimError(getErrorMessage(exception));
                    }
                }
            }.execute();
        });

        refreshButton.addActionListener(
            event -> loadClaims(model, statusMessage, refreshButton)
        );

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        JLabel statusLabel = new JLabel("New status:");
        statusLabel.setForeground(TEXT);
        controls.add(statusLabel);
        controls.add(statusField);
        controls.add(updateButton);

        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setOpaque(false);
        bottom.add(statusMessage, BorderLayout.WEST);
        bottom.add(controls, BorderLayout.EAST);

        page.add(heading, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        page.add(bottom, BorderLayout.SOUTH);
        loadClaims(model, statusMessage, refreshButton);
        return page;
    }

    private void loadClaims(
            DefaultTableModel model, JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading claims...");

        new SwingWorker<List<ItemService.Claim>, Void>() {
            @Override
            protected List<ItemService.Claim> doInBackground()
                    throws Exception {
                return itemService.getClaims();
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<ItemService.Claim> claims = get();
                    model.setRowCount(0);
                    for (ItemService.Claim claim : claims) {
                        model.addRow(new Object[] {
                            claim.getClaimId(),
                            claim.getItemId(),
                            claim.getItemName(),
                            claim.getUserId(),
                            claim.getDescription(),
                            claim.getDate(),
                            claim.getStatus()
                        });
                    }
                    status.setText(claims.isEmpty()
                        ? "No claims found in the database."
                        : "Showing " + claims.size() + " live claims.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading claims was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load claims: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void showClaimError(String message) {
        JOptionPane.showMessageDialog(
            this,
            "The claim status was not updated. " + message,
            "Claim update failed",
            JOptionPane.ERROR_MESSAGE
        );
    }

    private void loadRecentItems(
            DefaultTableModel model, JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading recent items...");
        new SwingWorker<List<Item>, Void>() {
            @Override
            protected List<Item> doInBackground() throws Exception {
                return itemService.getRecentItems(6);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<Item> items = get();
                    model.setRowCount(0);
                    for (Item item : items) {
                        model.addRow(new Object[] {
                            item.getItemName(), item.getItemType(),
                            item.getLocation(), item.getItemDate(),
                            item.getStatus()
                        });
                    }
                    status.setText(items.isEmpty()
                        ? "No items have been reported."
                        : "Showing " + items.size() + " recent items.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading recent items was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load recent items: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void loadActivityRows(
            String search, int limit, DefaultTableModel model,
            JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading activity...");
        new SwingWorker<List<ItemService.ActivityRecord>, Void>() {
            @Override
            protected List<ItemService.ActivityRecord> doInBackground()
                    throws Exception {
                return itemService.getActivityLogs(search, limit);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<ItemService.ActivityRecord> logs = get();
                    model.setRowCount(0);
                    for (ItemService.ActivityRecord log : logs) {
                        String time = log.getOccurredAt() == null
                            ? ""
                            : log.getOccurredAt().toLocalDateTime()
                                .toString().replace('T', ' ');
                        String recordId = log.getRecordId() == null
                            ? ""
                            : log.getRecordId().toString();
                        if (model.getColumnCount() == 4) {
                            model.addRow(new Object[] {
                                log.getAction(), log.getRecordType(),
                                recordId, time
                            });
                        } else {
                            model.addRow(new Object[] {
                                time, log.getAction(), log.getRecordType(),
                                recordId, log.getDetails()
                            });
                        }
                    }
                    status.setText(logs.isEmpty()
                        ? "No activity has been recorded."
                        : "Showing " + logs.size() + " activity records.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading activity was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load activity: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private JPanel createUsersPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel headingText = createHeadingText(
            "Manage Users",
            "Registered accounts from MySQL. This screen is read-only."
        );
        JTextField searchField = createTextField();
        searchField.setPreferredSize(new Dimension(180, 36));
        searchField.setToolTipText(
            "Search visible fields; sensitive fields require ADMIN access"
        );
        JButton searchButton = createActionButton("Search");
        JButton refreshButton = createActionButton("Refresh");
        JButton accessButton = createActionButton(
            adminUserDetailsUnlocked ? "Hide Sensitive Fields" : "Admin Sign In"
        );

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(searchField);
        actions.add(searchButton);
        actions.add(refreshButton);
        actions.add(accessButton);
        heading.add(headingText, BorderLayout.WEST);
        heading.add(actions, BorderLayout.EAST);

        DefaultTableModel model = createTableModel(new String[] {
            "USER ID", "NAME", "EMAIL", "STUDENT ID", "DEPARTMENT", "ROLE"
        });
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);
        JLabel status = new JLabel();
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        Runnable refresh = () -> loadUsers(
            searchField.getText().trim(), model, status, refreshButton
        );
        searchButton.addActionListener(event -> refresh.run());
        searchField.addActionListener(event -> refresh.run());
        refreshButton.addActionListener(event -> refresh.run());
        accessButton.addActionListener(event -> {
            if (adminUserDetailsUnlocked) {
                adminUserDetailsUnlocked = false;
                accessButton.setText("Admin Sign In");
                refresh.run();
            } else {
                promptAdminSignIn(
                    searchField.getText().trim(), model, status,
                    refreshButton, accessButton
                );
            }
        });

        page.add(heading, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        refresh.run();
        return page;
    }

    private void loadUsers(
            String search, DefaultTableModel model, JLabel status,
            JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading registered users...");
        boolean includeSensitive = adminUserDetailsUnlocked;
        new SwingWorker<List<ItemService.UserRecord>, Void>() {
            @Override
            protected List<ItemService.UserRecord> doInBackground()
                    throws Exception {
                return itemService.getUsers(search, includeSensitive);
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<ItemService.UserRecord> users = get();
                    model.setRowCount(0);
                    for (ItemService.UserRecord user : users) {
                        model.addRow(new Object[] {
                            user.getUserId(),
                            user.getName(),
                            user.getEmail() == null
                                ? "Restricted" : user.getEmail(),
                            user.getStudentId() == null
                                ? "Restricted" : user.getStudentId(),
                            user.getDepartment(),
                            user.getRole()
                        });
                    }
                    status.setText(includeSensitive
                        ? "ADMIN view: sensitive fields are visible; user records are not editable."
                        : "Showing " + users.size()
                            + " registered users. Email and student ID are restricted "
                            + "until ADMIN sign-in.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading users was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load users: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void promptAdminSignIn(
            String search, DefaultTableModel model, JLabel status,
            JButton refreshButton, JButton accessButton) {
        JTextField emailField = createTextField();
        JPasswordField passwordField = new JPasswordField();
        styleTextField(passwordField);
        JPanel credentials = new JPanel(new GridLayout(0, 1, 0, 6));
        credentials.setPreferredSize(new Dimension(320, 100));
        credentials.add(new JLabel("ADMIN account email"));
        credentials.add(emailField);
        credentials.add(new JLabel("Password"));
        credentials.add(passwordField);
        int choice = JOptionPane.showConfirmDialog(
            this,
            credentials,
            "Unlock sensitive user fields",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String email = emailField.getText().trim();
        char[] password = passwordField.getPassword();
        if (email.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            JOptionPane.showMessageDialog(
                this,
                "Enter both an ADMIN email and password.",
                "Sign-in required",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        refreshButton.setEnabled(false);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                try {
                    return itemService.authenticateAdmin(email, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    if (get() > 0) {
                        adminUserDetailsUnlocked = true;
                        accessButton.setText("Hide Sensitive Fields");
                        loadUsers(search, model, status, refreshButton);
                    } else {
                        JOptionPane.showMessageDialog(
                            UniFindApp.this,
                            "No matching ADMIN account was found.",
                            "Access denied",
                            JOptionPane.ERROR_MESSAGE
                        );
                        loadUsers(search, model, status, refreshButton);
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("ADMIN sign-in was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not verify ADMIN access: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private JPanel createAnalyticsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.add(createHeadingText(
            "Reports & Analytics",
            "Live totals and distributions calculated from database records."
        ), BorderLayout.WEST);
        JButton refreshButton = createActionButton("Refresh");
        heading.add(refreshButton, BorderLayout.EAST);

        JPanel metrics = new JPanel(new GridLayout(1, 4, 10, 0));
        metrics.setOpaque(false);
        Map<String, JLabel> values = new LinkedHashMap<>();
        metrics.add(createAnalyticsMetric("TOTAL ITEMS", values));
        metrics.add(createAnalyticsMetric("LOST ITEMS", values));
        metrics.add(createAnalyticsMetric("FOUND ITEMS", values));
        metrics.add(createAnalyticsMetric("RESOLVED ITEMS", values));

        BarChartPanel itemChart = new BarChartPanel("Lost vs Found");
        BarChartPanel claimChart = new BarChartPanel("Claims by Status");
        BarChartPanel categoryChart = new BarChartPanel("Items by Category");
        JPanel upperCharts = new JPanel(new GridLayout(1, 2, 12, 0));
        upperCharts.setOpaque(false);
        upperCharts.add(itemChart);
        upperCharts.add(claimChart);
        JPanel chartArea = new JPanel(new GridLayout(2, 1, 0, 12));
        chartArea.setOpaque(false);
        chartArea.add(upperCharts);
        chartArea.add(categoryChart);

        JLabel claimsSummary = new JLabel("Loading claim statistics...");
        claimsSummary.setForeground(MUTED);
        claimsSummary.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JLabel status = new JLabel("Loading analytics...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.add(claimsSummary, BorderLayout.WEST);
        footer.add(status, BorderLayout.SOUTH);

        refreshButton.addActionListener(event -> loadAnalytics(
            values, itemChart, claimChart, categoryChart, claimsSummary,
            status, refreshButton
        ));
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(metrics, BorderLayout.NORTH);
        content.add(chartArea, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);
        page.add(content, BorderLayout.CENTER);
        page.add(footer, BorderLayout.SOUTH);
        loadAnalytics(
            values, itemChart, claimChart, categoryChart, claimsSummary,
            status, refreshButton
        );
        return page;
    }

    private JPanel createAnalyticsMetric(
            String label, Map<String, JLabel> values) {
        JPanel card = new JPanel();
        card.setBackground(CARD);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(12, 14, 12, 12)
        ));
        JLabel caption = new JLabel(label);
        caption.setForeground(MUTED);
        caption.setFont(new Font("Segoe UI", Font.BOLD, 10));
        JLabel value = new JLabel("...");
        value.setForeground(TEXT);
        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        values.put(label, value);
        card.add(caption);
        card.add(Box.createVerticalStrut(5));
        card.add(value);
        return card;
    }

    private void loadAnalytics(
            Map<String, JLabel> values, BarChartPanel itemChart,
            BarChartPanel claimChart, BarChartPanel categoryChart,
            JLabel claimsSummary, JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading database analytics...");
        new SwingWorker<ItemService.AnalyticsSnapshot, Void>() {
            @Override
            protected ItemService.AnalyticsSnapshot doInBackground()
                    throws Exception {
                return itemService.getAnalyticsSnapshot();
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    ItemService.AnalyticsSnapshot snapshot = get();
                    values.get("TOTAL ITEMS").setText(
                        Integer.toString(snapshot.getTotalItems())
                    );
                    values.get("LOST ITEMS").setText(
                        Integer.toString(snapshot.getLostItems())
                    );
                    values.get("FOUND ITEMS").setText(
                        Integer.toString(snapshot.getFoundItems())
                    );
                    values.get("RESOLVED ITEMS").setText(
                        Integer.toString(snapshot.getResolvedItems())
                    );
                    Map<String, Integer> itemTypes = new LinkedHashMap<>();
                    itemTypes.put("Lost", snapshot.getLostItems());
                    itemTypes.put("Found", snapshot.getFoundItems());
                    itemChart.setData(itemTypes);
                    claimChart.setData(snapshot.getClaimStatuses());
                    categoryChart.setData(snapshot.getCategories());
                    claimsSummary.setText(
                        formatClaimSummary(snapshot.getClaimStatuses())
                    );
                    status.setText("All values are based on current MySQL records.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading analytics was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load analytics: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private String formatClaimSummary(Map<String, Integer> claimStatuses) {
        int pending = claimStatuses.containsKey("PENDING")
            ? claimStatuses.get("PENDING") : 0;
        int approved = claimStatuses.containsKey("APPROVED")
            ? claimStatuses.get("APPROVED") : 0;
        int rejected = claimStatuses.containsKey("REJECTED")
            ? claimStatuses.get("REJECTED") : 0;
        return "Claims  |  Pending: " + pending + "  Approved: " + approved
            + "  Rejected: " + rejected;
    }

    private JPanel createActivityLogsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.add(createHeadingText(
            "Activity Logs",
            "Audited item reports, item status changes, and claim decisions."
        ), BorderLayout.WEST);
        JTextField searchField = createTextField();
        searchField.setPreferredSize(new Dimension(180, 36));
        searchField.setToolTipText(
            "Search action, record type, record ID, or details"
        );
        JButton searchButton = createActionButton("Search");
        JButton refreshButton = createActionButton("Refresh");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(searchField);
        actions.add(searchButton);
        actions.add(refreshButton);
        heading.add(actions, BorderLayout.EAST);

        DefaultTableModel model = createTableModel(new String[] {
            "DATE / TIME", "ACTION", "RECORD TYPE", "RECORD ID", "DETAILS"
        });
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);
        JLabel status = new JLabel("Loading activity history...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        Runnable refresh = () -> loadActivityRows(
            searchField.getText().trim(), 500, model, status, refreshButton
        );
        searchButton.addActionListener(event -> refresh.run());
        searchField.addActionListener(event -> refresh.run());
        refreshButton.addActionListener(event -> refresh.run());
        page.add(heading, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        refresh.run();
        return page;
    }

    private JPanel createSavedItemsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.add(createHeadingText(
            "Saved Items",
            "Bookmarks are stored for the first registered account; save items from any item list."
        ), BorderLayout.WEST);
        JButton removeButton = createActionButton("Remove Selected");
        JButton refreshButton = createActionButton("Refresh");
        removeButton.setEnabled(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(removeButton);
        actions.add(refreshButton);
        heading.add(actions, BorderLayout.EAST);

        DefaultTableModel model = createTableModel(new String[] {
            "ID", "ITEM", "CATEGORY", "DESCRIPTION", "LOCATION", "DATE", "STATUS"
        });
        JTable table = createStyledTable(model);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                removeButton.setEnabled(table.getSelectedRow() >= 0);
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);
        JLabel status = new JLabel("Loading saved items...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        refreshButton.addActionListener(
            event -> loadSavedItems(model, status, refreshButton)
        );
        removeButton.addActionListener(event -> removeSelectedSavedItem(
            table, model, status, removeButton, refreshButton
        ));
        page.add(heading, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        page.add(status, BorderLayout.SOUTH);
        loadSavedItems(model, status, refreshButton);
        return page;
    }

    private void loadSavedItems(
            DefaultTableModel model, JLabel status, JButton refreshButton) {
        refreshButton.setEnabled(false);
        status.setText("Loading saved items...");
        new SwingWorker<List<Item>, Void>() {
            @Override
            protected List<Item> doInBackground() throws Exception {
                return itemService.getSavedItems(itemService.getFirstUserId());
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    List<Item> items = get();
                    model.setRowCount(0);
                    for (Item item : items) {
                        model.addRow(new Object[] {
                            item.getItemId(), item.getItemName(),
                            item.getCategory(), item.getDescription(),
                            item.getLocation(), item.getItemDate(),
                            item.getStatus()
                        });
                    }
                    status.setText(items.isEmpty()
                        ? "No items are saved for the default account."
                        : "Showing " + items.size() + " saved items.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setText("Loading saved items was interrupted.");
                } catch (ExecutionException exception) {
                    status.setText("Could not load saved items: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private void removeSelectedSavedItem(
            JTable table, DefaultTableModel model, JLabel status,
            JButton removeButton, JButton refreshButton) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        if (APP_PREFERENCES.getBoolean("confirmStatusChanges", true)) {
            int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove this item from Saved Items?",
                "Remove bookmark",
                JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        int itemId = ((Number) model.getValueAt(modelRow, 0)).intValue();
        removeButton.setEnabled(false);
        refreshButton.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return itemService.removeSavedItem(
                    itemService.getFirstUserId(), itemId
                );
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    boolean removed = get();
                    status.setText(removed
                        ? "Bookmark removed."
                        : "The bookmark was not found.");
                    loadSavedItems(model, status, refreshButton);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    removeButton.setEnabled(table.getSelectedRow() >= 0);
                    status.setText("Removing the bookmark was interrupted.");
                } catch (ExecutionException exception) {
                    removeButton.setEnabled(table.getSelectedRow() >= 0);
                    status.setText("Could not remove bookmark: "
                        + getErrorMessage(exception));
                }
            }
        }.execute();
    }

    private JPanel createSettingsPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.add(createHeadingText(
            "Settings",
            "Preferences are stored locally for this Windows user account."
        ), BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setBackground(CARD);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(20, 22, 20, 22)
        ));

        JComboBox<String> themeField = new JComboBox<>(
            new String[] {THEME_WARM, THEME_SAND}
        );
        themeField.setBackground(SECONDARY_SURFACE);
        themeField.setForeground(TEXT);
        themeField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        themeField.setSelectedItem(currentTheme);
        addFormField(form, "Application theme", themeField);

        JCheckBox confirmChanges = new JCheckBox(
            "Ask before changing item or claim status and removing bookmarks"
        );
        confirmChanges.setOpaque(false);
        confirmChanges.setForeground(TEXT);
        confirmChanges.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        confirmChanges.setSelected(
            APP_PREFERENCES.getBoolean("confirmStatusChanges", true)
        );
        addFormField(form, "Confirmation preference", confirmChanges);

        JPanel information = createInfoCard(
            "Application information",
            "UniFind - Campus Lost & Found Portal\n"
                + "Java Swing desktop application using JDBC and MySQL.\n"
                + "Database tables are not altered by these preferences."
        );
        information.setAlignmentX(Component.LEFT_ALIGNMENT);
        information.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        form.add(information);
        form.add(Box.createVerticalStrut(18));

        JLabel status = new JLabel("Theme changes reopen the window.");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JButton saveButton = createActionButton("Save Preferences");
        JButton resetButton = createActionButton("Restore Defaults");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(resetButton);
        actions.add(saveButton);
        form.add(actions);
        form.add(Box.createVerticalStrut(10));
        form.add(status);

        saveButton.addActionListener(event -> {
            String selectedTheme = String.valueOf(themeField.getSelectedItem());
            try {
                APP_PREFERENCES.put("theme", selectedTheme);
                APP_PREFERENCES.putBoolean(
                    "confirmStatusChanges", confirmChanges.isSelected()
                );
                APP_PREFERENCES.flush();
                boolean themeChanged = !selectedTheme.equals(currentTheme);
                applyThemePalette(selectedTheme);
                configureThemeDefaults();
                if (themeChanged) {
                    status.setText("Preferences saved. Reopening with the selected theme...");
                    dispose();
                    SwingUtilities.invokeLater(
                        () -> new UniFindApp().setVisible(true)
                    );
                } else {
                    status.setText("Preferences saved on this computer.");
                }
            } catch (java.util.prefs.BackingStoreException exception) {
                status.setText("Could not save preferences: "
                    + exception.getMessage());
            }
        });
        resetButton.addActionListener(event -> {
            try {
                APP_PREFERENCES.remove("theme");
                APP_PREFERENCES.remove("confirmStatusChanges");
                APP_PREFERENCES.flush();
                themeField.setSelectedItem(THEME_WARM);
                confirmChanges.setSelected(true);
                boolean themeChanged = !THEME_WARM.equals(currentTheme);
                applyThemePalette(THEME_WARM);
                configureThemeDefaults();
                if (themeChanged) {
                    dispose();
                    SwingUtilities.invokeLater(
                        () -> new UniFindApp().setVisible(true)
                    );
                } else {
                    status.setText("Default preferences restored.");
                }
            } catch (java.util.prefs.BackingStoreException exception) {
                status.setText("Could not restore defaults: "
                    + exception.getMessage());
            }
        });

        JScrollPane scroll = new JScrollPane(form);
        styleScrollPane(scroll, CARD);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel createHowItWorksPage() {
        JPanel page = createInformationPage(
            "How It Works",
            "Use these steps to report, find, and claim campus property."
        );
        JPanel steps = new JPanel();
        steps.setOpaque(false);
        steps.setLayout(new BoxLayout(steps, BoxLayout.Y_AXIS));
        addGuideStep(
            steps, "1. Report a lost item",
            "Open Report Item, select LOST, enter the item name, category, "
                + "description, last-known location and date, then submit. "
                + "The report is saved to the existing items table."
        );
        addGuideStep(
            steps, "2. Report a found item",
            "Use the same form and choose FOUND. Include where and when it "
                + "was found so the owner can identify it."
        );
        addGuideStep(
            steps, "3. Search the inventory",
            "Open All Items, Lost Items or Found Items, or use the header "
                + "search. Refresh to reload current database records. "
                + "Select a row to save it or mark it resolved."
        );
        addGuideStep(
            steps, "4. Submit or review a claim",
            "Use Manage Claims to review existing claims and update a claim "
                + "to PENDING, APPROVED or REJECTED. Status changes are logged."
        );
        addGuideStep(
            steps, "5. Save items for later",
            "Select an item in an item list and choose Save Selected. Open "
                + "Saved Items to review or remove bookmarks."
        );
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(createNavigationButton("Report Item"));
        buttons.add(createNavigationButton("All Items"));
        buttons.add(createNavigationButton("Manage Claims"));
        steps.add(Box.createVerticalStrut(8));
        steps.add(buttons);
        JScrollPane scroll = new JScrollPane(steps);
        styleScrollPane(scroll, MAIN_BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel createFaqPage() {
        JPanel page = createInformationPage(
            "Help & FAQs",
            "Common questions and practical troubleshooting."
        );
        JPanel questions = new JPanel();
        questions.setOpaque(false);
        questions.setLayout(new BoxLayout(questions, BoxLayout.Y_AXIS));
        addGuideStep(
            questions, "How do I report an item?",
            "Open Report Item, complete all required fields and submit. "
                + "Dates must use YYYY-MM-DD. A successful save displays "
                + "the new item ID."
        );
        addGuideStep(
            questions, "Why can I not see an item?",
            "Use the Lost Items, Found Items or All Items screen and press "
                + "Refresh. Search matches item ID, name, category, description, "
                + "location, type and status."
        );
        addGuideStep(
            questions, "How do I bookmark an item?",
            "Select a row in an item list and press Save Selected. Bookmarks "
                + "are stored for the first registered user because this "
                + "application currently has no user sign-in flow."
        );
        addGuideStep(
            questions, "Why are email and student ID restricted?",
            "Those fields are shown only after a matching account with the "
                + "ADMIN role authenticates. The current database has no "
                + "ADMIN account, so the sensitive fields remain hidden."
        );
        addGuideStep(
            questions, "The database cannot connect. What should I check?",
            "Start the local MySQL server, confirm the campus_lost_found "
                + "database and JDBC driver are available, then use Refresh. "
                + "The application reports database errors on the affected screen."
        );
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(createNavigationButton("Report Item"));
        buttons.add(createNavigationButton("All Items"));
        buttons.add(createNavigationButton("Settings"));
        questions.add(Box.createVerticalStrut(8));
        questions.add(buttons);
        JScrollPane scroll = new JScrollPane(questions);
        styleScrollPane(scroll, MAIN_BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel createAboutPage() {
        JPanel page = createInformationPage(
            "About UniFind",
            "A campus-focused desktop system for lost and found property."
        );
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        addGuideStep(
            content, "UniFind",
            "Campus Lost & Found Portal"
        );
        addGuideStep(
            content, "Project",
            "Project developed by Amarjyoti\nChitkara University"
        );
        addGuideStep(
            content, "Purpose",
            "UniFind helps a university community report lost or found "
                + "property, search current reports, manage claims and keep "
                + "a record of important actions."
        );
        addGuideStep(
            content, "Technologies",
            "Java, Java Swing, JDBC and MySQL"
        );
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(createNavigationButton("How It Works"));
        buttons.add(createNavigationButton("Help & FAQs"));
        content.add(buttons);
        JScrollPane scroll = new JScrollPane(content);
        styleScrollPane(scroll, MAIN_BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private JPanel createInformationPage(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.add(createHeadingText(title, subtitle), BorderLayout.NORTH);
        return page;
    }

    private void addGuideStep(JPanel parent, String title, String description) {
        JPanel card = createInfoCard(title, description);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        parent.add(card);
        parent.add(Box.createVerticalStrut(10));
    }

    private JPanel createInfoCard(String title, String description) {
        JPanel card = new JPanel(new BorderLayout(0, 7));
        card.setBackground(CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        JLabel heading = new JLabel(title);
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JTextArea body = new JTextArea(description);
        body.setEditable(false);
        body.setFocusable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setOpaque(false);
        body.setForeground(MUTED);
        body.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(heading, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JButton createNavigationButton(String destination) {
        JButton button = createActionButton(destination);
        button.addActionListener(event -> showPage(destination));
        return button;
    }

    private JPanel createHeadingText(String title, String subtitle) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel description = new JLabel(subtitle);
        description.setForeground(MUTED);
        description.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        block.add(heading);
        block.add(Box.createVerticalStrut(4));
        block.add(description);
        return block;
    }

    private JPanel createRecentItemsPanel() {
        JPanel panel = createPanel("Recent Items");

        DefaultTableModel model = createTableModel(
            new String[] {"ITEM", "TYPE", "LOCATION", "DATE", "STATUS"}
        );
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);

        JLabel status = new JLabel("Loading recent items...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JButton refresh = createActionButton("Refresh");
        refresh.addActionListener(
            event -> loadRecentItems(model, status, refresh)
        );
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        footer.add(refresh, BorderLayout.EAST);

        panel.add(scroll, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        loadRecentItems(model, status, refresh);
        return panel;
    }

    private JPanel createActivityPanel() {
        JPanel panel = createPanel("Recent Activity");
        DefaultTableModel model = createTableModel(
            new String[] {"ACTION", "RECORD", "ID", "DATE / TIME"}
        );
        JTable table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        styleScrollPane(scroll, CARD);
        JLabel status = new JLabel("Loading recent activity...");
        status.setForeground(MUTED);
        status.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JButton refresh = createActionButton("Refresh");
        refresh.addActionListener(
            event -> loadActivityRows("", 6, model, status, refresh)
        );
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.add(status, BorderLayout.CENTER);
        footer.add(refresh, BorderLayout.EAST);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        loadActivityRows("", 6, model, status, refresh);
        return panel;
    }

    private JPanel createPanel(String title) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        JLabel heading = new JLabel(title);
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panel.add(heading, BorderLayout.NORTH);
        return panel;
    }

    private JPanel createUnknownPage(String title) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(createInfoCard(
            "Screen unavailable",
            "No navigation route is registered for " + title + "."
        ), BorderLayout.NORTH);
        return wrapper;
    }

    private static final class BarChartPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String title;
        private Map<String, Integer> data = new LinkedHashMap<>();

        private BarChartPanel(String title) {
            this.title = title;
            setBackground(CARD);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 12, 10, 12)
            ));
        }

        private void setData(Map<String, Integer> data) {
            LinkedHashMap<String, Integer> visible = new LinkedHashMap<>();
            int otherCount = 0;
            int index = 0;
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                if (index < 7 || data.size() <= 8) {
                    visible.put(entry.getKey(), entry.getValue());
                } else {
                    otherCount += entry.getValue();
                }
                index++;
            }
            if (otherCount > 0) {
                visible.put("Other categories", otherCount);
            }
            this.data = visible;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );
            g.setColor(TEXT);
            g.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g.drawString(title, 14, 23);
            if (data.isEmpty()) {
                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                g.drawString("No records to chart.", 14, 48);
                g.dispose();
                return;
            }

            int maxValue = 1;
            for (Integer value : data.values()) {
                maxValue = Math.max(maxValue, value);
            }
            int rowHeight = Math.max(
                22, (getHeight() - 42) / Math.max(1, data.size())
            );
            int labelWidth = Math.min(115, Math.max(80, getWidth() / 3));
            int barX = 14 + labelWidth;
            int maxBarWidth = Math.max(30, getWidth() - barX - 40);
            int row = 0;
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                int y = 42 + row * rowHeight;
                if (y + rowHeight > getHeight() - 4) {
                    break;
                }
                String label = entry.getKey();
                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                FontMetrics metrics = g.getFontMetrics();
                while (label.length() > 3
                        && metrics.stringWidth(label) > labelWidth - 8) {
                    label = label.substring(0, label.length() - 2);
                }
                if (!label.equals(entry.getKey())) {
                    label += "...";
                }
                g.drawString(label, 14, y + 13);

                int barWidth = (int) Math.round(
                    maxBarWidth * entry.getValue() / (double) maxValue
                );
                g.setColor(SECONDARY_SURFACE);
                g.fillRoundRect(
                    barX, y + 2, maxBarWidth, 14, 7, 7
                );
                if (barWidth > 0) {
                    g.setColor(PRIMARY_BUTTON);
                    g.fillRoundRect(barX, y + 2, barWidth, 14, 7, 7);
                }
                g.setColor(TEXT);
                g.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g.drawString(
                    Integer.toString(entry.getValue()),
                    barX + maxBarWidth + 6, y + 13
                );
                row++;
            }
            g.dispose();
        }
    }

    private static final class NavigationIcon implements Icon {
        private final String kind;

        private NavigationIcon(String kind) {
            this.kind = kind;
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(
                Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );
            g.setColor(ACTIVE_NAV);
            g.setStroke(new BasicStroke(
                1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND
            ));

            switch (kind) {
                case "dashboard":
                    g.drawRoundRect(1, 1, 7, 7, 2, 2);
                    g.drawRoundRect(10, 1, 7, 5, 2, 2);
                    g.drawRoundRect(10, 8, 7, 9, 2, 2);
                    g.drawRoundRect(1, 10, 7, 7, 2, 2);
                    break;
                case "lost":
                    g.drawOval(1, 1, 11, 11);
                    g.drawLine(11, 11, 17, 17);
                    break;
                case "found":
                    g.drawRect(2, 3, 13, 12);
                    g.drawLine(2, 6, 8, 9);
                    g.drawLine(15, 6, 8, 9);
                    g.drawLine(8, 9, 8, 15);
                    g.drawLine(10, 13, 12, 15);
                    g.drawLine(12, 15, 17, 10);
                    break;
                case "report":
                    g.drawOval(1, 1, 16, 16);
                    g.drawLine(9, 5, 9, 13);
                    g.drawLine(5, 9, 13, 9);
                    break;
                case "claims":
                    g.drawRoundRect(3, 2, 12, 15, 2, 2);
                    g.drawLine(6, 6, 12, 6);
                    g.drawLine(6, 9, 12, 9);
                    g.drawLine(6, 12, 11, 12);
                    break;
                case "users":
                    g.drawOval(3, 1, 6, 6);
                    g.drawOval(11, 3, 5, 5);
                    g.drawArc(1, 8, 11, 9, 0, 180);
                    g.drawArc(9, 9, 9, 7, 0, 180);
                    break;
                case "analytics":
                    g.drawLine(1, 17, 17, 17);
                    g.drawRect(3, 10, 3, 7);
                    g.drawRect(8, 6, 3, 11);
                    g.drawRect(13, 2, 3, 15);
                    break;
                case "activity":
                    g.drawOval(1, 1, 16, 16);
                    g.drawLine(9, 4, 9, 9);
                    g.drawLine(9, 9, 13, 11);
                    break;
                case "settings":
                    g.drawOval(5, 5, 8, 8);
                    g.drawLine(9, 1, 9, 4);
                    g.drawLine(9, 14, 9, 17);
                    g.drawLine(1, 9, 4, 9);
                    g.drawLine(14, 9, 17, 9);
                    g.drawLine(3, 3, 5, 5);
                    g.drawLine(13, 13, 15, 15);
                    g.drawLine(13, 5, 15, 3);
                    g.drawLine(3, 15, 5, 13);
                    break;
                case "layers":
                    drawDiamond(g, 9, 3, 7);
                    drawDiamond(g, 9, 8, 7);
                    drawDiamond(g, 9, 13, 7);
                    break;
                case "bookmark":
                    g.drawLine(4, 2, 14, 2);
                    g.drawLine(4, 2, 4, 17);
                    g.drawLine(14, 2, 14, 17);
                    g.drawLine(4, 17, 9, 13);
                    g.drawLine(9, 13, 14, 17);
                    break;
                case "book":
                    g.drawRect(2, 2, 7, 14);
                    g.drawRect(9, 2, 7, 14);
                    g.drawLine(9, 3, 9, 16);
                    break;
                case "help":
                    g.drawOval(1, 1, 16, 16);
                    g.drawArc(5, 4, 8, 7, 20, 250);
                    g.drawLine(9, 11, 9, 12);
                    g.fillOval(8, 14, 2, 2);
                    break;
                case "info":
                    g.drawOval(1, 1, 16, 16);
                    g.drawLine(9, 8, 9, 13);
                    g.fillOval(8, 4, 2, 2);
                    break;
                default:
                    g.drawOval(2, 2, 14, 14);
            }

            g.dispose();
        }

        private static void drawDiamond(
                Graphics2D g, int centerX, int centerY, int width) {
            Path2D path = new Path2D.Double();
            path.moveTo(centerX, centerY - 3);
            path.lineTo(centerX + width / 2.0, centerY);
            path.lineTo(centerX, centerY + 3);
            path.lineTo(centerX - width / 2.0, centerY);
            path.closePath();
            g.draw(path);
        }
    }

    private static final class ThemeScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = PRIMARY_BUTTON;
            thumbHighlightColor = BORDER;
            thumbDarkShadowColor = BORDER;
            thumbLightShadowColor = BORDER;
            trackColor = CARD;
            trackHighlightColor = HEADER;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception exception) {
                System.err.println("Using the default Swing look and feel.");
            }

            applyThemePalette(
                APP_PREFERENCES.get("theme", THEME_WARM)
            );
            configureThemeDefaults();
            new UniFindApp().setVisible(true);
        });
    }

    private static void applyThemePalette(String theme) {
        if (THEME_SAND.equals(theme)) {
            MAIN_BACKGROUND = new Color(240, 231, 216);
            SIDEBAR_SURFACE = new Color(225, 210, 191);
            HEADER = new Color(209, 190, 165);
            CARD = new Color(232, 218, 199);
            SECONDARY_SURFACE = new Color(247, 241, 231);
            PRIMARY_BUTTON = new Color(145, 112, 79);
            ACTIVE_NAV = new Color(103, 71, 47);
            TEXT = new Color(23, 19, 15);
            MUTED = new Color(81, 64, 47);
            BORDER = new Color(187, 165, 138);
            currentTheme = THEME_SAND;
            return;
        }

        MAIN_BACKGROUND = new Color(232, 220, 200);
        SIDEBAR_SURFACE = new Color(214, 194, 168);
        HEADER = new Color(200, 179, 151);
        CARD = new Color(220, 203, 181);
        SECONDARY_SURFACE = new Color(239, 229, 215);
        PRIMARY_BUTTON = new Color(168, 137, 104);
        ACTIVE_NAV = new Color(111, 80, 56);
        TEXT = new Color(23, 19, 15);
        MUTED = new Color(81, 64, 47);
        BORDER = new Color(187, 165, 138);
        currentTheme = THEME_WARM;
    }

    private static void configureThemeDefaults() {
        UIManager.put("Panel.background", MAIN_BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.background", PRIMARY_BUTTON);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("TextField.background", SECONDARY_SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextField.selectionBackground", HEADER);
        UIManager.put("TextField.selectionForeground", TEXT);
        UIManager.put("TextArea.background", SECONDARY_SURFACE);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("ComboBox.background", SECONDARY_SURFACE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", HEADER);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", SECONDARY_SURFACE);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("TableHeader.background", HEADER);
        UIManager.put("TableHeader.foreground", TEXT);
        UIManager.put("ScrollPane.background", CARD);
        UIManager.put("Viewport.background", CARD);
        UIManager.put("ScrollBar.background", CARD);
        UIManager.put("ScrollBar.foreground", SECONDARY_SURFACE);
        UIManager.put("ScrollBar.track", CARD);
        UIManager.put("ScrollBar.thumb", PRIMARY_BUTTON);
        UIManager.put("ScrollBar.thumbDarkShadow", BORDER);
        UIManager.put("ScrollBar.thumbHighlight", BORDER);
        UIManager.put("ScrollBar.thumbShadow", BORDER);
    }
}