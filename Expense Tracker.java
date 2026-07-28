import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * ================================================================
 *  SMART EXPENSE TRACKER - STYLED SINGLE FILE VERSION
 * ================================================================
 * Same app, same features as before, but with a custom "designed"
 * look instead of plain default Swing:
 *   - A custom color theme (indigo + soft gray background)
 *   - Rounded buttons and rounded text fields (built by hand,
 *     since Swing has no rounded corners built in)
 *   - A dark sidebar navigation on the Dashboard
 *   - Summary numbers shown as "cards"
 *   - A cleanly styled table (custom header + striped rows)
 *
 * Still 100% plain Java + Swing. No external libraries, no HTML/CSS.
 * Paste this whole file into VS Code as Main.java and run it.
 * ================================================================
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

// ================================================================
// THEME - all colors/fonts live here so the whole app stays consistent
// ================================================================

class Theme {
    static final Color PRIMARY = new Color(79, 70, 229);      // indigo
    static final Color PRIMARY_DARK = new Color(55, 48, 163);
    static final Color ACCENT = new Color(16, 185, 129);       // green (used for "add"/positive actions)
    static final Color DANGER = new Color(239, 68, 68);        // red (used for delete/logout)
    static final Color DANGER_DARK = new Color(185, 28, 28);
    static final Color BACKGROUND = new Color(244, 246, 251);  // light gray-blue page background
    static final Color CARD_BG = Color.WHITE;
    static final Color SIDEBAR_BG = new Color(30, 27, 75);     // very dark indigo
    static final Color SIDEBAR_TEXT = new Color(226, 226, 240);
    static final Color TEXT_DARK = new Color(31, 41, 55);
    static final Color TEXT_MUTED = new Color(107, 114, 128);
    static final Color BORDER = new Color(223, 227, 235);

    // AWS-console-style toolbar colors (used for the table action bar / Actions dropdown)
    static final Color AWS_BUTTON_BORDER = new Color(137, 150, 165);
    static final Color AWS_BUTTON_HOVER = new Color(241, 244, 249);
    static final Color AWS_BUTTON_TEXT = new Color(15, 36, 61);
    static final Color WARNING_BG = new Color(255, 247, 230);
    static final Color WARNING_BORDER = new Color(255, 217, 138);
    static final Color DANGER_BG = new Color(253, 236, 234);

    static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_LABEL = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_CARD_VALUE = new Font("Segoe UI", Font.BOLD, 22);
    static final Font FONT_CARD_LABEL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font FONT_TABLE_HEADER = new Font("Segoe UI", Font.BOLD, 13);
    static final Font FONT_TABLE_CELL = new Font("Segoe UI", Font.PLAIN, 13);

    static Color darken(Color c, float factor) {
        int r = Math.max(0, (int) (c.getRed() * factor));
        int g = Math.max(0, (int) (c.getGreen() * factor));
        int b = Math.max(0, (int) (c.getBlue() * factor));
        return new Color(r, g, b);
    }
}

// ================================================================
// CUSTOM COMPONENTS - RoundedButton and RoundedBorder
// Swing doesn't support rounded corners out of the box, so we draw
// them ourselves. These two classes are reused everywhere in the app.
// ================================================================

/** A JButton with rounded corners and a solid background color, with a hover effect. */
class RoundedButton extends JButton {
    private final Color baseColor;
    private final Color hoverColor;
    private boolean hovering = false;

    RoundedButton(String text, Color baseColor) {
        super(text);
        this.baseColor = baseColor;
        this.hoverColor = Theme.darken(baseColor, 0.85f);

        setFont(Theme.FONT_BUTTON);
        setForeground(Color.WHITE);
        setFocusPainted(false);
        setContentAreaFilled(false);   // we paint the background ourselves
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(hovering ? hoverColor : baseColor);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
        g2.dispose();
        super.paintComponent(g);
    }
}

/** A sidebar navigation button: flat (no fill), just changes text color / a left highlight bar on hover. */
class SidebarButton extends JButton {
    private boolean hovering = false;

    SidebarButton(String text) {
        super(text);
        setFont(Theme.FONT_BUTTON);
        setForeground(Theme.SIDEBAR_TEXT);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setHorizontalAlignment(SwingConstants.LEFT);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 12));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(220, 44));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (hovering) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(255, 255, 255, 25)); // subtle translucent highlight
            g2.fillRoundRect(6, 2, getWidth() - 12, getHeight() - 4, 10, 10);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4); // left accent bar
            g2.dispose();
        }
        super.paintComponent(g);
    }
}

/**
 * A flat, square-cornered outline button styled after the AWS Management
 * Console toolbar buttons (white background, thin gray border, subtle gray
 * hover fill). Used for "Actions ▾", "Export to CSV", etc. above the table.
 */
class AwsToolbarButton extends JButton {
    private boolean hovering = false;
    private final boolean primary;

    AwsToolbarButton(String text) {
        this(text, false);
    }

    AwsToolbarButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setFont(Theme.FONT_BUTTON);
        setForeground(primary ? Color.WHITE : Theme.AWS_BUTTON_TEXT);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (primary) {
            g2.setColor(isEnabled() ? (hovering ? Theme.PRIMARY_DARK : Theme.PRIMARY) : Theme.TEXT_MUTED);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 4, 4);
        } else {
            g2.setColor(isEnabled() && hovering ? Theme.AWS_BUTTON_HOVER : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 4, 4);
            g2.setColor(isEnabled() ? Theme.AWS_BUTTON_BORDER : Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 4, 4);
        }
        g2.dispose();
        setForeground(primary ? Color.WHITE : (isEnabled() ? Theme.AWS_BUTTON_TEXT : Theme.TEXT_MUTED));
        super.paintComponent(g);
    }
}

/** A rounded-corner border we can attach to text fields, combo boxes, and text areas. */
class RoundedBorder extends AbstractBorder {
    private final int radius;
    private final Color color;

    RoundedBorder(int radius, Color color) {
        this.radius = radius;
        this.color = color;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(8, 12, 8, 12);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(8, 12, 8, 12);
        return insets;
    }
}

/** A simple rounded "card" panel used for the dashboard summary boxes. */
class CardPanel extends JPanel {
    CardPanel() {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.CARD_BG);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
        g2.setColor(Theme.BORDER);
        g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
        g2.dispose();
        super.paintComponent(g);
    }
}

/** Small helper: builds a styled JTextField already wrapped with our rounded border. */
class StyledFields {
    static JTextField textField(String initialText) {
        JTextField field = new JTextField(initialText);
        field.setFont(Theme.FONT_LABEL);
        field.setBorder(new RoundedBorder(10, Theme.BORDER));
        return field;
    }

    static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(Theme.FONT_LABEL);
        field.setBorder(new RoundedBorder(10, Theme.BORDER));
        return field;
    }

    static JComboBox<String> comboBox(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setFont(Theme.FONT_LABEL);
        box.setBorder(new RoundedBorder(10, Theme.BORDER));
        return box;
    }

    static JTextArea textArea(String initialText, int rows) {
        JTextArea area = new JTextArea(initialText, rows, 15);
        area.setFont(Theme.FONT_LABEL);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new RoundedBorder(10, Theme.BORDER));
        return area;
    }

    static JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_LABEL);
        label.setForeground(Theme.TEXT_DARK);
        return label;
    }
}

// ================================================================
// MODEL CLASSES
// ================================================================

class User {
    int id;
    String name;
    String email;
    String password;

    User(int id, String name, String email, String password) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
    }
}

class Expense {
    int id;
    String title;
    String category;
    double amount;
    String date;
    String description;
    int userId;

    Expense(int id, String title, String category, double amount, String date, String description, int userId) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.date = date;
        this.description = description;
        this.userId = userId;
    }
}

// ================================================================
// APP DATA - in-memory "fake database"
// ================================================================

class AppData {
    static List<User> users = new ArrayList<>();
    static List<Expense> expenses = new ArrayList<>();
    static int nextUserId = 1;
    static int nextExpenseId = 1;

    // Files used to persist data on disk so that data survives app restarts.
    private static final String USERS_FILE = "users.txt";
    private static final String EXPENSES_FILE = "expenses.txt";

