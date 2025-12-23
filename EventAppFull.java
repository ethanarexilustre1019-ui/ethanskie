import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.io.*;
import java.nio.file.*;
import javax.swing.*;
import java.net.URL;

/**
 * EventAppFull.java
 *
 * Implements:
 * 1) Unified calendar/dashboard
 * 2) HashMap for fast event search (by date)
 * 3) LinkedList for chronological order display
 * 4) PriorityQueue for important events ranking
 * 5) Dijkstra's shortest path for campus routing
 * 6) Automatic notifications (Swing Timer)
 *
 * Save as EventAppFull.java and run:
 * javac EventAppFull.java
 * java EventAppFull
 */


public class EventAppFull {

    // --- Nature-Inspired Color Palette - Earthy & Modern ---
    private static final Color PRIMARY_COLOR = new Color(76, 175, 80);        // Forest Green
    private static final Color SECONDARY_COLOR = new Color(139, 195, 74);     // Sage Green
    private static final Color ACCENT_COLOR = new Color(255, 138, 101);       // Terracotta
    private static final Color SUCCESS_COLOR = new Color(102, 187, 106);      // Success Green
    private static final Color WARNING_COLOR = new Color(255, 183, 77);       // Amber
    private static final Color BACKGROUND_COLOR = new Color(250, 250, 250);  // Light Background
    private static final Color CARD_COLOR = new Color(255, 255, 255);         // White Card
    private static final Color TEXT_COLOR = new Color(33, 33, 33);           // Dark Text
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);     // Secondary Text
    private static final Color BORDER_COLOR = new Color(224, 224, 224);       // Light Border
    private static final Color HOVER_COLOR = new Color(245, 245, 245);       // Hover State
    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 8);          // Subtle Shadow
    private static final Color FOCUS_COLOR = new Color(76, 175, 80);         // Focus Green
    private static final Color SURFACE_COLOR = new Color(248, 248, 248);     // Surface Light
    private static final Color DISABLED_COLOR = new Color(189, 189, 189);     // Disabled Gray
    private static final Color GLOW_COLOR = new Color(76, 175, 80, 20);      // Glow Effect

    // --- Icon Loading Helper ---
    private ImageIcon loadIconFromURL(String url, int width, int height) {
        try {
            URL iconURL = new URL(url);
            ImageIcon originalIcon = new ImageIcon(iconURL);
            Image scaledImage = originalIcon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
            return new ImageIcon(scaledImage);
        } catch (Exception e) {
            System.err.println("Failed to load icon from URL: " + url + " - " + e.getMessage());
            // Return a simple colored square as fallback
            BufferedImage fallbackImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = fallbackImage.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(PRIMARY_COLOR);
            g2d.fillRoundRect(0, 0, width, height, 4, 4);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 12));
            FontMetrics fm = g2d.getFontMetrics();
            String text = "?";
            int x = (width - fm.stringWidth(text)) / 2;
            int y = (height - fm.getHeight()) / 2 + fm.getAscent();
            g2d.drawString(text, x, y);
            g2d.dispose();
            return new ImageIcon(fallbackImage);
        }
    }

    // --- Data structures ---
    // Map from LocalDate -> List of Events for fast date lookup
    private final HashMap<LocalDate, ArrayList<Event>> eventMap = new HashMap<>();

    // Chronological storage for display / retention (keeps events sorted by date/time)
    private final LinkedList<Event> chronologicalEvents = new LinkedList<>();

    // Priority queue for "important" events - highest priority first then earliest date
    private final PriorityQueue<Event> importantQueue = new PriorityQueue<>(
            Comparator.<Event, Integer>comparing(e -> -e.priority) // higher priority value first
                    .thenComparing(e -> e.dateTime)
    );

    // Simple adjacency graph for campus (Dijkstra)
    private final Graph campusGraph = new Graph();

    // UI components
    private JFrame frame;
    private DefaultListModel<String> listModel = new DefaultListModel<>();
    private JList<String> eventList = new JList<>(listModel);
    private JTextField nameInput = new JTextField(20);
    private JSpinner dateSpinner;
    private JSpinner timeSpinner;
    private JCheckBox importantCheck = new JCheckBox("Important");
    private JComboBox<Integer> priorityCombo;
    private JTextArea dashboardArea = new JTextArea(6, 40);
    private JComboBox<String> startCombo;
    private JComboBox<String> endCombo;

    // Formatter
    private static final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Notification timer interval (ms) - checks every 30 seconds for demo; change as needed
    private static final int NOTIFY_INTERVAL_MS = 30_000;
    
    // Data persistence
    private static final String DATA_FILE = "events_data.txt";
    private static final String BACKUP_FILE = "events_backup.txt";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EventAppFull().createAndShowGUI());
    }

    public EventAppFull() {
        buildSampleCampusGraph();
        loadEventsFromFile(); // Load saved events on startup
    }

    private void createAndShowGUI() {
        frame = new JFrame("🌿 Campus Event Scheduler & Navigator");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(1200, 800);
        frame.setLocationRelativeTo(null);
        frame.setBackground(BACKGROUND_COLOR);
        
        // Add window listener to save data on exit
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveEventsToFile();
                System.exit(0);
            }
        });
        
        // Add clean, flat background with subtle nature-inspired pattern
        frame.setContentPane(new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                
                // Clean flat background
                g2d.setColor(BACKGROUND_COLOR);
                g2d.fillRect(0, 0, getWidth(), getHeight());
                
                // Add subtle nature-inspired pattern overlay
                g2d.setColor(new Color(76, 175, 80, 3));
                for (int i = 0; i < getWidth(); i += 8) {
                    for (int j = 0; j < getHeight(); j += 8) {
                        if ((i + j) % 16 == 0) {
                            g2d.fillOval(i, j, 2, 2);
                        }
                    }

                }
                
                g2d.dispose();
            }
        });

        // Main container with improved spacing
        JPanel main = new JPanel(new BorderLayout(20, 20));
        main.setBorder(new EmptyBorder(24, 24, 24, 24));
        main.setBackground(BACKGROUND_COLOR);

        // Top: input panel (calendar + event controls)
        JPanel topPanel = createStyledPanel("Event Management", PRIMARY_COLOR);
        topPanel.setLayout(new BorderLayout(10, 10));
        topPanel.add(buildInputPanel(), BorderLayout.NORTH);
        topPanel.add(buildControlsPanel(), BorderLayout.CENTER);

        // Center: event list and dashboard with improved spacing
        JPanel center = new JPanel(new GridLayout(1, 2, 20, 20));
        center.setBackground(BACKGROUND_COLOR);
        center.add(buildEventListPanel());
        center.add(buildDashboardPanel());

        // Bottom: route panel
        JPanel bottom = buildRoutePanel();

        main.add(topPanel, BorderLayout.NORTH);
        main.add(center, BorderLayout.CENTER);
        main.add(bottom, BorderLayout.SOUTH);

        frame.setContentPane(main);
        frame.setVisible(true);

        // Add keyboard shortcuts
        setupKeyboardShortcuts();
        
        // Start notification timer
        startNotificationTimer();
    }

    // ---------- UI Building ----------

    private JPanel createStyledPanel(String title, Color accentColor) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Clean flat card design
                int arc = 8;
                g2d.setColor(CARD_COLOR);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                
                // Clean border
                g2d.setColor(BORDER_COLOR);
                g2d.setStroke(new BasicStroke(1f));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                
                // Nature-inspired accent border at top
                g2d.setColor(accentColor);
                g2d.setStroke(new BasicStroke(3f));
                g2d.drawLine(0, 0, getWidth(), 0);
                
                // Subtle shadow for depth
                g2d.setColor(SHADOW_COLOR);
                g2d.fillRoundRect(1, 1, getWidth() - 1, getHeight() - 1, arc, arc);
                
                g2d.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        
        if (title != null) {
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
            titleLabel.setForeground(TEXT_COLOR);
            titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
            panel.add(titleLabel, BorderLayout.NORTH);
        }
        
        return panel;
    }

    private JButton createStyledButton(String text, Color bgColor, Color textColor) {
        return createStyledButton(text, bgColor, textColor, null);
    }
    
    private JButton createStyledButton(String text, Color bgColor, Color textColor, ImageIcon icon) {
        JButton button = new JButton(text, icon) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Clean flat button design
                int arc = 6;
                Color buttonColor = getModel().isPressed() ? 
                    new Color(Math.max(0, bgColor.getRed() - 20), 
                             Math.max(0, bgColor.getGreen() - 20), 
                             Math.max(0, bgColor.getBlue() - 20)) : bgColor;
                
                g2d.setColor(buttonColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                
                // Clean border
                g2d.setColor(new Color(bgColor.getRed(), bgColor.getGreen(), bgColor.getBlue(), 100));
                g2d.setStroke(new BasicStroke(1f));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        
        // Set icon position if icon is provided
        if (icon != null) {
            button.setHorizontalTextPosition(SwingConstants.RIGHT);
            button.setVerticalTextPosition(SwingConstants.CENTER);
        }
        
        // Clean hover effects
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setCursor(new Cursor(Cursor.HAND_CURSOR));
                button.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
                button.repaint();
            }
            
            @Override
            public void mouseExited(MouseEvent e) {
                button.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
                button.repaint();
            }
            
            @Override
            public void mousePressed(MouseEvent e) {
                button.setBorder(BorderFactory.createEmptyBorder(9, 19, 9, 19));
                button.repaint();
            }
            
            @Override
            public void mouseReleased(MouseEvent e) {
                button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
                button.repaint();
            }
        });
        
        return button;
    }

    private JLabel createStyledLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(TEXT_SECONDARY);
        return label;
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        spinner.setBackground(CARD_COLOR);
        spinner.setForeground(TEXT_COLOR);
        spinner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
    }

    private void styleComboBox(JComboBox<?> comboBox) {
        comboBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        comboBox.setBackground(CARD_COLOR);
        comboBox.setForeground(TEXT_COLOR);
        comboBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
    }

    private JPanel buildInputPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(CARD_COLOR);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);

        // Name input
        nameInput.setToolTipText("Enter event title (required)");
        nameInput.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        nameInput.setBackground(CARD_COLOR);
        nameInput.setForeground(TEXT_COLOR);
        nameInput.setCaretColor(PRIMARY_COLOR);
        nameInput.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.WEST;
        p.add(createStyledLabel("Event:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        p.add(nameInput, gbc);

        // Date spinner
        dateSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        dateSpinner.setToolTipText("Select event date");
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd");
        dateSpinner.setEditor(dateEditor);
        styleSpinner(dateSpinner);
        gbc.gridx = 2; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        p.add(createStyledLabel("Date:"), gbc);
        gbc.gridx = 3;
        p.add(dateSpinner, gbc);

        // Time spinner
        timeSpinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
        timeSpinner.setToolTipText("Select event time");
        JSpinner.DateEditor timeEditor = new JSpinner.DateEditor(timeSpinner, "HH:mm");
        timeSpinner.setEditor(timeEditor);
        styleSpinner(timeSpinner);
        gbc.gridx = 4;
        p.add(createStyledLabel("Time:"), gbc);
        gbc.gridx = 5;
        p.add(timeSpinner, gbc);

        // Important checkbox + priority select
        importantCheck.setToolTipText("Mark this event as important (will be queued)");
        importantCheck.setFocusPainted(false);
        importantCheck.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        gbc.gridx = 0; gbc.gridy = 1;
        p.add(importantCheck, gbc);

        Integer[] prios = {1, 2, 3, 4, 5}; // 5 = highest
        priorityCombo = new JComboBox<>(prios);
        priorityCombo.setSelectedItem(3);
        priorityCombo.setToolTipText("Priority (1 low - 5 high)");
        styleComboBox(priorityCombo);
        gbc.gridx = 1;
        p.add(createStyledLabel("Priority:"), gbc);
        gbc.gridx = 2;
        p.add(priorityCombo, gbc);

        // Action buttons row with improved spacing
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 6; gbc.fill = GridBagConstraints.NONE;
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        buttonPanel.setBackground(CARD_COLOR);

        JButton addBtn = createStyledButton("Add Event", PRIMARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/1828/1828817.png", 16, 16));
        addBtn.setMnemonic(KeyEvent.VK_A);
        addBtn.setToolTipText("Add the event to the scheduler (Alt + A)");
        addBtn.addActionListener(e -> addEventAction());
        buttonPanel.add(addBtn);

        JButton deleteBtn = createStyledButton("Delete Selected", ACCENT_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/484/484662.png", 16, 16));
        deleteBtn.setMnemonic(KeyEvent.VK_D);
        deleteBtn.setToolTipText("Delete selected event in the list (Alt + D)");
        deleteBtn.addActionListener(e -> deleteSelectedAction());
        buttonPanel.add(deleteBtn);

        JButton searchNameBtn = createStyledButton("Search by Name", SECONDARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/54/54481.png", 16, 16));
        searchNameBtn.setToolTipText("Search events by exact name");
        searchNameBtn.addActionListener(e -> searchByNameAction());
        buttonPanel.add(searchNameBtn);

        JButton searchDateBtn = createStyledButton("Search by Date", PRIMARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/747/747310.png", 16, 16));
        searchDateBtn.setToolTipText("Show events on selected date");
        searchDateBtn.addActionListener(e -> searchByDateAction());
        buttonPanel.add(searchDateBtn);

        JButton showAllBtn = createStyledButton("Show All", SUCCESS_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/709/709586.png", 16, 16));
        showAllBtn.addActionListener(e -> refreshEventList());
        buttonPanel.add(showAllBtn);

        JButton showImportantBtn = createStyledButton("Show Important", WARNING_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/1828/1828884.png", 16, 16));
        showImportantBtn.addActionListener(e -> showImportantAction());
        buttonPanel.add(showImportantBtn);
        
        JButton editBtn = createStyledButton("Edit Selected", SECONDARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/1159/1159633.png", 16, 16));
        editBtn.setMnemonic(KeyEvent.VK_E);
        editBtn.setToolTipText("Edit selected event (Alt + E)");
        editBtn.addActionListener(e -> editSelectedAction());
        buttonPanel.add(editBtn);

        p.add(buttonPanel, gbc);

        return p;
    }

    private JPanel buildControlsPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(CARD_COLOR);
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Clean instructions panel with nature theme
        JPanel infoPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Clean flat info panel background
                g2d.setColor(SURFACE_COLOR);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                
                // Clean border
                g2d.setColor(BORDER_COLOR);
                g2d.setStroke(new BasicStroke(1));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                
                // Nature-inspired accent border
                g2d.setColor(PRIMARY_COLOR);
                g2d.setStroke(new BasicStroke(2));
                g2d.drawLine(0, 0, getWidth(), 0);
                
                g2d.dispose();
            }
        };
        infoPanel.setOpaque(false);
        infoPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Quick Guide");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLabel.setForeground(PRIMARY_COLOR);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        infoPanel.add(titleLabel, BorderLayout.NORTH);

        JTextArea info = new JTextArea(
                "• Enter event name, date, and time, optionally mark as Important\n" +
                "• Use 'Show Important' to view priority events\n" +
                "• Use 'Search by Date' to quickly find events on a date\n" +
                "• Use the route panel below to find shortest campus routes\n" +
                "• Automatic notifications will alert you 30 minutes before events"
        );
        info.setEditable(false);
        info.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        info.setBackground(SURFACE_COLOR);
        info.setForeground(TEXT_COLOR);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        infoPanel.add(info, BorderLayout.CENTER);

        p.add(infoPanel, BorderLayout.CENTER);

        return p;
    }

    private JPanel buildEventListPanel() {
        JPanel p = createStyledPanel("Events (Chronological)", SECONDARY_COLOR);
        p.setLayout(new BorderLayout(10, 10));

        eventList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        eventList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        eventList.setBackground(CARD_COLOR);
        eventList.setForeground(TEXT_COLOR);
        eventList.setSelectionBackground(PRIMARY_COLOR);
        eventList.setSelectionForeground(Color.WHITE);
        eventList.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JScrollPane sp = new JScrollPane(eventList);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        sp.setBackground(CARD_COLOR);
        sp.getViewport().setBackground(CARD_COLOR);
        p.add(sp, BorderLayout.CENTER);

        return p;
    }

    private JPanel buildDashboardPanel() {
        JPanel p = createStyledPanel("Dashboard", ACCENT_COLOR);
        p.setLayout(new BorderLayout(10, 10));

        dashboardArea.setEditable(false);
        dashboardArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        dashboardArea.setLineWrap(true);
        dashboardArea.setWrapStyleWord(true);
        dashboardArea.setBackground(CARD_COLOR);
        dashboardArea.setForeground(TEXT_COLOR);
        dashboardArea.setCaretColor(PRIMARY_COLOR);
        dashboardArea.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JScrollPane sp = new JScrollPane(dashboardArea);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        sp.setBackground(CARD_COLOR);
        sp.getViewport().setBackground(CARD_COLOR);
        p.add(sp, BorderLayout.CENTER);

        // Refresh button with modern styling
        JButton refreshDash = createStyledButton("Refresh Dashboard", SECONDARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/860/860790.png", 16, 16));
        refreshDash.addActionListener(e -> refreshDashboard());
        refreshDash.setFont(new Font("Segoe UI", Font.BOLD, 13));
        p.add(refreshDash, BorderLayout.SOUTH);

        return p;
    }

    private JPanel buildRoutePanel() {
        JPanel p = createStyledPanel("Campus Navigator (Dijkstra)", WARNING_COLOR);
        p.setLayout(new FlowLayout(FlowLayout.LEFT, 18, 12));

        // Start / end combos
        List<String> nodes = campusGraph.getNodes().stream().sorted().collect(Collectors.toList());
        startCombo = new JComboBox<>(nodes.toArray(new String[0]));
        endCombo = new JComboBox<>(nodes.toArray(new String[0]));
        startCombo.setToolTipText("Select start location");
        endCombo.setToolTipText("Select destination");
        styleComboBox(startCombo);
        styleComboBox(endCombo);

        p.add(createStyledLabel("Start:"));
        p.add(startCombo);
        p.add(createStyledLabel("End:"));
        p.add(endCombo);

        JButton findRouteBtn = createStyledButton("Find Shortest Route", PRIMARY_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/854/854894.png", 16, 16));
        findRouteBtn.addActionListener(e -> findRouteAction());
        p.add(findRouteBtn);

        JButton showGraphBtn = createStyledButton("Show Campus Graph", SUCCESS_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/535/535239.png", 16, 16));
        showGraphBtn.addActionListener(e -> showCampusGraphDialog());
        p.add(showGraphBtn);

        return p;
    }

    private void setupKeyboardShortcuts() {
        // Create input map and action map for keyboard shortcuts
        InputMap inputMap = frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = frame.getRootPane().getActionMap();
        
        // Ctrl+A: Add event
        inputMap.put(KeyStroke.getKeyStroke("ctrl A"), "addEvent");
        actionMap.put("addEvent", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                nameInput.requestFocus();
            }
        });
        
        // Ctrl+D: Delete selected event
        inputMap.put(KeyStroke.getKeyStroke("ctrl D"), "deleteEvent");
        actionMap.put("deleteEvent", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteSelectedAction();
            }
        });
        
        // Ctrl+F: Search by name
        inputMap.put(KeyStroke.getKeyStroke("ctrl F"), "searchName");
        actionMap.put("searchName", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                searchByNameAction();
            }
        });
        
        // Ctrl+R: Refresh dashboard
        inputMap.put(KeyStroke.getKeyStroke("ctrl R"), "refreshDashboard");
        actionMap.put("refreshDashboard", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshDashboard();
            }
        });
        
        // Escape: Clear selection
        inputMap.put(KeyStroke.getKeyStroke("ESCAPE"), "clearSelection");
        actionMap.put("clearSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                eventList.clearSelection();
            }
        });
        
        // Ctrl+E: Edit selected event
        inputMap.put(KeyStroke.getKeyStroke("ctrl E"), "editEvent");
        actionMap.put("editEvent", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                editSelectedAction();
            }
        });
    }

    // ---------- Data Persistence Methods ----------
    
    private void saveEventsToFile() {
        try {
            // Create backup of existing file
            if (Files.exists(Paths.get(DATA_FILE))) {
                Files.copy(Paths.get(DATA_FILE), Paths.get(BACKUP_FILE), StandardCopyOption.REPLACE_EXISTING);
            }
            
            // Save events to file
            try (PrintWriter writer = new PrintWriter(new FileWriter(DATA_FILE))) {
                writer.println("# Event Scheduler Data File");
                writer.println("# Format: name|dateTime|priority|important");
                writer.println("# Generated on: " + LocalDateTime.now().format(dtf));
                writer.println();
                
                for (Event event : chronologicalEvents) {
                    writer.println(String.format("%s|%s|%d|%s", 
                        escapeString(event.name),
                        event.dateTime.format(dtf),
                        event.priority,
                        event.important));
                }
            }
            
            System.out.println("✅ Events saved successfully to " + DATA_FILE);
        } catch (IOException e) {
            System.err.println("❌ Error saving events: " + e.getMessage());
            showStyledMessage("❌ Error saving events to file!", "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void loadEventsFromFile() {
        try {
            if (!Files.exists(Paths.get(DATA_FILE))) {
                System.out.println("📁 No existing data file found. Starting with empty event list.");
                return;
            }
            
            List<String> lines = Files.readAllLines(Paths.get(DATA_FILE));
            int loadedCount = 0;
            
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                
                try {
                    String[] parts = line.split("\\|");
                    if (parts.length == 4) {
                        String name = unescapeString(parts[0]);
                        LocalDateTime dateTime = LocalDateTime.parse(parts[1], dtf);
                        int priority = Integer.parseInt(parts[2]);
                        boolean important = Boolean.parseBoolean(parts[3]);
                        
                        Event event = new Event(name, dateTime, priority, important);
                        
                        // Add to chronological list
                        insertChronological(event);
                        
                        // Add to map
                        eventMap.putIfAbsent(dateTime.toLocalDate(), new ArrayList<>());
                        eventMap.get(dateTime.toLocalDate()).add(event);
                        
                        // Add to priority queue if important
                        if (important) {
                            importantQueue.offer(event);
                        }
                        
                        loadedCount++;
                    }
                } catch (Exception e) {
                    System.err.println("⚠️ Skipping invalid line: " + line);
                }
            }
            
            System.out.println("✅ Loaded " + loadedCount + " events from " + DATA_FILE);
            if (loadedCount > 0) {
                showStyledMessage("✅ Loaded " + loadedCount + " events from previous session!", "Data Loaded", JOptionPane.INFORMATION_MESSAGE);
            }
            
        } catch (IOException e) {
            System.err.println("❌ Error loading events: " + e.getMessage());
            showStyledMessage("❌ Error loading events from file!", "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private String escapeString(String str) {
        return str.replace("|", "\\|").replace("\n", "\\n").replace("\r", "\\r");
    }
    
    private String unescapeString(String str) {
        return str.replace("\\|", "|").replace("\\n", "\n").replace("\\r", "\r");
    }
    
    private void autoSave() {
        saveEventsToFile();
    }

    // ---------- Actions ----------

    private void addEventAction() {
        String name = nameInput.getText().trim();
        
        // Enhanced validation
        if (name.isEmpty()) {
            showStyledMessage("⚠️ Event name cannot be empty!", "Validation Error", JOptionPane.WARNING_MESSAGE);
            nameInput.requestFocus();
            return;
        }
        
        if (name.length() > 100) {
            showStyledMessage("⚠️ Event name is too long! Maximum 100 characters.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            nameInput.requestFocus();
            return;
        }
        
        // Check for duplicate events
        LocalDateTime dateTime = getDateTimeFromSpinners();
        if (isDuplicateEvent(name, dateTime)) {
            showStyledMessage("⚠️ An event with the same name and time already exists!", "Duplicate Event", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Compose LocalDateTime from dateSpinner and timeSpinner
        Date datePart = (Date) dateSpinner.getValue();
        Date timePart = (Date) timeSpinner.getValue();

        ZonedDateTime dz = ZonedDateTime.ofInstant(datePart.toInstant(), ZoneId.systemDefault());
        ZonedDateTime tz = ZonedDateTime.ofInstant(timePart.toInstant(), ZoneId.systemDefault());

        LocalDate date = dz.toLocalDate();
        LocalTime time = LocalTime.of(tz.getHour(), tz.getMinute());

        LocalDateTime eventDateTime = LocalDateTime.of(date, time);

        int prio = (Integer) priorityCombo.getSelectedItem();
        boolean isImportant = importantCheck.isSelected();

        Event ev = new Event(name, eventDateTime, prio, isImportant);

        // Add to map
        eventMap.putIfAbsent(eventDateTime.toLocalDate(), new ArrayList<>());
        eventMap.get(eventDateTime.toLocalDate()).add(ev);

        // Insert into chronological LinkedList in order (maintain sorted order)
        insertChronological(ev);

        // If important, add to priority queue
        if (isImportant) importantQueue.add(ev);

        // Update UI
        refreshEventList();
        refreshDashboard();

        // Clear inputs
        nameInput.setText("");
        importantCheck.setSelected(false);
        
        // Show success message
        showStyledMessage("✅ Event '" + name + "' added successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        
        // Auto-save after adding event
        autoSave();
    }
    
    private LocalDateTime getDateTimeFromSpinners() {
        Date datePart = (Date) dateSpinner.getValue();
        Date timePart = (Date) timeSpinner.getValue();
        
        ZonedDateTime dz = ZonedDateTime.ofInstant(datePart.toInstant(), ZoneId.systemDefault());
        ZonedDateTime tz = ZonedDateTime.ofInstant(timePart.toInstant(), ZoneId.systemDefault());
        
        LocalDate date = dz.toLocalDate();
        LocalTime time = LocalTime.of(tz.getHour(), tz.getMinute());
        
        return LocalDateTime.of(date, time);
    }
    
    private boolean isDuplicateEvent(String name, LocalDateTime dateTime) {
        return chronologicalEvents.stream()
                .anyMatch(e -> e.name.equalsIgnoreCase(name) && e.dateTime.equals(dateTime));
    }

    private void insertChronological(Event ev) {
        if (chronologicalEvents.isEmpty()) {
            chronologicalEvents.add(ev);
            return;

        }
        ListIterator<Event> it = chronologicalEvents.listIterator();
        while (it.hasNext()) {
            Event curr = it.next();
            if (ev.dateTime.isBefore(curr.dateTime)) {
                it.previous();
                it.add(ev);
                return;
            }
        }
        chronologicalEvents.addLast(ev);
    }

    private void deleteSelectedAction() {
        int sel = eventList.getSelectedIndex();
        if (sel == -1) {
            showStyledMessage("📋 Please select an event to delete!", "Delete Event", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Get the event to be deleted
        Event toRemove = chronologicalEvents.get(sel);
        
        // Show confirmation dialog
        int result = JOptionPane.showConfirmDialog(
            frame,
            "Are you sure you want to delete this event?\n\n" + toRemove.toString(),
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        
        // Proceed with deletion
        if (sel >= 0 && sel < chronologicalEvents.size()) {
            chronologicalEvents.remove(sel);

            // remove from map
            ArrayList<Event> arr = eventMap.get(toRemove.dateTime.toLocalDate());
            if (arr != null) {
                arr.remove(toRemove);
                if (arr.isEmpty()) eventMap.remove(toRemove.dateTime.toLocalDate());
            }

            // remove from priority queue if present
            importantQueue.removeIf(e -> e.equals(toRemove));

            refreshEventList();
            refreshDashboard();
            
            // Show success message
            showStyledMessage("✅ Event '" + toRemove.name + "' deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            
            // Auto-save after deleting event
            autoSave();
        } else {
            // fallback — rebuild list
            refreshEventList();
        }
    }

    private void searchByNameAction() {
        String q = JOptionPane.showInputDialog(frame, "🔍 Search event by name:", "Search Events", JOptionPane.QUESTION_MESSAGE);
        if (q == null || q.trim().isEmpty()) return;
        
        String name = q.trim();
        List<Event> results = chronologicalEvents.stream()
                .filter(e -> e.name.toLowerCase().contains(name.toLowerCase()))
                .collect(Collectors.toList());
                
        if (results.isEmpty()) {
            showStyledMessage("📭 No events found containing: '" + name + "'", "Search Results", JOptionPane.INFORMATION_MESSAGE);
        } else {
            StringBuilder sb = new StringBuilder("🔍 Search Results for '" + name + "' (" + results.size() + " found):\n\n");
            results.forEach(e -> sb.append("• ").append(e).append("\n"));
            showStyledMessage(sb.toString(), "Search Results", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void editSelectedAction() {
        int sel = eventList.getSelectedIndex();
        if (sel == -1) {
            showStyledMessage("📋 Please select an event to edit!", "Edit Event", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        Event selectedEvent = chronologicalEvents.get(sel);
        
        // Create edit dialog
        JDialog editDialog = new JDialog(frame, "Edit Event", true);
        editDialog.setSize(500, 400);
        editDialog.setLocationRelativeTo(frame);
        editDialog.setLayout(new BorderLayout());
        
        // Create form panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(CARD_COLOR);
        formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        
        // Event name field
        JTextField nameField = new JTextField(selectedEvent.name, 20);
        nameField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        nameField.setBackground(CARD_COLOR);
        nameField.setForeground(TEXT_COLOR);
        nameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        
        // Date and time spinners
        JSpinner editDateSpinner = new JSpinner(new SpinnerDateModel());
        JSpinner editTimeSpinner = new JSpinner(new SpinnerDateModel());
        
        // Set current values
        Date eventDate = Date.from(selectedEvent.dateTime.atZone(ZoneId.systemDefault()).toInstant());
        editDateSpinner.setValue(eventDate);
        editTimeSpinner.setValue(eventDate);
        
        styleSpinner(editDateSpinner);
        styleSpinner(editTimeSpinner);
        
        // Priority combo
        JComboBox<Integer> editPriorityCombo = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
        editPriorityCombo.setSelectedItem(selectedEvent.priority);
        styleComboBox(editPriorityCombo);
        
        // Important checkbox
        JCheckBox editImportantCheck = new JCheckBox("Important Event");
        editImportantCheck.setSelected(selectedEvent.important);
        editImportantCheck.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        editImportantCheck.setForeground(TEXT_COLOR);
        editImportantCheck.setBackground(CARD_COLOR);
        
        // Add components to form
        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.WEST;
        formPanel.add(new JLabel("Event Name:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        formPanel.add(nameField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Date:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        formPanel.add(editDateSpinner, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2; gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Time:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        formPanel.add(editTimeSpinner, gbc);
        
        gbc.gridx = 0; gbc.gridy = 3; gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Priority:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        formPanel.add(editPriorityCombo, gbc);
        
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        formPanel.add(editImportantCheck, gbc);
        
        editDialog.add(formPanel, BorderLayout.CENTER);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.setBackground(CARD_COLOR);
        
        JButton saveBtn = createStyledButton("Save Changes", SUCCESS_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/709/709586.png", 16, 16));
        JButton cancelBtn = createStyledButton("Cancel", ACCENT_COLOR, Color.WHITE,
            loadIconFromURL("https://cdn-icons-png.flaticon.com/512/1828/1828851.png", 16, 16));
        
        saveBtn.addActionListener(e -> {
            String newName = nameField.getText().trim();
            if (newName.isEmpty()) {
                showStyledMessage("⚠️ Event name cannot be empty!", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // Get new date/time
            Date newDatePart = (Date) editDateSpinner.getValue();
            Date newTimePart = (Date) editTimeSpinner.getValue();
            
            ZonedDateTime newDz = ZonedDateTime.ofInstant(newDatePart.toInstant(), ZoneId.systemDefault());
            ZonedDateTime newTz = ZonedDateTime.ofInstant(newTimePart.toInstant(), ZoneId.systemDefault());
            
            LocalDate newDate = newDz.toLocalDate();
            LocalTime newTime = LocalTime.of(newTz.getHour(), newTz.getMinute());
            LocalDateTime newDateTime = LocalDateTime.of(newDate, newTime);
            
            int newPriority = (Integer) editPriorityCombo.getSelectedItem();
            boolean newImportant = editImportantCheck.isSelected();
            
            // Update the event
            selectedEvent.name = newName;
            selectedEvent.dateTime = newDateTime;
            selectedEvent.priority = newPriority;
            selectedEvent.important = newImportant;
            
            // Refresh displays
            refreshEventList();
            refreshDashboard();
            
            // Auto-save
            autoSave();
            
            editDialog.dispose();
            showStyledMessage("✅ Event updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        });
        
        cancelBtn.addActionListener(e -> editDialog.dispose());
        
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        editDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        editDialog.setVisible(true);
    }

    private void searchByDateAction() {
        Date d = (Date) dateSpinner.getValue();
        LocalDate ld = d.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        ArrayList<Event> arr = eventMap.get(ld);
        if (arr == null || arr.isEmpty()) {
            showStyledMessage("📭 No events on " + ld.toString(), "Search by Date", JOptionPane.INFORMATION_MESSAGE);
        } else {
            StringBuilder sb = new StringBuilder("📅 Events on " + ld.toString() + ":\n\n");
            arr.stream().sorted(Comparator.comparing(e -> e.dateTime)).forEach(e -> sb.append("• ").append(e).append("\n"));
            showStyledMessage(sb.toString(), "Search by Date", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showImportantAction() {
        if (importantQueue.isEmpty()) {
            showStyledMessage("📭 No important events.", "Important Events", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        // copy queue to list without modifying original
        PriorityQueue<Event> copy = new PriorityQueue<>(importantQueue);
        StringBuilder sb = new StringBuilder("⭐ Important Events (highest priority first):\n\n");
        while (!copy.isEmpty()) {
            sb.append("• ").append(copy.poll()).append("\n");
        }
        showStyledMessage(sb.toString(), "Important Events", JOptionPane.INFORMATION_MESSAGE);
    }

    private void refreshEventList() {
        listModel.clear();
        for (Event e : chronologicalEvents) {
            listModel.addElement(e.toShortString());
        }
    }

    private void refreshDashboard() {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        
        sb.append("Today: ").append(today.toString()).append(" (").append(today.getDayOfWeek()).append(")\n\n");

        // Upcoming next 5 events
        sb.append("Upcoming Events (next 5):\n");
        List<Event> upcoming = chronologicalEvents.stream()
                .filter(e -> !e.dateTime.isBefore(now))
                .limit(5)
                .collect(Collectors.toList());
        if (upcoming.isEmpty()) {
            sb.append("  No upcoming events\n");
        } else {
            upcoming.forEach(e -> {
                long hoursUntil = java.time.Duration.between(now, e.dateTime).toHours();
                sb.append("  • ").append(e).append(" (in ").append(hoursUntil).append(" hours)\n");
            });
        }

        // Today's events
        sb.append("\nToday's Events:\n");
        List<Event> todayEvents = chronologicalEvents.stream()
                .filter(e -> e.dateTime.toLocalDate().equals(today))
                .collect(Collectors.toList());
        if (todayEvents.isEmpty()) {
            sb.append("  No events today\n");
        } else {
            todayEvents.forEach(e -> sb.append("  • ").append(e).append("\n"));
        }

        sb.append("\nStatistics:\n");
        sb.append("  Total events: ").append(chronologicalEvents.size()).append("\n");
        sb.append("  Important events: ").append(importantQueue.size()).append("\n");
        sb.append("  Events this week: ").append(getEventsThisWeek()).append("\n");
        sb.append("  Average priority: ").append(String.format("%.1f", getAveragePriority())).append("\n");
        
        // Add some visual separators
        sb.append("\n" + "─".repeat(50) + "\n");
        sb.append("Tip: Use Ctrl+F to search, Alt+A to add events quickly!");

        dashboardArea.setText(sb.toString());
    }
    
    private long getEventsThisWeek() {
        LocalDate startOfWeek = LocalDate.now().with(java.time.DayOfWeek.MONDAY);
        LocalDate endOfWeek = startOfWeek.plusDays(6);
        
        return chronologicalEvents.stream()
                .filter(e -> {
                    LocalDate eventDate = e.dateTime.toLocalDate();
                    return !eventDate.isBefore(startOfWeek) && !eventDate.isAfter(endOfWeek);
                })
                .count();
    }
    
    private double getAveragePriority() {
        if (chronologicalEvents.isEmpty()) return 0.0;
        
        return chronologicalEvents.stream()
                .mapToInt(e -> e.priority)
                .average()
                .orElse(0.0);
    }

    private void showCampusGraphDialog() {
        JDialog dialog = new JDialog(frame, "Campus Graph", true);
        dialog.setSize(500, 400);
        dialog.setLocationRelativeTo(frame);
        
        JTextArea textArea = new JTextArea(campusGraph.describe());
        textArea.setEditable(false);
        textArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        textArea.setBackground(SURFACE_COLOR);
        textArea.setForeground(TEXT_COLOR);
        textArea.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        
        dialog.add(scrollPane);
        dialog.setVisible(true);
    }

    private void showStyledMessage(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(frame, message, title, messageType);
    }

    // ---------- Dijkstra Route Action ----------

    private void findRouteAction() {
        String start = (String) startCombo.getSelectedItem();
        String end = (String) endCombo.getSelectedItem();
        if (start == null || end == null) return;
        if (start.equals(end)) {
            showStyledMessage("Start and end are the same: " + start, "Route Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        DijkstraResult res = campusGraph.dijkstraWithPath(start, end);
        if (res == null || res.distance == Integer.MAX_VALUE) {
            showStyledMessage("No path found between " + start + " and " + end, "Route Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String pathStr = String.join(" → ", res.path);
        String msg = "Shortest path from " + start + " to " + end + ":\n\n" +
                "Route: " + pathStr + "\n" +
                "Distance: " + res.distance + " units";
        showStyledMessage(msg, "Shortest Route", JOptionPane.INFORMATION_MESSAGE);
    }

    // ---------- Notifications ----------

    private void startNotificationTimer() {
        javax.swing.Timer t = new javax.swing.Timer(NOTIFY_INTERVAL_MS, e -> checkUpcomingEvents());
        t.setRepeats(true);
        t.start();
    }

    private void checkUpcomingEvents() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime soon = now.plusMinutes(30); // notify for events within next 30 minutes
        List<Event> toNotify = chronologicalEvents.stream()
                .filter(ev -> !ev.notified && !ev.dateTime.isBefore(now) && !ev.dateTime.isAfter(soon))
                .collect(Collectors.toList());
        for (Event ev : toNotify) {
            // Enhanced notification with better styling
            SwingUtilities.invokeLater(() -> {
                String message = "Upcoming event in 30 minutes or less:\n\n" +
                               "Event: " + ev.name + "\n" +
                               "Time: " + ev.dateTime.format(dtf) + 
                               (ev.important ? "\nImportant Event (Priority: " + ev.priority + ")" : "");
                showStyledMessage(message, "Event Reminder", JOptionPane.INFORMATION_MESSAGE);
            });
            ev.notified = true; // mark as notified so we don't repeatedly notify
        }
    }

    // ---------- Sample campus graph ----------

    private void buildSampleCampusGraph() {
        // add nodes and edges (bidirectional)
        campusGraph.addEdge("Library", "Canteen", 100);
        campusGraph.addEdge("Canteen", "Main Building", 80);
        campusGraph.addEdge("Library", "Student Center", 150);
        campusGraph.addEdge("Student Center", "Main Building", 60);
        campusGraph.addEdge("Main Building", "Gym", 120);
        campusGraph.addEdge("Gym", "Parking", 90);
        campusGraph.addEdge("Canteen", "Parking", 200);
        campusGraph.addEdge("Library", "Parking", 220);
        campusGraph.addEdge("Admin", "Main Building", 70);
        campusGraph.addEdge("Admin", "Library", 110);
    }

    // ---------- Inner classes ----------

    // Event class
    static class Event {
        String name;
        LocalDateTime dateTime;
        int priority;
        boolean important;
        boolean notified = false;

        Event(String name, LocalDateTime dateTime, int priority, boolean important) {
            this.name = name;
            this.dateTime = dateTime;
            this.priority = priority;
            this.important = important;
        }

        @Override
        public String toString() {
            String priorityStr = "★".repeat(Math.min(priority, 5));
            String importantStr = important ? " [IMPORTANT]" : "";
            return String.format("%s | %s | %s%s", name, dateTime.format(dtf), priorityStr, importantStr);
        }

        public String toShortString() {
            String priorityStr = "★".repeat(Math.min(priority, 5));
            String importantStr = important ? " [IMPORTANT]" : "";
            return String.format("%s | %s | %s%s", name, dateTime.format(dtf), priorityStr, importantStr);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Event)) return false;
            Event other = (Event) o;
            return name.equals(other.name) && dateTime.equals(other.dateTime) && priority == other.priority && important == other.important;
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, dateTime, priority, important);
        }
    }

    // Simple Graph with adjacency map
    static class Graph {
        private final Map<String, Map<String, Integer>> adj = new HashMap<>();

        public void addEdge(String a, String b, int weight) {
            adj.putIfAbsent(a, new HashMap<>());
            adj.putIfAbsent(b, new HashMap<>());
            adj.get(a).put(b, weight);
            adj.get(b).put(a, weight); // undirected
        }

        public Set<String> getNodes() {
            return adj.keySet();
        }

        public String describe() {
            StringBuilder sb = new StringBuilder();
            for (String u : adj.keySet()) {
                sb.append(u).append(": ");
                Map<String, Integer> m = adj.get(u);
                if (m.isEmpty()) sb.append("(no edges)");
                else {
                    sb.append(m.entrySet().stream()
                            .map(en -> en.getKey() + "(" + en.getValue() + ")")
                            .collect(Collectors.joining(", ")));
                }
                sb.append("\n");
            }
            return sb.toString();
        }

        // Dijkstra returning distances map only
        public Map<String, Integer> dijkstra(String start) {
            Map<String, Integer> dist = new HashMap<>();
            for (String node : adj.keySet()) dist.put(node, Integer.MAX_VALUE);
            if (!adj.containsKey(start)) return dist;
            dist.put(start, 0);

            PriorityQueue<Map.Entry<String, Integer>> pq = new PriorityQueue<>(Comparator.comparingInt(Map.Entry::getValue));
            pq.add(new AbstractMap.SimpleEntry<>(start, 0));

            Set<String> visited = new HashSet<>();

            while (!pq.isEmpty()) {
                Map.Entry<String, Integer> top = pq.poll();
                String u = top.getKey();
                if (visited.contains(u)) continue;
                visited.add(u);

                Map<String, Integer> neighbors = adj.get(u);
                for (Map.Entry<String, Integer> en : neighbors.entrySet()) {
                    String v = en.getKey();
                    int w = en.getValue();
                    int alt = dist.get(u) == Integer.MAX_VALUE ? Integer.MAX_VALUE : dist.get(u) + w;
                    if (alt < dist.get(v)) {
                        dist.put(v, alt);
                        pq.add(new AbstractMap.SimpleEntry<>(v, alt));
                    }
                }
            }
            return dist;
        }

        // Dijkstra that also provides path from start->end
        public DijkstraResult dijkstraWithPath(String start, String end) {
            if (!adj.containsKey(start) || !adj.containsKey(end)) return null;

            Map<String, Integer> dist = new HashMap<>();
            Map<String, String> prev = new HashMap<>();
            for (String node : adj.keySet()) {
                dist.put(node, Integer.MAX_VALUE);
                prev.put(node, null);
            }
            dist.put(start, 0);

            PriorityQueue<Map.Entry<String, Integer>> pq = new PriorityQueue<>(Comparator.comparingInt(Map.Entry::getValue));
            pq.add(new AbstractMap.SimpleEntry<>(start, 0));
            Set<String> visited = new HashSet<>();

            while (!pq.isEmpty()) {
                var entry = pq.poll();
                String u = entry.getKey();
                if (visited.contains(u)) continue;
                visited.add(u);

                if (u.equals(end)) break;

                Map<String, Integer> neighbors = adj.get(u);
                for (Map.Entry<String, Integer> en : neighbors.entrySet()) {
                    String v = en.getKey();
                    int w = en.getValue();
                    int alt = dist.get(u) == Integer.MAX_VALUE ? Integer.MAX_VALUE : dist.get(u) + w;
                    if (alt < dist.get(v)) {
                        dist.put(v, alt);
                        prev.put(v, u);
                        pq.add(new AbstractMap.SimpleEntry<>(v, alt));
                    }
                }
            }

            int finalDist = dist.get(end);
            if (finalDist == Integer.MAX_VALUE) return new DijkstraResult(finalDist, Collections.emptyList());

            // reconstruct path
            LinkedList<String> path = new LinkedList<>();
            String cur = end;
            while (cur != null) {
                path.addFirst(cur);
                cur = prev.get(cur);
            }
            return new DijkstraResult(finalDist, path);
        }
    }

    static class DijkstraResult {
        final int distance;
        final List<String> path;

        DijkstraResult(int distance, List<String> path) {
            this.distance = distance;
            this.path = path;
        }
    }
}


