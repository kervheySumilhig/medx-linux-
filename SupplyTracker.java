import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.*;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MedX - Medical Supply Expiration Tracker (Java Swing)
 * Screens: Dashboard, Inventory, Add/Edit Supply, Supply Details,
 *          Expirations & Reminders, Activity History, Delete + Exit confirmations.
 *
 * Compile:  javac SupplyTracker.java
 * Run:      java SupplyTracker
 */
public class SupplyTracker extends JFrame {

    // ---------- theme ----------
    static final Color SIDEBAR = new Color(0x0E3B36), ACCENT = new Color(0x22B14C), BG = new Color(0xF3F6FA);
    static final Color INK = new Color(0x1B2A3A), MUTED = new Color(0x6B7C8F), LINE = new Color(0xE3E9F0), ZEBRA = new Color(0xF9FBFD);
    static final Color RED = new Color(0xE5484D), AMBER = new Color(0xF2A20C), GREEN = new Color(0x2FB67C), BLUE = new Color(0x3B82F6), GREY = new Color(0x8A99AB);
    static final String UI_FONT = pickFont("Ubuntu", "Noto Sans", "Inter", "Cantarell", "DejaVu Sans", "Liberation Sans", "Segoe UI");
    static String pickFont(String... prefs) {
        String[] avail = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String p : prefs) {
            for (String a : avail) { if (a.equalsIgnoreCase(p)) return a; }
        }
        return Font.SANS_SERIF;
    }
    static Image appIcon(int s) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(s, s, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics(); logoIcon(s).paintIcon(null, g2, 0, 0); g2.dispose(); return img;
    }
    static final Font F_TITLE = new Font(UI_FONT, Font.BOLD, 28), F_H2 = new Font(UI_FONT, Font.BOLD, 18);
    static final Font F_BODY = new Font(UI_FONT, Font.PLAIN, 14), F_BOLD = new Font(UI_FONT, Font.BOLD, 14);
    static final Font F_SMALL = new Font(UI_FONT, Font.PLAIN, 12), F_PILL = new Font(UI_FONT, Font.BOLD, 12);
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MM/dd/uuuu").withResolverStyle(ResolverStyle.STRICT);
    static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("MM/dd/yyyy  hh:mm a");
    static final String[] CATEGORIES = {"Antibiotics", "Pain Relief", "PPE", "Syringes & Needles", "First Aid", "IV Fluids", "Other"};

    // ---------- data ----------
    static class Supply {
        String name, category, batch, location; LocalDate expiry;
        Supply(String n, String c, String b, LocalDate e, String l) { name = n; category = c; batch = b; expiry = e; location = l; }
    }
    static class Log {
        LocalDateTime time; String user, action, name;
        Log(LocalDateTime t, String u, String a, String n) { time = t; user = u; action = a; name = n; }
    }

    final List<Supply> supplies = new ArrayList<>();
    final List<Log> history = new ArrayList<>();
    final String user;
    int notifyDays = 30;
    boolean push = true, email = false;
    Supply detail;

    // ---------- ui state ----------
    final CardLayout cards = new CardLayout();
    final JPanel content = new JPanel(cards);
    final Map<String, NavButton> nav = new LinkedHashMap<>();
    final JPanel dashboard = new JPanel(new BorderLayout()), inventory = new JPanel(new BorderLayout(0, 18)),
            remindersPanel = new JPanel(new BorderLayout(0, 20)), historyPanel = new JPanel(new BorderLayout(0, 18)),
            detailsPanel = new JPanel(new BorderLayout(0, 18));
    DefaultTableModel invModel, histModel;
    JTable invTable, histTable;
    TableRowSorter<DefaultTableModel> invSorter, histSorter;
    HintField invSearch, histSearch;

    public SupplyTracker(String user) {
        super("MedX - Medical Supply Expiration Tracker");
        setIconImage(appIcon(64));
        this.user = user;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() { public void windowClosing(WindowEvent e) { exitApp(); } });
        seed();
        buildUI();
        refreshAll();
        showCard("dashboard");
        setSize(1180, 740);
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);
        installFullScreenKeys(this);
    }

    // ================= data helpers =================
    void seed() {
        LocalDate t = LocalDate.now();
        supplies.add(new Supply("Syringe 5ml", "Syringes & Needles", "S221", t.plusDays(12), "Aisle A, Shelf 1"));
        supplies.add(new Supply("Surgical Gloves", "PPE", "G908", t.plusDays(180), "Aisle B, Shelf 3"));
        supplies.add(new Supply("Aspirin", "Pain Relief", "A305", t.minusDays(8), "Aisle D, Shelf 1"));
        supplies.add(new Supply("Amoxicillin 500mg", "Antibiotics", "B412", t.plusDays(20), "Aisle C, Shelf 2"));
        supplies.add(new Supply("Paracetamol 500mg", "Pain Relief", "P771", t.plusDays(240), "Aisle D, Shelf 2"));
        supplies.add(new Supply("N95 Respirator Masks", "PPE", "M120", t.plusDays(400), "Aisle B, Shelf 1"));
        supplies.add(new Supply("Betadine Solution", "First Aid", "F054", t.plusDays(25), "Aisle E, Shelf 4"));
        supplies.add(new Supply("Sterile Gauze Pads", "First Aid", "G219", t.minusDays(30), "Aisle E, Shelf 2"));
        supplies.add(new Supply("IV Saline 500ml", "IV Fluids", "I660", t.plusDays(95), "Aisle F, Shelf 1"));
        supplies.add(new Supply("Ibuprofen 200mg", "Pain Relief", "I402", t.minusDays(2), "Aisle D, Shelf 3"));
        LocalDateTime n = LocalDateTime.now();
        history.add(new Log(n.minusHours(1), "Dr. Santos", "Added", "Amoxicillin 500mg"));
        history.add(new Log(n.minusHours(2), "Dr. Santos", "Added", "Aspirin"));
        history.add(new Log(n.minusHours(5), "Nurse Lee", "Updated", "Aspirin"));
        history.add(new Log(n.minusDays(1), "Nurse Lee", "Added", "Betadine Solution"));
        history.add(new Log(n.minusDays(2), "Dr. Santos", "Added", "Syringe 5ml"));
    }

    String status(Supply s) {
        long d = ChronoUnit.DAYS.between(LocalDate.now(), s.expiry);
        return d < 0 ? "Expired" : d <= notifyDays ? "Expiring Soon" : "Safe";
    }
    static Color statusColor(String st) { return st.equals("Expired") ? RED : st.equals("Expiring Soon") ? AMBER : GREEN; }
    static String daysText(Supply s) {
        long d = ChronoUnit.DAYS.between(LocalDate.now(), s.expiry);
        if (d < 0) return "Expired " + (-d) + (d == -1 ? " day ago" : " days ago");
        if (d == 0) return "Expires today";
        return d + (d == 1 ? " day left" : " days left");
    }
    static String ago(LocalDateTime t) {
        long m = Duration.between(t, LocalDateTime.now()).toMinutes();
        if (m < 1) return "just now";
        if (m < 60) return m + " min ago";
        long h = m / 60;
        if (h < 24) return h + (h == 1 ? " hour ago" : " hours ago");
        long d = h / 24;
        return d + (d == 1 ? " day ago" : " days ago");
    }
    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    void log(String action, String name) { history.add(0, new Log(LocalDateTime.now(), user, action, name)); }

    // ================= small UI helpers =================
    static JLabel label(String t, Font f, Color c) { JLabel l = new JLabel(t); l.setFont(f); l.setForeground(c); return l; }
    static <T extends JComponent> T left(T c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }
    static JPanel vbox() { JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setOpaque(false); return p; }
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
    static DocumentListener onChange(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }
    static JPanel header(String title, String sub, JComponent right) {
        JPanel h = new JPanel(new BorderLayout()); h.setOpaque(false);
        JPanel t = vbox(); t.add(left(label(title, F_TITLE, INK))); t.add(left(label(sub, F_BODY, MUTED)));
        h.add(t, BorderLayout.WEST);
        if (right != null) { JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6)); r.setOpaque(false); r.add(right); h.add(r, BorderLayout.EAST); }
        return h;
    }
    static void page(JPanel p) { p.removeAll(); p.setBackground(BG); p.setBorder(new EmptyBorder(28, 32, 24, 32)); }

    /** White rounded card with a soft shadow, optional gradient. */
    static class Round extends JPanel {
        Color c1, c2; int arc;
        Round(LayoutManager lm, Color c1, Color c2, int arc) { super(lm); this.c1 = c1; this.c2 = c2; this.arc = arc; setOpaque(false); }
        Round(LayoutManager lm, Color c, int arc) { this(lm, c, null, arc); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            int w = getWidth() - 4, h = getHeight() - 5;
            g2.setColor(new Color(20, 40, 70, 14)); g2.fillRoundRect(2, 5, w, h, arc, arc);
            g2.setPaint(c2 == null ? c1 : new GradientPaint(0, 0, c1, w, h, c2)); g2.fillRoundRect(0, 0, w, h, arc, arc);
            g2.dispose(); super.paintComponent(g);
        }
    }

    /** Rounded button with hover + press feedback. */
    static class FancyButton extends JButton {
        final Color base; boolean hover;
        FancyButton(String t, Color c) {
            super(t); base = c;
            setForeground(Color.WHITE); setFont(F_BOLD); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false);
            setBorder(new EmptyBorder(10, 22, 10, 22)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            g2.setColor(!isEnabled() ? new Color(0xB8C2CE) : getModel().isPressed() ? base.darker().darker() : hover ? base.darker() : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14); g2.dispose(); super.paintComponent(g);
        }
    }

    /** Status pill (Expired / Expiring Soon / Safe). */
    static class Pill extends JComponent {
        String text = ""; Color color = GREEN;
        Pill(String t, Color c) { set(t, c); }
        void set(String t, Color c) { text = t; color = c; repaint(); }
        public Dimension getPreferredSize() { return new Dimension(getFontMetrics(F_PILL).stringWidth(text) + 26, 26); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.setColor(color.darker()); g2.setFont(F_PILL); FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent()); g2.dispose();
        }
    }

    /** Text field with placeholder + focus highlight. */
    static class HintField extends JTextField {
        final String hint;
        HintField(String h) {
            hint = h; setFont(F_BODY); setForeground(INK); setCaretColor(ACCENT); setBorder(border(LINE));
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { setBorder(border(ACCENT)); }
                public void focusLost(FocusEvent e) { setBorder(border(LINE)); }
            });
        }
        static javax.swing.border.Border border(Color c) { return BorderFactory.createCompoundBorder(new LineBorder(c, 1, true), new EmptyBorder(9, 12, 9, 12)); }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(new Color(0xA0AEBD)); g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics(); g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent()); g2.dispose();
            }
        }
    }

    /** Sidebar button. */
    static class NavButton extends JButton {
        boolean active;
        NavButton(String t) {
            super(t); setFont(new Font(UI_FONT, Font.BOLD, 15)); setHorizontalAlignment(LEFT); setBorder(new EmptyBorder(12, 22, 12, 12));
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
            if (active) { g2.setColor(new Color(34, 177, 76, 60)); g2.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 14, 14); g2.setColor(ACCENT); g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4); }
            else if (getModel().isRollover()) { g2.setColor(new Color(255, 255, 255, 22)); g2.fillRoundRect(0, 2, getWidth(), getHeight() - 4, 14, 14); }
            g2.dispose();
            setForeground(active ? Color.WHITE : new Color(0xB8C7D9)); super.paintComponent(g);
        }
    }

    // ================= layout =================
    void buildUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        content.setBackground(BG);
        content.add(dashboard, "dashboard"); content.add(inventory, "inventory"); content.add(remindersPanel, "reminders");
        content.add(historyPanel, "history"); content.add(detailsPanel, "details");
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
        buildInventory(); buildHistory();
    }

    JComponent buildSidebar() {
        JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(SIDEBAR);
        p.setPreferredSize(new Dimension(236, 0)); p.setBorder(new EmptyBorder(28, 16, 22, 16));
        JLabel logo = label("MedX", new Font(UI_FONT, Font.BOLD, 26), Color.WHITE);
        logo.setIcon(new Icon() {
            public int getIconWidth() { return 36; }
            public int getIconHeight() { return 36; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(ACCENT); g2.fillRoundRect(x, y, 36, 36, 12, 12);
                g2.setColor(Color.WHITE); g2.fillRoundRect(x + 15, y + 8, 6, 20, 3, 3); g2.fillRoundRect(x + 8, y + 15, 20, 6, 3, 3); g2.dispose();
            }
        });
        logo.setIconTextGap(12); logo.setBorder(new EmptyBorder(0, 8, 0, 0));
        JLabel tag = label("Expiration dates made easy", F_SMALL, new Color(0x8FD0B0)); tag.setBorder(new EmptyBorder(4, 10, 0, 0));
        p.add(left(logo)); p.add(left(tag)); p.add(Box.createVerticalStrut(32));
        String[][] items = {{"Dashboard", "dashboard"}, {"Inventory", "inventory"}, {"Add Supply", "add"}, {"Reminders", "reminders"}, {"History", "history"}};
        for (String[] it : items) {
            NavButton b = new NavButton(it[0]);
            b.addActionListener(e -> { if (it[1].equals("add")) { showCard("inventory"); addSupply(); } else showCard(it[1]); });
            nav.put(it[1], b); p.add(b); p.add(Box.createVerticalStrut(4));
        }
        p.add(Box.createVerticalGlue());
        JLabel who = label("Signed in as " + user, F_SMALL, new Color(0x7FA3C2)); who.setBorder(new EmptyBorder(0, 10, 10, 0)); p.add(left(who));
        NavButton fs = new NavButton("Full Screen  (F11)"); fs.addActionListener(e -> toggleFullScreen(this));
        getRootPane().putClientProperty("fsBtn", fs); p.add(fs); p.add(Box.createVerticalStrut(4));
        NavButton out = new NavButton("Sign Out"); out.addActionListener(e -> signOut()); p.add(out); p.add(Box.createVerticalStrut(4));
        NavButton exit = new NavButton("Exit"); exit.addActionListener(e -> exitApp()); p.add(exit);
        return p;
    }

    void showCard(String key) {
        cards.show(content, key);
        String hl = key.equals("details") ? "inventory" : key;
        nav.forEach((k, b) -> { b.active = k.equals(hl); b.repaint(); });
    }

    void refreshAll() {
        rebuildDashboard(); rebuildInventoryTable(); rebuildHistory(); rebuildReminders();
        if (detail != null && supplies.contains(detail)) rebuildDetails();
        content.revalidate(); content.repaint();
    }

    // ================= 1. Dashboard =================
    void rebuildDashboard() {
        page(dashboard);
        int exp = 0, soon = 0;
        for (Supply s : supplies) { String st = status(s); if (st.equals("Expired")) exp++; else if (st.equals("Expiring Soon")) soon++; }
        int hr = LocalTime.now().getHour();
        String greet = hr < 12 ? "Good morning" : hr < 18 ? "Good afternoon" : "Good evening";
        FancyButton add = new FancyButton("+  Add Supply", ACCENT); add.addActionListener(e -> { showCard("inventory"); addSupply(); });
        dashboard.add(header("Dashboard", greet + ", " + user + "  \u2022  " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")), add), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 22)); center.setOpaque(false); center.setBorder(new EmptyBorder(24, 0, 0, 0));
        JPanel stats = new JPanel(new GridLayout(1, 3, 18, 0)); stats.setOpaque(false);
        stats.add(statCard("Expired", exp, "Remove from shelves", RED, new Color(0xFF8A70), "Expired"));
        stats.add(statCard("Expiring Soon", soon, "Within " + notifyDays + " days", AMBER, new Color(0xFFCB5C), "Expiring Soon"));
        stats.add(statCard("Total Active", supplies.size() - exp, "Items ready to use", new Color(0x159A8F), new Color(0x3FD2B6), ""));
        center.add(stats, BorderLayout.NORTH);

        Round recent = new Round(new BorderLayout(0, 8), Color.WHITE, 20); recent.setBorder(new EmptyBorder(20, 26, 16, 26));
        recent.add(label("Recent Updates", F_H2, INK), BorderLayout.NORTH);
        JPanel rows = vbox();
        for (int i = 0; i < Math.min(6, history.size()); i++) {
            Log l = history.get(i);
            Supply s = supplies.stream().filter(x -> x.name.equals(l.name)).findFirst().orElse(null);
            JPanel row = new JPanel(new BorderLayout(12, 0)); row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(10, 0, 10, 0)));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            row.add(label("\u25CF", F_BODY, s == null ? GREY : statusColor(status(s))), BorderLayout.WEST);
            row.add(label("<html><b>" + esc(l.name) + "</b> <span style='color:#6B7C8F'>- " + l.action + " by " + esc(l.user) + "</span></html>", F_BODY, INK), BorderLayout.CENTER);
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0)); right.setOpaque(false);
            if (s != null) right.add(new Pill(status(s), statusColor(status(s))));
            right.add(label(ago(l.time), F_SMALL, MUTED)); row.add(right, BorderLayout.EAST);
            rows.add(row);
        }
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(rows, BorderLayout.NORTH);
        recent.add(wrap, BorderLayout.CENTER);
        center.add(recent, BorderLayout.CENTER);
        dashboard.add(center, BorderLayout.CENTER);
    }

    JComponent statCard(String title, int count, String hint, Color c1, Color c2, String filter) {
        Round card = new Round(new BorderLayout(), c1, c2, 22); card.setBorder(new EmptyBorder(20, 26, 22, 26));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPanel box = vbox();
        JLabel num = label("0", new Font(UI_FONT, Font.BOLD, 54), Color.WHITE);
        box.add(left(label(title, F_BOLD, new Color(255, 255, 255, 220)))); box.add(left(num)); box.add(left(label(hint + "  \u2192", F_SMALL, new Color(255, 255, 255, 210))));
        card.add(box, BorderLayout.NORTH);
        if (count > 0) { // count-up animation
            int[] step = {0};
            javax.swing.Timer t = new javax.swing.Timer(25, null);
            t.addActionListener(e -> { step[0]++; num.setText(String.valueOf(count * step[0] / 20)); if (step[0] >= 20) t.stop(); });
            t.start();
        }
        card.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { invSearch.setText(filter); showCard("inventory"); } });
        return card;
    }

    // ================= 2. Inventory =================
    void styleTable(JTable t) {
        t.setRowHeight(48); t.setShowGrid(false); t.setIntercellSpacing(new Dimension(0, 0)); t.setFont(F_BODY); t.setFillsViewportHeight(true);
        t.setSelectionBackground(new Color(0xE3F6F4)); t.setSelectionForeground(INK);
        JTableHeader h = t.getTableHeader(); h.setReorderingAllowed(false); h.setPreferredSize(new Dimension(0, 40));
        h.setDefaultRenderer((tbl, v, sel, foc, r, c) -> {
            JLabel l = new JLabel(String.valueOf(v)); l.setOpaque(true); l.setBackground(new Color(0xEEF3F8)); l.setForeground(MUTED); l.setFont(F_PILL);
            l.setBorder(new EmptyBorder(0, 14, 0, 8)); return l;
        });
        t.setDefaultRenderer(Object.class, new PadRenderer());
    }
    static class PadRenderer extends DefaultTableCellRenderer {
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, s, f, r, c);
            setBorder(new EmptyBorder(0, 14, 0, 8)); setForeground(INK); setFont(c == 1 ? F_BOLD : F_BODY);
            setBackground(s ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : ZEBRA)); return this;
        }
    }
    class StatusCell extends JPanel implements TableCellRenderer {
        final Pill pill = new Pill("", GREEN);
        StatusCell() { super(new FlowLayout(FlowLayout.LEFT, 14, 11)); add(pill); }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            String st = String.valueOf(v); pill.set(st, statusColor(st));
            setBackground(s ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : ZEBRA)); return this;
        }
    }
    class ActionsCell extends JPanel implements TableCellRenderer {
        ActionsCell() { super(new GridLayout(1, 3, 6, 0)); setBorder(new EmptyBorder(10, 10, 10, 10)); add(chip("View", BLUE)); add(chip("Edit", AMBER)); add(chip("Delete", RED)); }
        JLabel chip(String t, Color c) {
            JLabel l = new JLabel(t, SwingConstants.CENTER) {
                protected void paintComponent(Graphics g) { Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(c); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10); g2.dispose(); super.paintComponent(g); }
            };
            l.setForeground(Color.WHITE); l.setFont(F_PILL); return l;
        }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setBackground(s ? t.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : ZEBRA)); return this;
        }
    }

    void buildInventory() {
        page(inventory);
        FancyButton add = new FancyButton("+  Add Supply", ACCENT); add.addActionListener(e -> addSupply());
        inventory.add(header("Supply Inventory", "Search, view, edit or remove supplies", add), BorderLayout.NORTH);

        invSearch = new HintField("Search by name, category, batch or status\u2026");
        invSearch.getDocument().addDocumentListener(onChange(this::applyInvFilter));
        invModel = new DefaultTableModel(new String[]{"#", "Name", "Category", "Exp. Date", "Status", "Actions"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        invTable = new JTable(invModel); styleTable(invTable);
        invSorter = new TableRowSorter<>(invModel); invTable.setRowSorter(invSorter);
        invSorter.setSortable(0, false); invSorter.setSortable(5, false);
        invSorter.setComparator(3, (a, b) -> LocalDate.parse((String) a, DATE).compareTo(LocalDate.parse((String) b, DATE)));
        invTable.getColumnModel().getColumn(4).setCellRenderer(new StatusCell());
        invTable.getColumnModel().getColumn(5).setCellRenderer(new ActionsCell());
        int[] w = {50, 230, 170, 120, 160, 230};
        for (int i = 0; i < w.length; i++) invTable.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        MouseAdapter mouse = new MouseAdapter() {
            public void mouseMoved(MouseEvent e) {
                invTable.setCursor(Cursor.getPredefinedCursor(invTable.columnAtPoint(e.getPoint()) == 5 && invTable.rowAtPoint(e.getPoint()) >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            public void mouseClicked(MouseEvent e) {
                int row = invTable.rowAtPoint(e.getPoint()), col = invTable.columnAtPoint(e.getPoint());
                if (row < 0) return;
                Supply s = supplies.get(invTable.convertRowIndexToModel(row));
                if (col == 5) {
                    Rectangle r = invTable.getCellRect(row, col, false);
                    int part = Math.max(0, Math.min(2, (e.getX() - r.x - 10) * 3 / Math.max(1, r.width - 20)));
                    if (part == 0) viewSupply(s); else if (part == 1) editSupply(s); else deleteSupply(s);
                } else if (e.getClickCount() == 2) viewSupply(s);
            }
        };
        invTable.addMouseListener(mouse); invTable.addMouseMotionListener(mouse);

        JScrollPane sp = new JScrollPane(invTable); sp.setBorder(new LineBorder(LINE)); sp.getViewport().setBackground(Color.WHITE);
        Round card = new Round(new BorderLayout(0, 14), Color.WHITE, 20); card.setBorder(new EmptyBorder(18, 20, 20, 20));
        card.add(invSearch, BorderLayout.NORTH); card.add(sp, BorderLayout.CENTER);
        inventory.add(card, BorderLayout.CENTER);
    }

    void applyInvFilter() {
        String q = invSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { invSorter.setRowFilter(null); return; }
        invSorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                if (e.getIdentifier() >= supplies.size()) return false;
                Supply s = supplies.get(e.getIdentifier());
                return (s.name + " " + s.category + " " + s.batch + " " + s.location + " " + status(s)).toLowerCase().contains(q);
            }
        });
    }

    void rebuildInventoryTable() {
        invModel.setRowCount(0);
        int i = 1;
        for (Supply s : supplies) invModel.addRow(new Object[]{i++, s.name, s.category, s.expiry.format(DATE), status(s), ""});
    }

    // ================= 3/4. Add, edit, view, delete =================
    void addSupply() {
        Supply s = supplyForm(null);
        if (s != null) { supplies.add(s); log("Added", s.name); refreshAll(); toast("\"" + s.name + "\" added to inventory"); }
    }
    void editSupply(Supply s) {
        Supply u = supplyForm(s);
        if (u != null) { s.name = u.name; s.category = u.category; s.batch = u.batch; s.expiry = u.expiry; s.location = u.location; log("Updated", s.name); refreshAll(); toast("Changes saved"); }
    }
    void viewSupply(Supply s) { detail = s; rebuildDetails(); showCard("details"); }
    void deleteSupply(Supply s) {
        if (confirm("Delete Supply Record", "Are you sure you want to delete the record for \"" + s.name + "\"?", "Yes, Delete", RED)) {
            supplies.remove(s); if (detail == s) detail = null; log("Deleted", s.name); refreshAll(); toast("Record deleted");
        }
    }

    void rebuildDetails() {
        page(detailsPanel);
        Supply s = detail; String st = status(s); Color c = statusColor(st);
        detailsPanel.add(header("Supply Details", "Inventory  \u203A  " + s.name, null), BorderLayout.NORTH);
        Round card = new Round(new BorderLayout(0, 20), Color.WHITE, 22); card.setBorder(new EmptyBorder(26, 30, 26, 30));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0)); top.setOpaque(false);
        top.add(label(s.name, new Font(UI_FONT, Font.BOLD, 26), INK)); top.add(new Pill(st, c));
        card.add(top, BorderLayout.NORTH);

        JPanel kv = new JPanel(new GridBagLayout()); kv.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints(); g.anchor = GridBagConstraints.WEST; g.insets = new Insets(9, 0, 9, 44);
        String[][] rows = {{"Name", s.name}, {"Category", s.category}, {"Batch", s.batch}, {"Expiry", s.expiry.format(DATE)}, {"Status", null}, {"Location", s.location}};
        for (int i = 0; i < rows.length; i++) {
            g.gridx = 0; g.gridy = i; g.weightx = 0; kv.add(label(rows[i][0] + ":", F_BOLD, MUTED), g);
            g.gridx = 1; kv.add(rows[i][1] == null ? new Pill(st, c) : label(rows[i][1], new Font(UI_FONT, Font.PLAIN, 16), INK), g);
        }
        g.gridx = 2; g.gridy = 0; g.weightx = 1; kv.add(new JLabel(), g);
        JPanel mid = new JPanel(new BorderLayout()); mid.setOpaque(false); mid.add(kv, BorderLayout.NORTH); card.add(mid, BorderLayout.CENTER);

        JPanel bottom = vbox();
        Round banner = new Round(new FlowLayout(FlowLayout.LEFT, 18, 14), new Color(c.getRed(), c.getGreen(), c.getBlue(), 30), 16);
        banner.add(label(daysText(s) + (st.equals("Expired") ? "  -  please remove this item from the shelf." : st.equals("Expiring Soon") ? "  -  use or replace soon." : "  -  all good!"), F_BOLD, c.darker()));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT); banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0)); btns.setOpaque(false); btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        FancyButton edit = new FancyButton("Edit", ACCENT), back = new FancyButton("Back", GREY);
        edit.addActionListener(e -> editSupply(s)); back.addActionListener(e -> showCard("inventory"));
        btns.add(edit); btns.add(back);
        bottom.add(banner); bottom.add(Box.createVerticalStrut(16)); bottom.add(btns);
        card.add(bottom, BorderLayout.SOUTH);
        JPanel wrap = new JPanel(new BorderLayout()); wrap.setOpaque(false); wrap.add(card, BorderLayout.NORTH);
        detailsPanel.add(wrap, BorderLayout.CENTER);
    }

    // ================= 5. Reminders =================
    void rebuildReminders() {
        page(remindersPanel);
        remindersPanel.add(header("Expirations & Reminders", "Decide how early you want to be warned", null), BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(1, 2, 20, 0)); grid.setOpaque(false);

        Round prefs = new Round(new BorderLayout(), Color.WHITE, 22); prefs.setBorder(new EmptyBorder(24, 28, 24, 28));
        JPanel f = vbox();
        f.add(left(label("Alert preferences", F_H2, INK))); f.add(Box.createVerticalStrut(18));
        JPanel r1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); r1.setOpaque(false); r1.setAlignmentX(Component.LEFT_ALIGNMENT);
        JSpinner sp = new JSpinner(new SpinnerNumberModel(notifyDays, 1, 365, 1)); sp.setFont(F_BODY); sp.setPreferredSize(new Dimension(78, 36));
        r1.add(label("Notify", F_BODY, INK)); r1.add(sp); r1.add(label("days before expiration", F_BODY, INK));
        JCheckBox cp = new JCheckBox("Push notification", push), ce = new JCheckBox("Send email", email);
        for (JCheckBox cb : new JCheckBox[]{cp, ce}) { cb.setFont(F_BODY); cb.setOpaque(false); cb.setFocusPainted(false); cb.setForeground(INK); cb.setAlignmentX(Component.LEFT_ALIGNMENT); cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
        FancyButton save = new FancyButton("Save Settings", ACCENT); save.setAlignmentX(Component.LEFT_ALIGNMENT);
        save.addActionListener(e -> { notifyDays = (Integer) sp.getValue(); push = cp.isSelected(); email = ce.isSelected(); refreshAll(); toast("Alerts will fire " + notifyDays + " days before expiry"); });
        f.add(r1); f.add(Box.createVerticalStrut(14)); f.add(cp); f.add(Box.createVerticalStrut(6)); f.add(ce); f.add(Box.createVerticalStrut(24)); f.add(save);
        prefs.add(f, BorderLayout.NORTH);

        Round attn = new Round(new BorderLayout(0, 10), Color.WHITE, 22); attn.setBorder(new EmptyBorder(24, 28, 20, 28));
        attn.add(label("Needs attention", F_H2, INK), BorderLayout.NORTH);
        JPanel list = vbox();
        List<Supply> sorted = new ArrayList<>(supplies); sorted.sort((a, b) -> a.expiry.compareTo(b.expiry));
        for (Supply s : sorted) {
            String st = status(s); if (st.equals("Safe")) continue;
            JPanel row = new JPanel(new BorderLayout(10, 0)); row.setOpaque(false); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(9, 0, 9, 0)));
            row.add(label("<html><b>" + esc(s.name) + "</b><br><span style='color:#6B7C8F;font-size:10px'>" + daysText(s) + "</span></html>", F_BODY, INK), BorderLayout.CENTER);
            row.add(new Pill(st, statusColor(st)), BorderLayout.EAST); list.add(row);
        }
        if (list.getComponentCount() == 0) list.add(label("Nothing to worry about. All supplies are safe!", F_BODY, GREEN.darker()));
        JPanel lw = new JPanel(new BorderLayout()); lw.setOpaque(false); lw.add(list, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(lw); scroll.setBorder(null); scroll.setOpaque(false); scroll.getViewport().setOpaque(false);
        attn.add(scroll, BorderLayout.CENTER);

        grid.add(prefs); grid.add(attn);
        remindersPanel.add(grid, BorderLayout.CENTER);
    }

    // ================= 6. History =================
    void buildHistory() {
        page(historyPanel);
        historyPanel.add(header("Supply Activity History", "Every change, who made it and when", null), BorderLayout.NORTH);
        histSearch = new HintField("Search history\u2026");
        histSearch.getDocument().addDocumentListener(onChange(() -> {
            String q = histSearch.getText().trim();
            histSorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
        }));
        histModel = new DefaultTableModel(new String[]{"Date/Time", "User", "Action", "Supply Name"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        histTable = new JTable(histModel); styleTable(histTable);
        histSorter = new TableRowSorter<>(histModel); histTable.setRowSorter(histSorter);
        for (int i = 0; i < 4; i++) histSorter.setSortable(i, false);
        histTable.getColumnModel().getColumn(2).setCellRenderer(new PadRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component x = super.getTableCellRendererComponent(t, v, s, f, r, c); String a = String.valueOf(v);
                setForeground(a.equals("Added") ? GREEN.darker() : a.equals("Deleted") ? RED : AMBER.darker()); setFont(F_BOLD); return x;
            }
        });
        JScrollPane sp = new JScrollPane(histTable); sp.setBorder(new LineBorder(LINE)); sp.getViewport().setBackground(Color.WHITE);
        Round card = new Round(new BorderLayout(0, 14), Color.WHITE, 20); card.setBorder(new EmptyBorder(18, 20, 20, 20));
        card.add(histSearch, BorderLayout.NORTH); card.add(sp, BorderLayout.CENTER);
        historyPanel.add(card, BorderLayout.CENTER);
    }
    void rebuildHistory() {
        histModel.setRowCount(0);
        for (Log l : history) histModel.addRow(new Object[]{l.time.format(STAMP), l.user, l.action, l.name});
    }

    // ================= dialogs =================
    JDialog dialog() {
        JDialog d = new JDialog(this, true); d.setUndecorated(true);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        return d;
    }
    JPanel dialogBox(JDialog d, Color bar, JPanel body) {
        JPanel box = new JPanel(new BorderLayout()); box.setBackground(Color.WHITE); box.setBorder(new LineBorder(LINE));
        JPanel b = new JPanel(); b.setBackground(bar); b.setPreferredSize(new Dimension(0, 6));
        box.add(b, BorderLayout.NORTH); box.add(body, BorderLayout.CENTER); d.setContentPane(box); return box;
    }
    static JPanel field(String name, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 5)); p.setOpaque(false); p.add(label(name, F_PILL, MUTED), BorderLayout.NORTH); p.add(c, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT); p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 2)); return p;
    }

    /** Add / Edit form. Returns null if cancelled. */
    Supply supplyForm(Supply ex) {
        Supply[] out = new Supply[1];
        JDialog d = dialog();
        JPanel body = vbox(); body.setOpaque(false); body.setBorder(new EmptyBorder(22, 30, 22, 30));
        body.add(left(label(ex == null ? "Add Supply" : "Edit Supply", F_TITLE, INK)));
        body.add(left(label("Fill in the details below.", F_BODY, MUTED))); body.add(Box.createVerticalStrut(14));
        HintField name = new HintField("e.g. Amoxicillin 500mg"), batch = new HintField("e.g. B412"), date = new HintField("MM/DD/YYYY"), loc = new HintField("e.g. Aisle C, Shelf 2");
        JComboBox<String> cat = new JComboBox<>(); cat.addItem("Select category"); for (String c : CATEGORIES) cat.addItem(c);
        cat.setFont(F_BODY); cat.setPreferredSize(new Dimension(0, 40)); cat.setBackground(Color.WHITE);
        if (ex != null) { name.setText(ex.name); cat.setSelectedItem(ex.category); batch.setText(ex.batch); date.setText(ex.expiry.format(DATE)); loc.setText(ex.location); }
        JComponent[] fs = {field("Supply Name", name), field("Category", cat), field("Batch #", batch), field("Expiration Date", date), field("Aisle / Shelf", loc)};
        for (JComponent c : fs) { body.add(c); body.add(Box.createVerticalStrut(10)); }
        JLabel err = label(" ", F_SMALL, RED); body.add(left(err));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); btns.setOpaque(false); btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        FancyButton save = new FancyButton("Save", ACCENT), cancel = new FancyButton("Cancel", GREY);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String n = name.getText().trim(), b = batch.getText().trim(), l = loc.getText().trim();
            if (n.isEmpty()) { err.setText("Please enter a supply name."); name.requestFocus(); return; }
            if (cat.getSelectedIndex() == 0) { err.setText("Please choose a category."); return; }
            if (b.isEmpty()) { err.setText("Please enter the batch number."); batch.requestFocus(); return; }
            LocalDate exp;
            try { exp = LocalDate.parse(date.getText().trim(), DATE); } catch (DateTimeParseException x) { err.setText("Use a valid date in MM/DD/YYYY format."); date.requestFocus(); return; }
            if (l.isEmpty()) { err.setText("Please enter the aisle / shelf."); loc.requestFocus(); return; }
            out[0] = new Supply(n, (String) cat.getSelectedItem(), b, exp, l); d.dispose();
        });
        btns.add(cancel); btns.add(save); body.add(btns);
        dialogBox(d, ACCENT, body); d.getRootPane().setDefaultButton(save);
        d.pack(); d.setSize(Math.max(460, d.getWidth()), d.getHeight()); d.setLocationRelativeTo(this); d.setVisible(true);
        return out[0];
    }

    /** Confirmation dialog used for Delete and Exit. */
    boolean confirm(String title, String msg, String yes, Color yesColor) {
        boolean[] ok = {false};
        JDialog d = dialog();
        JPanel body = vbox(); body.setOpaque(false); body.setBorder(new EmptyBorder(24, 30, 22, 30));
        body.add(left(label(title, F_H2, INK))); body.add(Box.createVerticalStrut(10));
        body.add(left(label("<html><div style='width:290px'>" + esc(msg) + "</div></html>", F_BODY, MUTED))); body.add(Box.createVerticalStrut(22));
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); btns.setOpaque(false); btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        FancyButton y = new FancyButton(yes, yesColor), c = new FancyButton("Cancel", GREY);
        y.addActionListener(e -> { ok[0] = true; d.dispose(); }); c.addActionListener(e -> d.dispose());
        btns.add(c); btns.add(y); body.add(btns);
        dialogBox(d, yesColor, body); d.pack(); d.setLocationRelativeTo(this); d.setVisible(true);
        return ok[0];
    }

    // ================= 8. Exit + toast =================
    void exitApp() {
        if (confirm("Exit System", "Are you sure you want to safely exit the system?", "Confirm Exit", SIDEBAR)) { dispose(); System.exit(0); }
    }

    void toast(String msg) {
        JWindow w = new JWindow(this);
        JLabel l = label(msg, F_BOLD, Color.WHITE); l.setOpaque(true); l.setBackground(INK); l.setBorder(new EmptyBorder(12, 24, 12, 24));
        w.add(l); w.pack();
        Point p = getLocationOnScreen();
        w.setLocation(p.x + (getWidth() - w.getWidth()) / 2 + 118, p.y + getHeight() - w.getHeight() - 56);
        w.setVisible(true);
        javax.swing.Timer t = new javax.swing.Timer(2300, e -> w.dispose()); t.setRepeats(false); t.start();
    }

    // ================= Full screen =================
    /** Toggles true full screen (no title bar, covers the whole display). F11 toggles, Esc leaves. */
    static void toggleFullScreen(JFrame f) {
        boolean full = f.isUndecorated();
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        f.dispose();
        f.setUndecorated(!full);
        if (full) { f.setVisible(true); f.setExtendedState(JFrame.MAXIMIZED_BOTH); }
        else { f.setExtendedState(JFrame.NORMAL); f.setBounds(screen); f.setVisible(true); f.toFront(); }
        Object b = f.getRootPane().getClientProperty("fsBtn");
        if (b instanceof AbstractButton) ((AbstractButton) b).setText(f.isUndecorated() ? "Exit Full Screen" : "Full Screen  (F11)");
    }
    static void installFullScreenKeys(JFrame f) {
        JRootPane r = f.getRootPane();
        r.registerKeyboardAction(e -> toggleFullScreen(f), KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        r.registerKeyboardAction(e -> { if (f.isUndecorated()) toggleFullScreen(f); }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // ================= Sign out =================
    void signOut() {
        if (confirm("Sign Out", "Do you want to sign out, " + user + "?", "Sign Out", SIDEBAR)) { dispose(); new LoginFrame().setVisible(true); }
    }

    // ================= Login =================
    static Icon logoIcon(int s) {
        return new Icon() {
            public int getIconWidth() { return s; }
            public int getIconHeight() { return s; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(ACCENT); g2.fillRoundRect(x, y, s, s, s / 3, s / 3);
                g2.setColor(Color.WHITE); int t = s / 6, l = s * 5 / 9;
                g2.fillRoundRect(x + (s - t) / 2, y + (s - l) / 2, t, l, t / 2, t / 2);
                g2.fillRoundRect(x + (s - l) / 2, y + (s - t) / 2, l, t, t / 2, t / 2); g2.dispose();
            }
        };
    }
    static Icon tickIcon() {
        return new Icon() {
            public int getIconWidth() { return 28; }
            public int getIconHeight() { return 28; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(new Color(255, 255, 255, 40)); g2.fillOval(x, y, 28, 28);
                g2.setColor(Color.WHITE); g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{x + 8, x + 12, x + 20}, new int[]{y + 14, y + 18, y + 10}, 3); g2.dispose();
            }
        };
    }

    /** Password field with a placeholder, styled like HintField. */
    static class PassField extends JPasswordField {
        final String hint;
        PassField(String h) {
            hint = h; setFont(F_BODY); setForeground(INK); setCaretColor(ACCENT); setEchoChar('\u2022'); setBorder(HintField.border(LINE));
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { setBorder(HintField.border(ACCENT)); }
                public void focusLost(FocusEvent e) { setBorder(HintField.border(LINE)); }
            });
        }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getPassword().length == 0) {
                Graphics2D g2 = (Graphics2D) g.create(); aa(g2); g2.setColor(new Color(0xA0AEBD)); g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics(); g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent()); g2.dispose();
            }
        }
    }

    /** Sign-in window: validates credentials, shakes on failure, locks briefly after 3 bad attempts. */
    static class LoginFrame extends JFrame {
        // demo accounts: username -> {SHA-256 of password, display name}
        static final Map<String, String[]> ACCOUNTS = new LinkedHashMap<>();
        static {
            ACCOUNTS.put("drsantos", new String[]{sha("medx123"), "Dr. Santos"});
            ACCOUNTS.put("nurselee", new String[]{sha("medx123"), "Nurse Lee"});
            ACCOUNTS.put("admin", new String[]{sha("admin123"), "Administrator"});
        }
        static String sha(String s) {
            try {
                StringBuilder sb = new StringBuilder();
                for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8))) sb.append(String.format("%02x", b));
                return sb.toString();
            } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        }

        final HintField userField = new HintField("Enter your username");
        final PassField passField = new PassField("Enter your password");
        final JLabel error = label(" ", F_SMALL, RED);
        final FancyButton signIn = new FancyButton("Sign In", ACCENT);
        int fails = 0;

        LoginFrame() {
            super("MedX - Sign In");
            setIconImage(appIcon(64));
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            JPanel root = new JPanel(new GridLayout(1, 2));
            root.add(brandPanel()); root.add(formPanel());
            setContentPane(root);
            setSize(920, 580); setMinimumSize(new Dimension(820, 540)); setLocationRelativeTo(null); installFullScreenKeys(this);
            getRootPane().setDefaultButton(signIn);
            addWindowListener(new WindowAdapter() { public void windowOpened(WindowEvent e) { userField.requestFocusInWindow(); } });
        }

        JPanel brandPanel() {
            JPanel p = new JPanel() {
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create(); aa(g2);
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x0B3330), getWidth(), getHeight(), new Color(0x1E8A55))); g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.setColor(new Color(255, 255, 255, 16)); g2.fillOval(getWidth() - 190, -100, 320, 320); g2.fillOval(-90, getHeight() - 170, 280, 280);
                    g2.setColor(new Color(34, 177, 76, 70)); g2.fillOval(getWidth() - 120, getHeight() - 140, 190, 190); g2.dispose();
                }
            };
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBorder(new EmptyBorder(60, 52, 40, 40));
            JLabel logo = label("MedX", new Font(UI_FONT, Font.BOLD, 42), Color.WHITE); logo.setIcon(logoIcon(52)); logo.setIconTextGap(14);
            p.add(left(logo)); p.add(Box.createVerticalStrut(10));
            p.add(left(label("Expiration dates made easy.", new Font(UI_FONT, Font.PLAIN, 17), new Color(0xCDEBDD)))); p.add(Box.createVerticalStrut(46));
            String[][] feats = {{"Record", "Log every medical supply in seconds."}, {"Monitor", "Color-coded status shows what needs attention."}, {"Remind", "Get alerts before items expire."}};
            for (String[] f : feats) {
                JLabel l = label("<html><b style='font-size:14px'>" + f[0] + "</b><br><span style='color:#BFE3D0'>" + f[1] + "</span></html>", F_BODY, Color.WHITE);
                l.setIcon(tickIcon()); l.setIconTextGap(14); p.add(left(l)); p.add(Box.createVerticalStrut(20));
            }
            p.add(Box.createVerticalGlue()); p.add(left(label("Team Control Alt Delete", F_SMALL, new Color(0xA9D5C2))));
            return p;
        }

        JPanel formPanel() {
            JPanel p = new JPanel(new GridBagLayout()); p.setBackground(Color.WHITE);
            JPanel box = new JPanel() { public Dimension getPreferredSize() { return new Dimension(340, super.getPreferredSize().height); } };
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS)); box.setOpaque(false);
            box.add(left(label("Welcome back", F_TITLE, INK)));
            box.add(left(label("Sign in to manage your medical supplies.", F_BODY, MUTED))); box.add(Box.createVerticalStrut(28));
            box.add(field("Username", userField)); box.add(Box.createVerticalStrut(14));
            box.add(field("Password", passField)); box.add(Box.createVerticalStrut(8));

            JCheckBox show = new JCheckBox("Show password"); show.setFont(F_SMALL); show.setOpaque(false); show.setFocusPainted(false); show.setForeground(MUTED);
            show.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            show.addActionListener(e -> passField.setEchoChar(show.isSelected() ? (char) 0 : '\u2022'));
            JLabel forgot = label("Forgot password?", F_SMALL, ACCENT.darker()); forgot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            forgot.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Please contact your system administrator to reset your password.", "Forgot password", JOptionPane.INFORMATION_MESSAGE);
                }
            });
            JPanel row = new JPanel(new BorderLayout()); row.setOpaque(false); row.setAlignmentX(Component.LEFT_ALIGNMENT); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            row.add(show, BorderLayout.WEST); row.add(forgot, BorderLayout.EAST); box.add(row);
            box.add(Box.createVerticalStrut(12)); box.add(left(error)); box.add(Box.createVerticalStrut(10));

            signIn.setAlignmentX(Component.LEFT_ALIGNMENT); signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46)); signIn.addActionListener(e -> attempt());
            box.add(signIn); box.add(Box.createVerticalStrut(24));
            box.add(left(label("<html>Demo: <b>drsantos</b> or <b>nurselee</b> / <b>medx123</b></html>", F_SMALL, MUTED)));
            p.add(box); return p;
        }

        void attempt() {
            String u = userField.getText().trim().toLowerCase(), pw = new String(passField.getPassword());
            if (u.isEmpty() || pw.isEmpty()) { fail("Please enter your username and password."); return; }
            String[] acc = ACCOUNTS.get(u);
            if (acc != null && acc[0].equals(sha(pw))) { dispose(); new SupplyTracker(acc[1]).setVisible(true); return; }
            fails++;
            if (fails >= 3) lock(10);
            else fail("Incorrect username or password. " + (3 - fails) + (3 - fails == 1 ? " attempt" : " attempts") + " left.");
        }

        void fail(String msg) { error.setText(msg); passField.setText(""); shake(); passField.requestFocusInWindow(); }

        void shake() {
            Point o = getLocation(); int[] dx = {-12, 12, -9, 9, -5, 5, 0}; int[] i = {0};
            javax.swing.Timer t = new javax.swing.Timer(30, null);
            t.addActionListener(e -> { setLocation(o.x + dx[i[0]], o.y); if (++i[0] >= dx.length) t.stop(); });
            t.start();
        }

        void lock(int secs) {
            userField.setEnabled(false); passField.setEnabled(false); signIn.setEnabled(false); passField.setText(""); shake();
            int[] left = {secs};
            error.setText("Too many attempts. Try again in " + left[0] + "s.");
            javax.swing.Timer t = new javax.swing.Timer(1000, null);
            t.addActionListener(e -> {
                if (--left[0] <= 0) {
                    t.stop(); fails = 0; error.setText(" ");
                    userField.setEnabled(true); passField.setEnabled(true); signIn.setEnabled(true); passField.requestFocusInWindow();
                } else error.setText("Too many attempts. Try again in " + left[0] + "s.");
            });
            t.start();
        }
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}