    // Load any previously saved data as soon as the class is used.
    static {
        loadUsers();
        loadExpenses();
    }

    static boolean emailExists(String email) {
        for (User u : users) if (u.email.equalsIgnoreCase(email)) return true;
        return false;
    }

    static boolean registerUser(String name, String email, String password) {
        if (emailExists(email)) return false;
        users.add(new User(nextUserId, name, email, password));
        nextUserId++;
        saveUsers();
        return true;
    }

    static User loginUser(String email, String password) {
        for (User u : users) {
            if (u.email.equalsIgnoreCase(email) && u.password.equals(password)) return u;
        }
        return null;
    }

    static void addExpense(String title, String category, double amount, String date, String description, int userId) {
        expenses.add(new Expense(nextExpenseId, title, category, amount, date, description, userId));
        nextExpenseId++;
        saveExpenses();
    }

    static void updateExpense(Expense updated) {
        for (Expense e : expenses) {
            if (e.id == updated.id) {
                e.title = updated.title;
                e.category = updated.category;
                e.amount = updated.amount;
                e.date = updated.date;
                e.description = updated.description;
                saveExpenses();
                return;
            }
        }
    }

    static void deleteExpense(int expenseId) {
        expenses.removeIf(e -> e.id == expenseId);
        saveExpenses();
    }

    // ------------------------------------------------------------
    // FILE PERSISTENCE - saves/loads users & expenses as simple
    // pipe-separated ("|") text files next to the program.
    // ------------------------------------------------------------

    private static String escape(String s) {
        // Replace any "|" in the actual text so it doesn't break our simple format.
        return s == null ? "" : s.replace("|", "/");
    }

    private static void saveUsers() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(USERS_FILE))) {
            for (User u : users) {
                writer.println(u.id + "|" + escape(u.name) + "|" + escape(u.email) + "|" + escape(u.password));
            }
        } catch (IOException ex) {
            System.out.println("Could not save users: " + ex.getMessage());
        }
    }

    private static void loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) return;

        users.clear();
        int maxId = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length < 4) continue;
                int id = Integer.parseInt(parts[0]);
                users.add(new User(id, parts[1], parts[2], parts[3]));
                if (id > maxId) maxId = id;
            }
        } catch (IOException ex) {
            System.out.println("Could not load users: " + ex.getMessage());
        }
        nextUserId = maxId + 1;
    }

    private static void saveExpenses() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(EXPENSES_FILE))) {
            for (Expense e : expenses) {
                writer.println(e.id + "|" + escape(e.title) + "|" + escape(e.category) + "|" + e.amount
                        + "|" + escape(e.date) + "|" + escape(e.description) + "|" + e.userId);
            }
        } catch (IOException ex) {
            System.out.println("Could not save expenses: " + ex.getMessage());
        }
    }

    private static void loadExpenses() {
        File file = new File(EXPENSES_FILE);
        if (!file.exists()) return;

        expenses.clear();
        int maxId = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length < 7) continue;
                int id = Integer.parseInt(parts[0]);
                double amount = Double.parseDouble(parts[3]);
                int userId = Integer.parseInt(parts[6]);
                expenses.add(new Expense(id, parts[1], parts[2], amount, parts[4], parts[5], userId));
                if (id > maxId) maxId = id;
            }
        } catch (IOException ex) {
            System.out.println("Could not load expenses: " + ex.getMessage());
        }
        nextExpenseId = maxId + 1;
    }

    static List<Expense> getAllExpenses(int userId) {
        List<Expense> result = new ArrayList<>();
        for (Expense e : expenses) if (e.userId == userId) result.add(e);
        return result;
    }

    static List<Expense> searchExpenses(int userId, String keyword) {
        List<Expense> result = new ArrayList<>();
        String lower = keyword.toLowerCase();
        for (Expense e : expenses) if (e.userId == userId && e.title.toLowerCase().contains(lower)) result.add(e);
        return result;
    }

    static List<Expense> filterByCategory(int userId, String category) {
        if (category.equals("All")) return getAllExpenses(userId);
        List<Expense> result = new ArrayList<>();
        for (Expense e : expenses) if (e.userId == userId && e.category.equals(category)) result.add(e);
        return result;
    }

    static double getTotalExpense(int userId) {
        double total = 0;
        for (Expense e : expenses) if (e.userId == userId) total += e.amount;
        return total;
    }

    static double getTodayExpense(int userId) {
        String today = LocalDate.now().toString();
        double total = 0;
        for (Expense e : expenses) if (e.userId == userId && e.date.equals(today)) total += e.amount;
        return total;
    }

    static double getMonthlyExpense(int userId) {
        LocalDate now = LocalDate.now();
        String monthPrefix = String.format("%04d-%02d", now.getYear(), now.getMonthValue());
        double total = 0;
        for (Expense e : expenses) if (e.userId == userId && e.date.startsWith(monthPrefix)) total += e.amount;
        return total;
    }
}

// ================================================================
// LOGO PANEL - a small hand-drawn circular logo used on Login/Register/Sidebar
// ================================================================

class LogoBadge extends JPanel {
    private final int size;

    LogoBadge(int size) {
        this.size = size;
        setOpaque(false);
        setPreferredSize(new Dimension(size, size));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.ACCENT);
        g2.fillOval(0, 0, size, size);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, size / 2));
        FontMetrics fm = g2.getFontMetrics();
        String text = "$";
        int textWidth = fm.stringWidth(text);
        g2.drawString(text, (size - textWidth) / 2, (size + fm.getAscent() - fm.getDescent()) / 2 - 2);
        g2.dispose();
    }
}

// ================================================================
// LOGIN WINDOW - split layout: colored brand panel + white form panel
// ================================================================

class LoginFrame extends JFrame {
    private JTextField emailField;
    private JPasswordField passwordField;

    LoginFrame() {
        setTitle("Smart Expense Tracker - Login");
        setSize(760, 460);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));

        add(buildBrandPanel());
        add(buildFormPanel());
    }

    private JPanel buildBrandPanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gradient = new GradientPaint(0, 0, Theme.PRIMARY, 0, getHeight(), Theme.PRIMARY_DARK);
                g2.setPaint(gradient);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        panel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 30, 10, 30);

        JPanel innerBox = new JPanel();
        innerBox.setOpaque(false);
        innerBox.setLayout(new BoxLayout(innerBox, BoxLayout.Y_AXIS));

        LogoBadge logo = new LogoBadge(64);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel appName = new JLabel("Smart Expense Tracker");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 24));
        appName.setForeground(Color.WHITE);
        appName.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = new JLabel("Track every rupee, effortlessly.");
        tagline.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tagline.setForeground(new Color(224, 224, 250));
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        innerBox.add(logo);
        innerBox.add(Box.createVerticalStrut(16));
        innerBox.add(appName);
        innerBox.add(Box.createVerticalStrut(6));
        innerBox.add(tagline);

        panel.add(innerBox, gbc);
        return panel;
    }

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 40, 8, 40);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel title = new JLabel("Welcome back");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 40, 4, 40);
        panel.add(title, gbc);

        JLabel subtitle = new JLabel("Login to continue tracking your expenses");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 40, 24, 40);
        panel.add(subtitle, gbc);

        gbc.insets = new Insets(8, 40, 4, 40);

        gbc.gridy = 2;
        panel.add(StyledFields.formLabel("Email"), gbc);
        emailField = StyledFields.textField("");
        gbc.gridy = 3;
        panel.add(emailField, gbc);

        gbc.gridy = 4;
        panel.add(StyledFields.formLabel("Password"), gbc);
        passwordField = StyledFields.passwordField();
        gbc.gridy = 5;
        panel.add(passwordField, gbc);

        RoundedButton loginButton = new RoundedButton("Login", Theme.PRIMARY);
        gbc.gridy = 6;
        gbc.insets = new Insets(24, 40, 8, 40);
        panel.add(loginButton, gbc);

        JButton registerLink = new JButton("New here? Create an account");
        registerLink.setFont(Theme.FONT_LABEL);
        registerLink.setForeground(Theme.PRIMARY);
        registerLink.setBorderPainted(false);
        registerLink.setContentAreaFilled(false);
        registerLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        gbc.gridy = 7;
        gbc.insets = new Insets(4, 40, 8, 40);
        panel.add(registerLink, gbc);

        loginButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (email.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter both email and password.");
                return;
            }

            User user = AppData.loginUser(email, password);
            if (user != null) {
                new DashboardFrame(user).setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid email or password.",
                        "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        registerLink.addActionListener(e -> {
            new RegisterFrame().setVisible(true);
            dispose();
        });

        return panel;
    }
}

// ================================================================
// REGISTER WINDOW - same split style as Login
// ================================================================

class RegisterFrame extends JFrame {
    private JTextField nameField;
    private JTextField emailField;
    private JPasswordField passwordField;

    RegisterFrame() {
        setTitle("Smart Expense Tracker - Register");
        setSize(760, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));

        add(buildBrandPanel());
        add(buildFormPanel());
    }

    private JPanel buildBrandPanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gradient = new GradientPaint(0, 0, Theme.PRIMARY_DARK, 0, getHeight(), Theme.PRIMARY);
                g2.setPaint(gradient);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        panel.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;

        JPanel innerBox = new JPanel();
        innerBox.setOpaque(false);
        innerBox.setLayout(new BoxLayout(innerBox, BoxLayout.Y_AXIS));

        LogoBadge logo = new LogoBadge(64);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel appName = new JLabel("Join Smart Expense Tracker");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 22));
        appName.setForeground(Color.WHITE);
        appName.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = new JLabel("Create your free account in seconds.");
        tagline.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        tagline.setForeground(new Color(224, 224, 250));
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        innerBox.add(logo);
        innerBox.add(Box.createVerticalStrut(16));
        innerBox.add(appName);
        innerBox.add(Box.createVerticalStrut(6));
        innerBox.add(tagline);

        panel.add(innerBox, gbc);
        return panel;
    }

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel title = new JLabel("Create account");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 40, 4, 40);
        panel.add(title, gbc);

        JLabel subtitle = new JLabel("Start tracking your expenses today");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 40, 20, 40);
        panel.add(subtitle, gbc);

        gbc.insets = new Insets(6, 40, 4, 40);

        gbc.gridy = 2;
        panel.add(StyledFields.formLabel("Full Name"), gbc);
        nameField = StyledFields.textField("");
        gbc.gridy = 3;
        panel.add(nameField, gbc);

        gbc.gridy = 4;
        panel.add(StyledFields.formLabel("Email"), gbc);
        emailField = StyledFields.textField("");
        gbc.gridy = 5;
        panel.add(emailField, gbc);

        gbc.gridy = 6;
        panel.add(StyledFields.formLabel("Password"), gbc);
        passwordField = StyledFields.passwordField();
        gbc.gridy = 7;
        panel.add(passwordField, gbc);

        RoundedButton registerButton = new RoundedButton("Create Account", Theme.ACCENT);
        gbc.gridy = 8;
        gbc.insets = new Insets(22, 40, 8, 40);
        panel.add(registerButton, gbc);

        JButton backLink = new JButton("Already have an account? Login");
        backLink.setFont(Theme.FONT_LABEL);
        backLink.setForeground(Theme.PRIMARY);
        backLink.setBorderPainted(false);
        backLink.setContentAreaFilled(false);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        gbc.gridy = 9;
        gbc.insets = new Insets(4, 40, 8, 40);
        panel.add(backLink, gbc);

        registerButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required.");
                return;
            }
            if (!email.contains("@")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid email address.");
                return;
            }
            if (password.length() < 4) {
                JOptionPane.showMessageDialog(this, "Password must be at least 4 characters.");
                return;
            }

            boolean success = AppData.registerUser(name, email, password);
            if (success) {
                JOptionPane.showMessageDialog(this, "Registration successful! Please log in.");
                new LoginFrame().setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "That email is already registered.",
                        "Registration Failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        backLink.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        return panel;
    }
}

// ================================================================
// DASHBOARD WINDOW - dark sidebar + card summary + styled table
// ================================================================

class DashboardFrame extends JFrame {
    private final User currentUser;

    private JTable expenseTable;
    private DefaultTableModel tableModel;

    private JLabel totalValueLabel;
    private JLabel todayValueLabel;
    private JLabel monthlyValueLabel;

    private JComboBox<String> categoryFilterBox;
    private JTextField searchField;

    // Root card-switcher: swaps between the normal dashboard view and the
    // full-page "Add Expense" view (instead of a popup dialog).
    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout);
    private static final String CARD_DASHBOARD = "dashboard";
    private static final String CARD_ADD_EXPENSE = "addExpense";
    private static final String CARD_EDIT_EXPENSE = "editExpense";
    private static final String CARD_DELETE_CONFIRM = "deleteConfirm";
    private static final String CARD_EXPORT = "export";

    // Table toolbar controls (AWS-console-style Actions dropdown, above the table)
    private JLabel selectedCountLabel;
    private JMenuItem editMenuItem;
    private JMenuItem deleteMenuItem;

    private static final String[] CATEGORIES_WITH_ALL = {
            "All", "Food", "Travel", "Shopping", "Medical", "Education", "Bills", "Entertainment", "Others"
    };

    DashboardFrame(User user) {
        this.currentUser = user;

        setTitle("Smart Expense Tracker - Dashboard");
        setSize(1050, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);

        JPanel dashboardCard = new JPanel(new BorderLayout());
        dashboardCard.setBackground(Theme.BACKGROUND);
        dashboardCard.add(buildSidebar(), BorderLayout.WEST);
        dashboardCard.add(buildMainContent(), BorderLayout.CENTER);

        rootPanel.setBackground(Theme.BACKGROUND);
        rootPanel.add(dashboardCard, CARD_DASHBOARD);
        add(rootPanel, BorderLayout.CENTER);

        refreshData();
    }

    /** Swaps in a brand-new full-page Add Expense view, replacing the sidebar/dashboard entirely. */
    void showAddExpensePage() {
        AddExpensePage page = new AddExpensePage(this, currentUser.id);
        rootPanel.add(page, CARD_ADD_EXPENSE);
        rootLayout.show(rootPanel, CARD_ADD_EXPENSE);
    }

    /** Called by AddExpensePage on Cancel or after a successful save. */
    void backToDashboard() {
        rootLayout.show(rootPanel, CARD_DASHBOARD);
    }

    // ------------------- SIDEBAR -------------------

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(Theme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 0, 24, 0));

        // Brand row
        JPanel brandRow = new JPanel();
        brandRow.setOpaque(false);
        brandRow.setLayout(new BoxLayout(brandRow, BoxLayout.X_AXIS));
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        LogoBadge logo = new LogoBadge(36);
        JLabel brandText = new JLabel("  Expense Tracker");
        brandText.setForeground(Color.WHITE);
        brandText.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brandRow.add(logo);
        brandRow.add(brandText);

        JLabel userLabel = new JLabel("  " + currentUser.name);
        userLabel.setForeground(Theme.SIDEBAR_TEXT);
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userLabel.setBorder(BorderFactory.createEmptyBorder(4, 20, 0, 20));

        sidebar.add(brandRow);
        sidebar.add(userLabel);
        sidebar.add(Box.createVerticalStrut(30));

        SidebarButton addBtn = new SidebarButton("＋  Add Expense");
        SidebarButton showAllBtn = new SidebarButton("⟲  Show All");

        sidebar.add(addBtn);
        sidebar.add(showAllBtn);

        sidebar.add(Box.createVerticalGlue());

        SidebarButton logoutBtn = new SidebarButton("⎋  Logout");
        logoutBtn.setForeground(new Color(252, 165, 165));
        sidebar.add(logoutBtn);

        addBtn.addActionListener(e -> showAddExpensePage());
        showAllBtn.addActionListener(e -> {
            searchField.setText("");
            categoryFilterBox.setSelectedItem("All");
            refreshData();
        });
        logoutBtn.addActionListener(e -> handleLogout());

        return sidebar;
    }

    // ------------------- MAIN CONTENT -------------------

    private JPanel buildMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(Theme.BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        content.add(buildSummaryCards(), BorderLayout.NORTH);
        content.add(buildTableSection(), BorderLayout.CENTER);

        return content;
    }

    private JPanel buildSummaryCards() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);

        JLabel heading = new JLabel("Welcome back, " + currentUser.name + " 👋");
        heading.setFont(Theme.FONT_TITLE);
        heading.setForeground(Theme.TEXT_DARK);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        wrapper.add(heading, BorderLayout.NORTH);

        JPanel cardsRow = new JPanel(new GridLayout(1, 3, 16, 0));
        cardsRow.setOpaque(false);

        JPanel totalCard = buildCard("TOTAL EXPENSE", Theme.PRIMARY);
        totalValueLabel = (JLabel) totalCard.getClientProperty("valueLabel");

        JPanel todayCard = buildCard("TODAY'S EXPENSE", Theme.ACCENT);
        todayValueLabel = (JLabel) todayCard.getClientProperty("valueLabel");

        JPanel monthlyCard = buildCard("MONTHLY EXPENSE", new Color(245, 158, 11));
        monthlyValueLabel = (JLabel) monthlyCard.getClientProperty("valueLabel");

        cardsRow.add(totalCard);
        cardsRow.add(todayCard);
        cardsRow.add(monthlyCard);

        wrapper.add(cardsRow, BorderLayout.CENTER);
        return wrapper;
    }

    /** Builds one rounded summary card with a colored accent stripe and a big number. */
    private JPanel buildCard(String labelText, Color accentColor) {
        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout(0, 6));

        JPanel stripe = new JPanel();
        stripe.setBackground(accentColor);
        stripe.setPreferredSize(new Dimension(0, 4));
        card.add(stripe, BorderLayout.NORTH);

        JLabel label = new JLabel(labelText);
        label.setFont(Theme.FONT_CARD_LABEL);
        label.setForeground(Theme.TEXT_MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        JLabel value = new JLabel("0.00");
        value.setFont(Theme.FONT_CARD_VALUE);
        value.setForeground(Theme.TEXT_DARK);

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));
        textBox.add(label);
        textBox.add(value);

        card.add(textBox, BorderLayout.CENTER);
        card.putClientProperty("valueLabel", value);

        return card;
    }

    private JPanel buildTableSection() {
        CardPanel section = new CardPanel();
        section.setLayout(new BorderLayout(0, 12));

        JPanel topWrap = new JPanel(new BorderLayout(0, 12));
        topWrap.setOpaque(false);
        topWrap.add(buildActionToolbar(), BorderLayout.NORTH);
        topWrap.add(buildFilterRow(), BorderLayout.SOUTH);
        section.add(topWrap, BorderLayout.NORTH);

        // Table
        String[] columnNames = {"ID", "Title", "Category", "Amount", "Date", "Description"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        expenseTable = new JTable(tableModel);
        expenseTable.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        styleTable();

        expenseTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateToolbarSelectionState();
        });

        JScrollPane scrollPane = new JScrollPane(expenseTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        section.add(scrollPane, BorderLayout.CENTER);

        return section;
    }

    /**
     * AWS-console-style toolbar row shown above the table: a heading + selection
     * count on the left, and "Actions ▾" (Edit / Delete), "Export to CSV", and a
     * primary "Add expense" button on the right — replacing the old sidebar
     * buttons for these three operations.
     */
    private JPanel buildActionToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);

        JPanel headingBox = new JPanel();
        headingBox.setOpaque(false);
        headingBox.setLayout(new BoxLayout(headingBox, BoxLayout.X_AXIS));

        JLabel heading = new JLabel("Expenses");
        heading.setFont(Theme.FONT_TABLE_HEADER);
        heading.setForeground(Theme.TEXT_DARK);
        headingBox.add(heading);

        selectedCountLabel = new JLabel("");
        selectedCountLabel.setFont(Theme.FONT_CARD_LABEL);
        selectedCountLabel.setForeground(Theme.TEXT_MUTED);
        selectedCountLabel.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        headingBox.add(selectedCountLabel);

        bar.add(headingBox, BorderLayout.WEST);

        JPanel buttonsRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsRow.setOpaque(false);

        // "Actions ▾" dropdown: bundles Edit selected / Delete selected, AWS-console style.
        AwsToolbarButton actionsButton = new AwsToolbarButton("Actions  ▾");
        JPopupMenu actionsMenu = new JPopupMenu();
        editMenuItem = new JMenuItem("Edit");
        deleteMenuItem = new JMenuItem("Delete");
        deleteMenuItem.setForeground(Theme.DANGER);
        actionsMenu.add(editMenuItem);
        actionsMenu.add(deleteMenuItem);
        actionsButton.addActionListener(e -> actionsMenu.show(actionsButton, 0, actionsButton.getHeight() + 4));
        editMenuItem.addActionListener(e -> handleUpdateSelected());
        deleteMenuItem.addActionListener(e -> handleDeleteSelected());

        AwsToolbarButton exportButton = new AwsToolbarButton("⭳  Export to CSV");
        exportButton.addActionListener(e -> handleExport());

        AwsToolbarButton addButton = new AwsToolbarButton("＋  Add expense", true);
        addButton.addActionListener(e -> showAddExpensePage());

        buttonsRow.add(actionsButton);
        buttonsRow.add(exportButton);
        buttonsRow.add(addButton);

        bar.add(buttonsRow, BorderLayout.EAST);

        updateToolbarSelectionState();
        return bar;
    }

    /** Keeps the "N selected" label and the Edit/Delete menu items in sync with the table selection. */
    private void updateToolbarSelectionState() {
        int count = expenseTable == null ? 0 : expenseTable.getSelectedRowCount();
        selectedCountLabel.setText(count == 0 ? "" : (count == 1 ? "1 selected" : count + " selected"));
        editMenuItem.setEnabled(count == 1);
        deleteMenuItem.setEnabled(count >= 1);
    }

    private JPanel buildFilterRow() {
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterRow.setOpaque(false);

        filterRow.add(StyledFields.formLabel("Category:"));
        categoryFilterBox = StyledFields.comboBox(CATEGORIES_WITH_ALL);
        filterRow.add(categoryFilterBox);

        RoundedButton filterButton = new RoundedButton("Filter", Theme.PRIMARY);
        filterRow.add(filterButton);

        searchField = StyledFields.textField("");
        searchField.setPreferredSize(new Dimension(180, 32));
        filterRow.add(StyledFields.formLabel("Search:"));
        filterRow.add(searchField);

        RoundedButton searchButton = new RoundedButton("Search", Theme.PRIMARY);
        filterRow.add(searchButton);

        filterButton.addActionListener(e -> {
            String category = (String) categoryFilterBox.getSelectedItem();
            loadExpensesIntoTable(AppData.filterByCategory(currentUser.id, category));
        });

        searchButton.addActionListener(e -> {
            String keyword = searchField.getText().trim();
            if (keyword.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please type something to search.");
                return;
            }
            loadExpensesIntoTable(AppData.searchExpenses(currentUser.id, keyword));
        });

        return filterRow;
    }

    /** Applies custom colors/fonts to the table: styled header + alternating row stripes. */
    private void styleTable() {
        expenseTable.setFont(Theme.FONT_TABLE_CELL);
        expenseTable.setRowHeight(30);
        expenseTable.setShowGrid(false);
        expenseTable.setIntercellSpacing(new Dimension(0, 0));
        expenseTable.setSelectionBackground(new Color(224, 224, 253));
        expenseTable.setSelectionForeground(Theme.TEXT_DARK);

        JTableHeader header = expenseTable.getTableHeader();
        header.setFont(Theme.FONT_TABLE_HEADER);
        header.setBackground(Theme.PRIMARY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer stripedRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                             boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 249, 253));
                }
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return c;
            }
        };

        for (int i = 0; i < expenseTable.getColumnCount(); i++) {
            expenseTable.getColumnModel().getColumn(i).setCellRenderer(stripedRenderer);
        }
    }

    // ------------------- ACTIONS -------------------

    private void handleUpdateSelected() {
        int[] selectedRows = expenseTable.getSelectedRows();
        if (selectedRows.length != 1) {
            JOptionPane.showMessageDialog(this, "Please select exactly one expense to edit.");
            return;
        }
        int expenseId = (int) tableModel.getValueAt(selectedRows[0], 0);
        for (Expense e : AppData.getAllExpenses(currentUser.id)) {
            if (e.id == expenseId) {
                showEditExpensePage(e);
                return;
            }
        }
    }

    private void handleDeleteSelected() {
        int[] selectedRows = expenseTable.getSelectedRows();
        if (selectedRows.length == 0) {
            JOptionPane.showMessageDialog(this, "Please select at least one expense from the table first.");
            return;
        }

        List<Integer> selectedIds = new ArrayList<>();
        for (int row : selectedRows) selectedIds.add((int) tableModel.getValueAt(row, 0));

        List<Expense> toDelete = new ArrayList<>();
        for (Expense e : AppData.getAllExpenses(currentUser.id)) {
            if (selectedIds.contains(e.id)) toDelete.add(e);
        }
        showDeleteConfirmPage(toDelete);
    }

    private void handleExport() {
        showExportPage(AppData.getAllExpenses(currentUser.id));
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    /** Swaps in a full-screen "Edit expense" page for the given expense. */
    void showEditExpensePage(Expense expenseToEdit) {
        EditExpensePage page = new EditExpensePage(this, expenseToEdit);
        rootPanel.add(page, CARD_EDIT_EXPENSE);
        rootLayout.show(rootPanel, CARD_EDIT_EXPENSE);
    }

    /** Swaps in a full-screen, AWS-style destructive-confirmation page for the selected expense(s). */
    void showDeleteConfirmPage(List<Expense> toDelete) {
        DeleteConfirmPage page = new DeleteConfirmPage(this, toDelete);
        rootPanel.add(page, CARD_DELETE_CONFIRM);
        rootLayout.show(rootPanel, CARD_DELETE_CONFIRM);
    }

    /** Swaps in a full-screen "Export to CSV" page, AWS-console export-flow style. */
    void showExportPage(List<Expense> toExport) {
        ExportPage page = new ExportPage(this, toExport);
        rootPanel.add(page, CARD_EXPORT);
        rootLayout.show(rootPanel, CARD_EXPORT);
    }

    /** Called by AddExpensePage, EditExpensePage, DeleteConfirmPage and ExportPage after saving/exporting data. */
    void refreshData() {
        loadExpensesIntoTable(AppData.getAllExpenses(currentUser.id));

        totalValueLabel.setText(String.format("%.2f", AppData.getTotalExpense(currentUser.id)));
        todayValueLabel.setText(String.format("%.2f", AppData.getTodayExpense(currentUser.id)));
        monthlyValueLabel.setText(String.format("%.2f", AppData.getMonthlyExpense(currentUser.id)));
    }

    private void loadExpensesIntoTable(List<Expense> list) {
        tableModel.setRowCount(0);
        for (Expense e : list) {
            tableModel.addRow(new Object[]{e.id, e.title, e.category, e.amount, e.date, e.description});
        }
    }
}

// ================================================================
// CATEGORY CHIP - a rounded, selectable "pill" used instead of a
// dropdown on the new full-page Add Expense screen.
// ================================================================

class CategoryChip extends JButton {
    private boolean selected = false;

    CategoryChip(String text) {
        super(text);
        setFont(Theme.FONT_BUTTON);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        applyColors();
    }

    void setSelectedChip(boolean selected) {
        this.selected = selected;
        applyColors();
        repaint();
    }

    boolean isSelectedChip() {
        return selected;
    }

    private void applyColors() {
        setForeground(selected ? Color.WHITE : Theme.TEXT_DARK);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(selected ? Theme.PRIMARY : Theme.BACKGROUND);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 20, 20));
        g2.setColor(selected ? Theme.PRIMARY : Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
        g2.dispose();
        super.paintComponent(g);
    }
}

// ================================================================
// ADD EXPENSE PAGE - full-screen, AWS-console-style "create resource"
// page instead of a small popup: a sectioned form on the left, a
// live summary panel on the right, and a sticky action bar at the
// bottom with Cancel / Create.
// ================================================================

class AddExpensePage extends JPanel {
    private static final String[] CATEGORIES = {
            "Food", "Travel", "Shopping", "Medical", "Education", "Bills", "Entertainment", "Others"
    };

    private final DashboardFrame parent;
    private final int userId;

    private JTextField titleField;
    private JTextField amountField;
    private JTextField dateField;
    private JTextArea descriptionArea;
    private final List<CategoryChip> chips = new ArrayList<>();
    private String selectedCategory = CATEGORIES[0];

    private JLabel previewTitle;
    private JLabel previewCategory;
    private JLabel previewAmount;
    private JLabel previewDate;

    AddExpensePage(DashboardFrame parent, int userId) {
        this.parent = parent;
        this.userId = userId;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
    }

    // ------------------- TOP BAR -------------------

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 28, 20, 28)));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));

        JButton backLink = new JButton("‹  Back to Dashboard");
        backLink.setFont(Theme.FONT_SUBTITLE);
        backLink.setForeground(Theme.PRIMARY);
        backLink.setContentAreaFilled(false);
        backLink.setBorderPainted(false);
        backLink.setFocusPainted(false);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backLink.setHorizontalAlignment(SwingConstants.LEFT);
        backLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        backLink.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        backLink.addActionListener(e -> parent.backToDashboard());
        textBox.add(backLink);

        JLabel title = new JLabel("Add new expense");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(title);

        JLabel subtitle = new JLabel("Fill in the details below to record a new expense.");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(subtitle);

        bar.add(textBox, BorderLayout.WEST);
        return bar;
    }

    // ------------------- BODY: FORM (left) + LIVE SUMMARY (right) -------------------

    private JScrollPane buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 0, 20);
        gbc.weighty = 1;

        gbc.gridx = 0;
        gbc.weightx = 0.68;
        body.add(buildFormColumn(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.32;
        gbc.insets = new Insets(0, 0, 0, 0);
        body.add(buildSummaryColumn(), gbc);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel buildFormColumn() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        column.add(buildSection("Basic details", buildBasicDetailsForm()));
        column.add(Box.createVerticalStrut(18));
        column.add(buildSection("Amount & date", buildAmountDateForm()));
        column.add(Box.createVerticalStrut(18));
        column.add(buildSection("Description", buildDescriptionForm()));

        return column;
    }

    /** A titled section card, AWS-console style: bold section heading above a card of fields. */
    private JPanel buildSection(String heading, JComponent content) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapper.getMaximumSize().height));

        JLabel headingLabel = new JLabel(heading);
        headingLabel.setFont(Theme.FONT_TABLE_HEADER);
        headingLabel.setForeground(Theme.TEXT_DARK);
        wrapper.add(headingLabel, BorderLayout.NORTH);

        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.add(content, BorderLayout.CENTER);
        wrapper.add(card, BorderLayout.CENTER);

        return wrapper;
    }

    private JPanel buildBasicDetailsForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 4, 4, 4);

        gbc.gridy = 0;
        form.add(StyledFields.formLabel("Title"), gbc);
        titleField = StyledFields.textField("");
        titleField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        gbc.gridy = 1;
        form.add(titleField, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(14, 4, 4, 4);
        form.add(StyledFields.formLabel("Category"), gbc);
        gbc.gridy = 3;
        gbc.insets = new Insets(6, 4, 4, 4);
        form.add(buildCategoryChips(), gbc);

        return form;
    }

    private JPanel buildCategoryChips() {
        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        wrap.setOpaque(false);
        for (String category : CATEGORIES) {
            CategoryChip chip = new CategoryChip(category);
            chip.setSelectedChip(category.equals(selectedCategory));
            chip.addActionListener(e -> {
                selectedCategory = category;
                for (CategoryChip c : chips) c.setSelectedChip(false);
                chip.setSelectedChip(true);
                updatePreview();
            });
            chips.add(chip);
            wrap.add(chip);
        }
        return wrap;
    }

    private JPanel buildAmountDateForm() {
        JPanel form = new JPanel(new GridLayout(1, 2, 16, 0));
        form.setOpaque(false);

        JPanel amountBox = new JPanel(new BorderLayout(0, 6));
        amountBox.setOpaque(false);
        amountBox.add(StyledFields.formLabel("Amount"), BorderLayout.NORTH);
        amountField = StyledFields.textField("");
        amountField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        amountBox.add(amountField, BorderLayout.CENTER);

        JPanel dateBox = new JPanel(new BorderLayout(0, 6));
        dateBox.setOpaque(false);
        dateBox.add(StyledFields.formLabel("Date (yyyy-MM-dd)"), BorderLayout.NORTH);
        dateField = StyledFields.textField(LocalDate.now().toString());
        dateField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        dateBox.add(dateField, BorderLayout.CENTER);

        form.add(amountBox);
        form.add(dateBox);
        return form;
    }

    private JPanel buildDescriptionForm() {
        JPanel form = new JPanel(new BorderLayout());
        form.setOpaque(false);
        descriptionArea = StyledFields.textArea("", 4);
        form.add(new JScrollPane(descriptionArea), BorderLayout.CENTER);
        return form;
    }

    /** Right-hand "sticky" live summary card, updated as the user types. */
    private JPanel buildSummaryColumn() {
        JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Summary");
        heading.setFont(Theme.FONT_TABLE_HEADER);
        heading.setForeground(Theme.TEXT_DARK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        previewAmount = new JLabel("0.00");
        previewAmount.setFont(Theme.FONT_TITLE);
        previewAmount.setForeground(Theme.PRIMARY);
        previewAmount.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(previewAmount);
        card.add(Box.createVerticalStrut(16));

        previewTitle = addSummaryRow(card, "Title", "—");
        previewCategory = addSummaryRow(card, "Category", CATEGORIES[0]);
        previewDate = addSummaryRow(card, "Date", LocalDate.now().toString());

        column.add(card, BorderLayout.NORTH);
        return column;
    }

    /** Builds one label/value row and appends it directly onto the given summary card. */
    private JLabel addSummaryRow(JPanel summaryCard, String label, String initialValue) {
        JLabel key = new JLabel(label.toUpperCase());
        key.setFont(Theme.FONT_CARD_LABEL);
        key.setForeground(Theme.TEXT_MUTED);
        key.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel value = new JLabel(initialValue);
        value.setFont(Theme.FONT_LABEL);
        value.setForeground(Theme.TEXT_DARK);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setBorder(BorderFactory.createEmptyBorder(2, 0, 14, 0));

        summaryCard.add(key);
        summaryCard.add(value);

        return value;
    }

    private void updatePreview() {
        String titleText = titleField.getText().trim();
        previewTitle.setText(titleText.isEmpty() ? "—" : titleText);
        previewCategory.setText(selectedCategory);
        previewDate.setText(dateField.getText().trim().isEmpty() ? "—" : dateField.getText().trim());

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            previewAmount.setText(String.format("%.2f", amount));
        } catch (NumberFormatException ex) {
            previewAmount.setText("0.00");
        }
    }

    // ------------------- BOTTOM ACTION BAR -------------------

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));

        RoundedButton cancelButton = new RoundedButton("Cancel", Theme.TEXT_MUTED);
        RoundedButton createButton = new RoundedButton("Create expense", Theme.ACCENT);

        cancelButton.addActionListener(e -> parent.backToDashboard());
        createButton.addActionListener(e -> handleCreate());

        bar.add(cancelButton);
        bar.add(createButton);
        return bar;
    }

    private void handleCreate() {
        String titleText = titleField.getText().trim();
        String amountText = amountField.getText().trim();
        String dateText = dateField.getText().trim();
        String description = descriptionArea.getText().trim();

        if (titleText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a title.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than 0.");
                return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Amount must be a valid number.");
            return;
        }

        try {
            LocalDate.parse(dateText);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Date must be in yyyy-MM-dd format.");
            return;
        }

        AppData.addExpense(titleText, selectedCategory, amount, dateText, description, userId);
        JOptionPane.showMessageDialog(this, "Expense added successfully!");
        parent.refreshData();
        parent.backToDashboard();
    }
}

/** Tiny helper so we don't need three near-identical anonymous DocumentListeners everywhere. */
class SimpleDocListener implements javax.swing.event.DocumentListener {
    private final Runnable onChange;

    SimpleDocListener(Runnable onChange) {
        this.onChange = onChange;
    }

    @Override
    public void insertUpdate(javax.swing.event.DocumentEvent e) {
        onChange.run();
    }

    @Override
    public void removeUpdate(javax.swing.event.DocumentEvent e) {
        onChange.run();
    }

    @Override
    public void changedUpdate(javax.swing.event.DocumentEvent e) {
        onChange.run();
    }
}

// ================================================================
// EDIT EXPENSE PAGE - full-screen "resource details" style page,
// same layout language as AddExpensePage (top bar + sectioned form
// + live summary + sticky action bar), pre-filled with the existing
// expense instead of a small popup dialog.
// ================================================================

class EditExpensePage extends JPanel {
    private static final String[] CATEGORIES = {
            "Food", "Travel", "Shopping", "Medical", "Education", "Bills", "Entertainment", "Others"
    };

    private final DashboardFrame parent;
    private final Expense expenseToEdit;

    private JTextField titleField;
    private JTextField amountField;
    private JTextField dateField;
    private JTextArea descriptionArea;
    private final List<CategoryChip> chips = new ArrayList<>();
    private String selectedCategory;

    private JLabel previewTitle;
    private JLabel previewCategory;
    private JLabel previewAmount;
    private JLabel previewDate;

    EditExpensePage(DashboardFrame parent, Expense expenseToEdit) {
        this.parent = parent;
        this.expenseToEdit = expenseToEdit;
        this.selectedCategory = expenseToEdit.category;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
    }

    // ------------------- TOP BAR -------------------

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 28, 20, 28)));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));

        JButton backLink = new JButton("‹  Back to Dashboard");
        backLink.setFont(Theme.FONT_SUBTITLE);
        backLink.setForeground(Theme.PRIMARY);
        backLink.setContentAreaFilled(false);
        backLink.setBorderPainted(false);
        backLink.setFocusPainted(false);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backLink.setHorizontalAlignment(SwingConstants.LEFT);
        backLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        backLink.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        backLink.addActionListener(e -> parent.backToDashboard());
        textBox.add(backLink);

        JLabel title = new JLabel("Edit expense");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(title);

        JLabel subtitle = new JLabel("Update the details for \"" + expenseToEdit.title + "\".");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(subtitle);

        bar.add(textBox, BorderLayout.WEST);
        return bar;
    }

    // ------------------- BODY: FORM (left) + LIVE SUMMARY (right) -------------------

    private JScrollPane buildBody() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 0, 20);
        gbc.weighty = 1;

        gbc.gridx = 0;
        gbc.weightx = 0.68;
        body.add(buildFormColumn(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.32;
        gbc.insets = new Insets(0, 0, 0, 0);
        body.add(buildSummaryColumn(), gbc);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private JPanel buildFormColumn() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        column.add(buildSection("Basic details", buildBasicDetailsForm()));
        column.add(Box.createVerticalStrut(18));
        column.add(buildSection("Amount & date", buildAmountDateForm()));
        column.add(Box.createVerticalStrut(18));
        column.add(buildSection("Description", buildDescriptionForm()));

        return column;
    }

    private JPanel buildSection(String heading, JComponent content) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapper.getMaximumSize().height));

        JLabel headingLabel = new JLabel(heading);
        headingLabel.setFont(Theme.FONT_TABLE_HEADER);
        headingLabel.setForeground(Theme.TEXT_DARK);
        wrapper.add(headingLabel, BorderLayout.NORTH);

        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        card.add(content, BorderLayout.CENTER);
        wrapper.add(card, BorderLayout.CENTER);

        return wrapper;
    }

    private JPanel buildBasicDetailsForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.insets = new Insets(4, 4, 4, 4);

        gbc.gridy = 0;
        form.add(StyledFields.formLabel("Title"), gbc);
        titleField = StyledFields.textField(expenseToEdit.title);
        titleField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        gbc.gridy = 1;
        form.add(titleField, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(14, 4, 4, 4);
        form.add(StyledFields.formLabel("Category"), gbc);
        gbc.gridy = 3;
        gbc.insets = new Insets(6, 4, 4, 4);
        form.add(buildCategoryChips(), gbc);

        return form;
    }

    private JPanel buildCategoryChips() {
        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        wrap.setOpaque(false);
        for (String category : CATEGORIES) {
            CategoryChip chip = new CategoryChip(category);
            chip.setSelectedChip(category.equals(selectedCategory));
            chip.addActionListener(e -> {
                selectedCategory = category;
                for (CategoryChip c : chips) c.setSelectedChip(false);
                chip.setSelectedChip(true);
                updatePreview();
            });
            chips.add(chip);
            wrap.add(chip);
        }
        return wrap;
    }

    private JPanel buildAmountDateForm() {
        JPanel form = new JPanel(new GridLayout(1, 2, 16, 0));
        form.setOpaque(false);

        JPanel amountBox = new JPanel(new BorderLayout(0, 6));
        amountBox.setOpaque(false);
        amountBox.add(StyledFields.formLabel("Amount"), BorderLayout.NORTH);
        amountField = StyledFields.textField(String.valueOf(expenseToEdit.amount));
        amountField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        amountBox.add(amountField, BorderLayout.CENTER);

        JPanel dateBox = new JPanel(new BorderLayout(0, 6));
        dateBox.setOpaque(false);
        dateBox.add(StyledFields.formLabel("Date (yyyy-MM-dd)"), BorderLayout.NORTH);
        dateField = StyledFields.textField(expenseToEdit.date);
        dateField.getDocument().addDocumentListener(new SimpleDocListener(this::updatePreview));
        dateBox.add(dateField, BorderLayout.CENTER);

        form.add(amountBox);
        form.add(dateBox);
        return form;
    }

    private JPanel buildDescriptionForm() {
        JPanel form = new JPanel(new BorderLayout());
        form.setOpaque(false);
        descriptionArea = StyledFields.textArea(expenseToEdit.description, 4);
        form.add(new JScrollPane(descriptionArea), BorderLayout.CENTER);
        return form;
    }

    private JPanel buildSummaryColumn() {
        JPanel column = new JPanel(new BorderLayout());
        column.setOpaque(false);

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Summary");
        heading.setFont(Theme.FONT_TABLE_HEADER);
        heading.setForeground(Theme.TEXT_DARK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(14));

        previewAmount = new JLabel(String.format("%.2f", expenseToEdit.amount));
        previewAmount.setFont(Theme.FONT_TITLE);
        previewAmount.setForeground(Theme.PRIMARY);
        previewAmount.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(previewAmount);
        card.add(Box.createVerticalStrut(16));

        previewTitle = addSummaryRow(card, "Title", expenseToEdit.title);
        previewCategory = addSummaryRow(card, "Category", expenseToEdit.category);
        previewDate = addSummaryRow(card, "Date", expenseToEdit.date);

        column.add(card, BorderLayout.NORTH);
        return column;
    }

    private JLabel addSummaryRow(JPanel summaryCard, String label, String initialValue) {
        JLabel key = new JLabel(label.toUpperCase());
        key.setFont(Theme.FONT_CARD_LABEL);
        key.setForeground(Theme.TEXT_MUTED);
        key.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel value = new JLabel(initialValue);
        value.setFont(Theme.FONT_LABEL);
        value.setForeground(Theme.TEXT_DARK);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setBorder(BorderFactory.createEmptyBorder(2, 0, 14, 0));

        summaryCard.add(key);
        summaryCard.add(value);

        return value;
    }

    private void updatePreview() {
        String titleText = titleField.getText().trim();
        previewTitle.setText(titleText.isEmpty() ? "—" : titleText);
        previewCategory.setText(selectedCategory);
        previewDate.setText(dateField.getText().trim().isEmpty() ? "—" : dateField.getText().trim());

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            previewAmount.setText(String.format("%.2f", amount));
        } catch (NumberFormatException ex) {
            previewAmount.setText("0.00");
        }
    }

    // ------------------- BOTTOM ACTION BAR -------------------

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));

        RoundedButton cancelButton = new RoundedButton("Cancel", Theme.TEXT_MUTED);
        RoundedButton saveButton = new RoundedButton("Save changes", Theme.PRIMARY);

        cancelButton.addActionListener(e -> parent.backToDashboard());
        saveButton.addActionListener(e -> handleSave());

        bar.add(cancelButton);
        bar.add(saveButton);
        return bar;
    }

    private void handleSave() {
        String titleText = titleField.getText().trim();
        String amountText = amountField.getText().trim();
        String dateText = dateField.getText().trim();
        String description = descriptionArea.getText().trim();

        if (titleText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a title.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "Amount must be greater than 0.");
                return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Amount must be a valid number.");
            return;
        }

        try {
            LocalDate.parse(dateText);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Date must be in yyyy-MM-dd format.");
            return;
        }

        expenseToEdit.title = titleText;
        expenseToEdit.category = selectedCategory;
        expenseToEdit.amount = amount;
        expenseToEdit.date = dateText;
        expenseToEdit.description = description;

        AppData.updateExpense(expenseToEdit);
        JOptionPane.showMessageDialog(this, "Expense updated successfully!");
        parent.refreshData();
        parent.backToDashboard();
    }
}

// ================================================================
// DELETE CONFIRM PAGE - full-screen, AWS-console-style destructive
// confirmation page (like deleting an S3 bucket or EC2 instance):
// a red warning banner, a list of exactly what will be removed, and
// a "type DELETE to confirm" field gating the destructive button.
// ================================================================

class DeleteConfirmPage extends JPanel {
    private final DashboardFrame parent;
    private final List<Expense> toDelete;
    private JTextField confirmField;
    private RoundedButton deleteButton;

    DeleteConfirmPage(DashboardFrame parent, List<Expense> toDelete) {
        this.parent = parent;
        this.toDelete = toDelete;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 28, 20, 28)));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));

        JButton backLink = new JButton("‹  Back to Dashboard");
        backLink.setFont(Theme.FONT_SUBTITLE);
        backLink.setForeground(Theme.PRIMARY);
        backLink.setContentAreaFilled(false);
        backLink.setBorderPainted(false);
        backLink.setFocusPainted(false);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backLink.setHorizontalAlignment(SwingConstants.LEFT);
        backLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        backLink.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        backLink.addActionListener(e -> parent.backToDashboard());
        textBox.add(backLink);

        String titleText = toDelete.size() == 1 ? "Delete expense" : "Delete " + toDelete.size() + " expenses";
        JLabel title = new JLabel(titleText);
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(title);

        JLabel subtitle = new JLabel("This action permanently removes the selected data.");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(subtitle);

        bar.add(textBox, BorderLayout.WEST);
        return bar;
    }

    private JScrollPane buildBody() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        body.add(buildWarningBanner());
        body.add(Box.createVerticalStrut(18));
        body.add(buildItemsCard());
        body.add(Box.createVerticalStrut(18));
        body.add(buildConfirmCard());

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(body, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** Red/amber warning banner, AWS-console style, explaining the consequence of the action. */
    private JPanel buildWarningBanner() {
        JPanel banner = new JPanel(new BorderLayout(10, 0));
        banner.setBackground(Theme.DANGER_BG);
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.DANGER, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JLabel icon = new JLabel("⚠");
        icon.setFont(new Font("Segoe UI", Font.BOLD, 20));
        icon.setForeground(Theme.DANGER);
        banner.add(icon, BorderLayout.WEST);

        JLabel text = new JLabel("<html>You are about to permanently delete "
                + (toDelete.size() == 1 ? "this expense" : "these " + toDelete.size() + " expenses")
                + ". This cannot be undone.</html>");
        text.setFont(Theme.FONT_LABEL);
        text.setForeground(Theme.DANGER_DARK);
        banner.add(text, BorderLayout.CENTER);

        return banner;
    }

    /** Card listing exactly which expenses will be removed. */
    private JPanel buildItemsCard() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapper.getMaximumSize().height));

        JLabel headingLabel = new JLabel("Items to be deleted");
        headingLabel.setFont(Theme.FONT_TABLE_HEADER);
        headingLabel.setForeground(Theme.TEXT_DARK);
        wrapper.add(headingLabel, BorderLayout.NORTH);

        String[] columnNames = {"Title", "Category", "Amount", "Date"};
        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Expense e : toDelete) {
            model.addRow(new Object[]{e.title, e.category, String.format("%.2f", e.amount), e.date});
        }
        JTable table = new JTable(model);
        table.setFont(Theme.FONT_TABLE_CELL);
        table.setRowHeight(28);
        table.setShowGrid(false);
        table.getTableHeader().setFont(Theme.FONT_TABLE_HEADER);
        table.getTableHeader().setBackground(Theme.PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setEnabled(false);

        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.setPreferredSize(new Dimension(0, Math.min(220, 40 + toDelete.size() * 28)));
        card.add(tableScroll, BorderLayout.CENTER);
        wrapper.add(card, BorderLayout.CENTER);

        return wrapper;
    }

    /** "Type DELETE to confirm" card — the destructive button stays disabled until this matches. */
    private JPanel buildConfirmCard() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapper.getMaximumSize().height));

        JLabel headingLabel = new JLabel("Confirm deletion");
        headingLabel.setFont(Theme.FONT_TABLE_HEADER);
        headingLabel.setForeground(Theme.TEXT_DARK);
        wrapper.add(headingLabel, BorderLayout.NORTH);

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel instructions = new JLabel("To confirm, type \"delete\" in the field below.");
        instructions.setFont(Theme.FONT_LABEL);
        instructions.setForeground(Theme.TEXT_DARK);
        instructions.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(instructions);
        card.add(Box.createVerticalStrut(10));

        confirmField = StyledFields.textField("");
        confirmField.setAlignmentX(Component.LEFT_ALIGNMENT);
        confirmField.setMaximumSize(new Dimension(260, 34));
        confirmField.getDocument().addDocumentListener(new SimpleDocListener(this::updateConfirmState));
        card.add(confirmField);

        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    private void updateConfirmState() {
        if (deleteButton != null) {
            deleteButton.setEnabled(confirmField.getText().trim().equalsIgnoreCase("delete"));
        }
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));

        RoundedButton cancelButton = new RoundedButton("Cancel", Theme.TEXT_MUTED);
        deleteButton = new RoundedButton("Delete", Theme.DANGER);
        deleteButton.setEnabled(false);

        cancelButton.addActionListener(e -> parent.backToDashboard());
        deleteButton.addActionListener(e -> handleDelete());

        bar.add(cancelButton);
        bar.add(deleteButton);
        return bar;
    }

    private void handleDelete() {
        for (Expense e : toDelete) {
            AppData.deleteExpense(e.id);
        }
        JOptionPane.showMessageDialog(this,
                toDelete.size() == 1 ? "Expense deleted successfully!" : toDelete.size() + " expenses deleted successfully!");
        parent.refreshData();
        parent.backToDashboard();
    }
}

// ================================================================
// EXPORT PAGE - full-screen, AWS-console-style "export" flow (like
// exporting a report or downloading query results): a summary of
// what will be exported, a preview table, and a "Download CSV"
// action that opens the save dialog.
// ================================================================

class ExportPage extends JPanel {
    private final DashboardFrame parent;
    private final List<Expense> toExport;

    ExportPage(DashboardFrame parent, List<Expense> toExport) {
        this.parent = parent;
        this.toExport = toExport;

        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 28, 20, 28)));

        JPanel textBox = new JPanel();
        textBox.setOpaque(false);
        textBox.setLayout(new BoxLayout(textBox, BoxLayout.Y_AXIS));

        JButton backLink = new JButton("‹  Back to Dashboard");
        backLink.setFont(Theme.FONT_SUBTITLE);
        backLink.setForeground(Theme.PRIMARY);
        backLink.setContentAreaFilled(false);
        backLink.setBorderPainted(false);
        backLink.setFocusPainted(false);
        backLink.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backLink.setHorizontalAlignment(SwingConstants.LEFT);
        backLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        backLink.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        backLink.addActionListener(e -> parent.backToDashboard());
        textBox.add(backLink);

        JLabel title = new JLabel("Export to CSV");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(title);

        JLabel subtitle = new JLabel("Review what will be exported, then download the file.");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        textBox.add(subtitle);

        bar.add(textBox, BorderLayout.WEST);
        return bar;
    }

    private JScrollPane buildBody() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        body.add(buildInfoBanner());
        body.add(Box.createVerticalStrut(18));
        body.add(buildPreviewCard());

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(body, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(wrap);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** Blue-ish info banner summarizing the export, AWS-console style. */
    private JPanel buildInfoBanner() {
        JPanel banner = new JPanel(new BorderLayout(10, 0));
        banner.setBackground(Theme.WARNING_BG);
        banner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.WARNING_BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JLabel icon = new JLabel("ⓘ");
        icon.setFont(new Font("Segoe UI", Font.BOLD, 20));
        icon.setForeground(new Color(180, 130, 20));
        banner.add(icon, BorderLayout.WEST);

        double total = 0;
        for (Expense e : toExport) total += e.amount;

        JLabel text = new JLabel("<html>You are about to export <b>" + toExport.size()
                + "</b> expense" + (toExport.size() == 1 ? "" : "s") + " (total "
                + String.format("%.2f", total) + ") to a CSV file.</html>");
        text.setFont(Theme.FONT_LABEL);
        text.setForeground(new Color(120, 88, 15));
        banner.add(text, BorderLayout.CENTER);

        return banner;
    }

    /** Read-only preview table of the rows that will be exported. */
    private JPanel buildPreviewCard() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapper.getMaximumSize().height));

        JLabel headingLabel = new JLabel("Preview");
        headingLabel.setFont(Theme.FONT_TABLE_HEADER);
        headingLabel.setForeground(Theme.TEXT_DARK);
        wrapper.add(headingLabel, BorderLayout.NORTH);

        String[] columnNames = {"ID", "Title", "Category", "Amount", "Date", "Description"};
        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Expense e : toExport) {
            model.addRow(new Object[]{e.id, e.title, e.category, String.format("%.2f", e.amount), e.date, e.description});
        }
        JTable table = new JTable(model);
        table.setFont(Theme.FONT_TABLE_CELL);
        table.setRowHeight(28);
        table.setShowGrid(false);
        table.getTableHeader().setFont(Theme.FONT_TABLE_HEADER);
        table.getTableHeader().setBackground(Theme.PRIMARY);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setEnabled(false);

        CardPanel card = new CardPanel();
        card.setLayout(new BorderLayout());
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(null);
        tableScroll.setPreferredSize(new Dimension(0, 320));
        card.add(tableScroll, BorderLayout.CENTER);
        wrapper.add(card, BorderLayout.CENTER);

        return wrapper;
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 14));
        bar.setBackground(Theme.CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));

        RoundedButton cancelButton = new RoundedButton("Cancel", Theme.TEXT_MUTED);
        RoundedButton downloadButton = new RoundedButton("Download CSV", Theme.ACCENT);

        cancelButton.addActionListener(e -> parent.backToDashboard());
        downloadButton.addActionListener(e -> handleDownload());

        bar.add(cancelButton);
        bar.add(downloadButton);
        return bar;
    }

    private void handleDownload() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("expenses.csv"));
        int result = fileChooser.showSaveDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (FileWriter writer = new FileWriter(file)) {
                writer.write("ID,Title,Category,Amount,Date,Description\n");
                for (Expense e : toExport) {
                    writer.write(e.id + "," + e.title + "," + e.category + "," +
                            e.amount + "," + e.date + "," + e.description + "\n");
                }
                JOptionPane.showMessageDialog(this, "Exported to:\n" + file.getAbsolutePath());
                parent.backToDashboard();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
            }
        }
    }
}
