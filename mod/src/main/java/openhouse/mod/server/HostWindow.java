package openhouse.mod.server;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.server.MinecraftServer;
import openhouse.mod.OpenHost;
import net.minecraft.server.entity.player.PlayerServer;

public final class HostWindow {

    static Color accentFill() { return Season.NOW != null ? new Color(Season.NOW.accent) : new Color(0xF2A541); }
    static Color accent() { Season s = Season.NOW; return s != null ? new Color(Laf.dark ? s.accent : s.deep) : Laf.dark ? new Color(0xF2A541) : new Color(0xC2610C); }
    static Color ok() { return Laf.dark ? new Color(0x4ADE80) : new Color(0x15803D); }
    static Color warn() { return Laf.dark ? new Color(0xFBBF24) : new Color(0xB45309); }
    static Color bad() { return Laf.dark ? new Color(0xF87171) : new Color(0xB91C1C); }
    static Color info() { return Laf.dark ? new Color(0x60A5FA) : new Color(0x1D4ED8); }
    static Color consoleBg() { return box(); }
    static Color consoleFg() { return Laf.dark ? new Color(0xD9D4CC) : new Color(0x2A2620); }
    static Color dim() { return Laf.dark ? new Color(0x8C857C) : new Color(0x776D60); }

    static Color bg() { Season s = Season.NOW; return Laf.dark ? new Color(s != null ? s.bg : 0x0E0D0C) : new Color(0xF4EEE3); }
    static Color box() { Season s = Season.NOW; return Laf.dark ? new Color(s != null ? s.box : 0x151311) : new Color(0xFFFCF6); }
    static Color edge() { Season s = Season.NOW; return Laf.dark ? new Color(s != null ? s.edge : 0x2B2621) : new Color(0xDCCFBB); }
    static Color rim() { Season s = Season.NOW; return s != null ? (Laf.dark ? new Color(s.rim) : mix(new Color(s.ring), new Color(0xF4EEE3), 0.45f)) : Laf.dark ? new Color(0x3A3027) : new Color(0xCDBDA3); }
    static Color text() { return Laf.dark ? new Color(0xE6E1DA) : new Color(0x2A2620); }
    static Color ring() { Season s = Season.NOW; return s != null ? (Laf.dark ? new Color(s.ring) : mix(new Color(s.ring), new Color(0xF4EEE3), 0.7f)) : Laf.dark ? new Color(0x4D4033) : new Color(0xBFAE93); }

    static Color hoverTint() { return Laf.dark ? mix(accentFill(), box(), 0.13f) : mix(accentFill(), Color.WHITE, 0.22f); }
    static String hex(Color c) { return String.format(Locale.ROOT, "#%06X", c.getRGB() & 0xFFFFFF); }

    static volatile HostWindow current;
    public static final AtomicLong TICKS = new AtomicLong();
    static final long STARTED = System.currentTimeMillis();

    final JFrame frame = new JFrame("OpenHost");
    final ConcurrentLinkedQueue<Line> incoming = new ConcurrentLinkedQueue<>();
    final List<Line> lines = new ArrayList<>();
    final JTextPane console = new JTextPane();
    final JTextField filter = new FilterField();
    final GhostField input = new GhostField();
    final JButton run_btn = new JButton("Run");
    final JLabel hint = new JLabel(" ");
    final JLabel status = new JLabel();
    final JLabel code = new CodeLabel("-----");
    final JLabel codeNote = new JLabel(" ");

    final JLabel pwState = new JLabel(" ");
    final JCheckBox whitelistBox = new JCheckBox("Only players on the whitelist", ServerRoom.get().whitelist);

    final JCheckBox publicBox = new JCheckBox("", ServerRoom.get().pub);

    final JCheckBox locatorBox = new JCheckBox("Show friends through walls", true);

    long boxes_touched;
    final Chip chipPlayers = new Chip(), chipTps = new Chip(), chipMem = new Chip(), chipUp = new Chip();
    final DefaultListModel<PlayerRow> players = new DefaultListModel<>();
    final JList<PlayerRow> playerList = new JList<>(players);
    final JTabbedPane side = new PxTabs(), left = new PxTabs();
    final JPanel playerCards = new JPanel(new java.awt.CardLayout());
    final List<String> history = new ArrayList<>();
    int historyAt = -1;
    boolean follow = true;

    final java.util.ArrayDeque<long[]> tickSamples = new java.util.ArrayDeque<>();
    boolean wasUp;
    long firstTickAt;
    final Suggest suggest = new Suggest();

    static final class Line {

        final long time; final String level; final String text;
        Line(long time, String level, String text) { this.time = time; this.level = level; this.text = text; }
    }

    public static void open() {
        SwingUtilities.invokeLater(() -> {
            if (current != null) { current.frame.toFront(); return; }
            Laf.apply();
            HostWindow w = new HostWindow();
            current = w;
            w.build();
        });
    }

    public static void close() {
        SwingUtilities.invokeLater(() -> {
            HostWindow w = current;
            current = null;
            if (w != null) w.frame.dispose();

            Laf.plain();
        });
    }

    static synchronized void installFeed() { LogFeed.install(); }

    void build() {
        installFeed();
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { askToStop(); }
        });
        Image icon = icon();
        if (icon != null) {
            frame.setIconImages(icons(icon));

            try { if (java.awt.Taskbar.isTaskbarSupported() && java.awt.Taskbar.getTaskbar().isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) java.awt.Taskbar.getTaskbar().setIconImage(icons(icon).get(3)); } catch (Throwable ignored) { }
        }

        try {
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.APP_QUIT_HANDLER))
                java.awt.Desktop.getDesktop().setQuitHandler((e, r) -> { r.cancelQuit(); SwingUtilities.invokeLater(this::askToStop); });
        } catch (Throwable ignored) { }
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.add(header(icon), BorderLayout.NORTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, consolePanel(), sidebar()) {

            @Override protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                if (!(getUI() instanceof javax.swing.plaf.basic.BasicSplitPaneUI)) return;
                Rectangle d = ((javax.swing.plaf.basic.BasicSplitPaneUI) getUI()).getDivider().getBounds();
                g.setColor(dim());
                int x = d.x + (d.width - UNIT) / 2, y0 = d.y + (d.height - 5 * UNIT * 2 + UNIT) / 2;
                for (int i = 0; i < 5; i++) g.fillRect(x, y0 + i * UNIT * 2, UNIT, UNIT);
            }
        };
        split.setResizeWeight(1.0);
        split.setBorder(BorderFactory.createEmptyBorder(6, 16, 0, 16));
        split.setDividerSize(14);
        root.add(split, BorderLayout.CENTER);
        root.add(inputPanel(), BorderLayout.SOUTH);
        frame.setContentPane(pixelFrame(root));
        frame.setSize(1100, 680);
        frame.setMinimumSize(new Dimension(760, 460));
        frame.setLocationRelativeTo(null);

        if (Boolean.getBoolean("openhouse.openhost.minimized")) frame.setExtendedState(java.awt.Frame.ICONIFIED);
        frame.setVisible(true);
        SwingUtilities.invokeLater(() -> split.setDividerLocation(frame.getWidth() - 360));
        input.requestFocusInWindow();
        new Timer(100, e -> drainLog()).start();
        new Timer(1000, e -> refresh()).start();
        Unstick.start(frame);
        refresh();

        String demo = System.getProperty("openhouse.openhost.demo");
        if (demo != null) SwingUtilities.invokeLater(() -> { input.setText(demo); input.setCaretPosition(demo.length()); });

        String tab = System.getProperty("openhouse.openhost.tab");
        if (tab != null) SwingUtilities.invokeLater(() -> {
            String[] t = tab.split(":");
            for (JTabbedPane tp : new JTabbedPane[] { left, side }) for (int i = 0; i < tp.getTabCount(); i++) {
                if (!tp.getTitleAt(i).regionMatches(true, 0, t[0], 0, t[0].length())) continue;
                tp.setSelectedIndex(i);
                java.awt.Component c = tp.getComponentAt(i);
                if (t.length > 1 && c instanceof JScrollPane) ((JScrollPane) c).getVerticalScrollBar().setValue(Integer.parseInt(t[1]));
            }
        });
    }

    static List<Image> icons(Image small) {
        List<Image> l = new ArrayList<>();
        int w = small.getWidth(null), h = small.getHeight(null);
        for (int k = 1; k <= 4; k++) {
            java.awt.image.BufferedImage b = new java.awt.image.BufferedImage(w * k, h * k, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = b.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(small, 0, 0, w * k, h * k, null);
            g.dispose();
            l.add(b);
        }

        if (w == 33) {
            Season s = Season.NOW;
            if (s == null || s.key.equals("custom")) {
                try (java.io.InputStream in = HostWindow.class.getResourceAsStream("/assets/openhouse/gui/roomcode16.png")) {
                    if (in != null) l.add(javax.imageio.ImageIO.read(in));
                } catch (Exception ignored) { }
            }
        }
        return l;
    }

    static Image icon() {
        Season s = Season.NOW;
        String path = s == null || s.key.equals("custom") ? "/assets/openhouse/gui/roomcode.png" : "/assets/openhouse/gui/roomcode_" + s.key + ".png";
        try (java.io.InputStream in = HostWindow.class.getResourceAsStream(path)) {
            return in == null ? null : javax.imageio.ImageIO.read(in);
        } catch (Exception e) {
            return null;
        }
    }

    JComponent header(Image icon) {

        JPanel h = new JPanel(new BorderLayout(24, 0)) {
            @Override protected void paintComponent(Graphics g) {

                g.setColor(rim());
                g.fillRect(16, getHeight() - 2, getWidth() - 32, 2);
            }
        };
        h.setOpaque(false);
        h.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        header_comp = h;

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        if (icon != null) {
            left.add(logo(icon));
            left.add(Box.createHorizontalStrut(16));
        }
        JPanel codeBox = new JPanel();
        codeBox.setOpaque(false);
        codeBox.setLayout(new BoxLayout(codeBox, BoxLayout.Y_AXIS));
        JLabel cap = caps("Room code", 10);
        cap.setForeground(dim());
        code.setFont(Laf.text(Font.BOLD, 30));
        code.setForeground(accent());
        codeNote.setFont(Laf.ui(Font.PLAIN, 11));
        codeNote.setForeground(dim());

        JPanel over = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(code.getPreferredSize().width, super.getPreferredSize().height); }
            @Override public Dimension getPreferredSize() { return getMaximumSize(); }
        };
        over.setOpaque(false);
        over.setAlignmentX(0);
        over.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        over.add(cap);
        codeBox.add(over);

        CopyIcon copy = new CopyIcon();
        copy.addActionListener(e -> {
            String c = ServerRoom.get().liveCode;
            if (c == null) return;
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(c), null);
            copy.copied_until = System.currentTimeMillis() + 1400;
            copy.repaint();
            Timer t = new Timer(1450, x -> copy.repaint());
            t.setRepeats(false);
            t.start();
        });
        JPanel codeRow = new JPanel();
        codeRow.setOpaque(false);
        codeRow.setLayout(new BoxLayout(codeRow, BoxLayout.X_AXIS));
        codeRow.setAlignmentX(0);
        code.setAlignmentY(0.5f);
        copy.setAlignmentY(0.5f);
        codeRow.add(code);

        hand(code);
        code.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (SwingUtilities.isLeftMouseButton(e)) copy.doClick(); }
            @Override public void mouseEntered(MouseEvent e) { ((CodeLabel) code).hot = true; code.repaint(); Unstick.lit(code); }
            @Override public void mouseExited(MouseEvent e) { ((CodeLabel) code).hot = false; code.repaint(); }
        });
        codeRow.add(Box.createHorizontalStrut(10));
        codeRow.add(copy);
        codeBox.add(codeRow);
        JButton change = link("CHANGE", 0xA78BFA, 0x6D28D9);
        change.setCursor(null);
        change.addActionListener(e -> changeCode());

        JPanel under = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(code.getPreferredSize().width, super.getPreferredSize().height); }
            @Override public Dimension getPreferredSize() { return getMaximumSize(); }
        };
        under.setOpaque(false);
        under.setAlignmentX(0);
        under.add(change);
        codeBox.add(under);
        codeBox.add(codeNote);
        left.add(codeBox);
        h.add(left, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        top.setOpaque(false);
        JLabel sub = new JLabel("OpenHouse " + openhouse.Version.VERSION + "  ·  Better than Adventure");
        sub.setForeground(dim());
        sub.setFont(Laf.ui(Font.PLAIN, 11));
        status.setFont(Laf.ui(Font.BOLD, 11));
        top.add(sub);
        top.add(Box.createHorizontalStrut(14));
        top.add(status);
        top.setAlignmentX(1f);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chips.setOpaque(false);
        Chip[] all = { chipPlayers, chipTps, chipMem, chipUp };
        for (int i = 0; i < all.length; i++) {
            if (i > 0) chips.add(Box.createHorizontalStrut(8));
            chips.add(all[i]);
        }
        chips.setAlignmentX(1f);
        right.add(Box.createVerticalGlue());
        right.add(top);
        right.add(Box.createVerticalStrut(8));
        right.add(chips);
        right.add(Box.createVerticalGlue());
        h.add(right, BorderLayout.EAST);
        return h;
    }

    static final int UNIT = 2;

    static final Image[] LOGO = new Image[1];

    static JComponent logo(Image img) {
        LOGO[0] = img;
        int w = img.getWidth(null) * UNIT, h = img.getHeight(null) * UNIT;
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.drawImage(LOGO[0], 0, (getHeight() - h) / 2, w, h, null);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(w, h));
        c.setMinimumSize(new Dimension(w, h));
        c.setMaximumSize(new Dimension(w, h));
        return c;
    }

    static final boolean OWN_FRAME = own_frame();

    static boolean own_frame() {
        String f = System.getProperty("openhouse.openhost.frame", HostUi.read("openhost-frame", ""));
        if (f.equals("own")) return true;
        if (f.equals("os")) return false;
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).matches(".*(linux|bsd|sunos|nix).*")) return true;
        String t = System.getenv("XDG_SESSION_TYPE");
        boolean wayland = t != null ? !t.equalsIgnoreCase("x11") : System.getenv("WAYLAND_DISPLAY") != null;
        String de = String.valueOf(System.getenv("XDG_CURRENT_DESKTOP")).toUpperCase(Locale.ROOT);
        return !wayland || de.contains("GNOME") || de.contains("KDE");
    }
    static final int RING = 2 * UNIT, NOTCH = 3 * UNIT, GRAB = 3 * UNIT;

    Rectangle normal_bounds;
    Runnable title_refresh = () -> { };
    boolean maxed;

    static java.awt.geom.Area notch(int x, int y, int w, int h, int n) {
        java.awt.geom.Area a = new java.awt.geom.Area(new Rectangle(x, y, w, h));
        for (int[] c : new int[][] { { x, y }, { x + w - n, y }, { x, y + h - n }, { x + w - n, y + h - n } })
            a.subtract(new java.awt.geom.Area(new Rectangle(c[0], c[1], n, n)));
        return a;
    }

    static int frame_w = -1, frame_h = -1;
    static java.awt.geom.Area frame_ring, frame_in;

    static void paint_frame(Graphics2D g, int w, int h) {

        if (w != frame_w || h != frame_h) {
            frame_in = notch(RING, RING, w - 2 * RING, h - 2 * RING, NOTCH);
            frame_ring = notch(0, 0, w, h, NOTCH);
            frame_ring.subtract(frame_in);
            frame_w = w;
            frame_h = h;
        }
        java.awt.geom.Area ring = frame_ring, in = frame_in;
        g.setColor(ring());
        g.fill(ring);
        g.setColor(bg());
        g.fill(in);
    }

    JComponent pixelFrame(JComponent inside) {
        JPanel outer = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                int w = getWidth(), h = getHeight();
                Graphics2D g2 = (Graphics2D) g;
                if (maxed || !OWN_FRAME) { g2.setColor(bg()); g2.fillRect(0, 0, w, h); }
                if (!maxed) paint_frame(g2, w, h);

                if (Season.NOW != null) paint_season(g2, this, System.currentTimeMillis() - STARTED);
            }
        };
        outer.setBorder(BorderFactory.createEmptyBorder(GRAB, GRAB, GRAB, GRAB));

        new Timer(70, e -> {

            long now = System.currentTimeMillis();
            if (now - look_checked > 60_000) {
                look_checked = now;
                Season fresh = Season.pick();
                String a = fresh == null ? "" : fresh.key, b = Season.NOW == null ? "" : Season.NOW.key;
                if (!a.equals(b) && HostUi.read("openhost-look", "auto").trim().equalsIgnoreCase("auto")) set_look("auto");
            }
            if (Season.NOW == null || moving) return;
            Rectangle hb = rel(outer, header_comp);
            outer.repaint(0, 0, outer.getWidth(), hb == null ? 140 : hb.y + hb.height);
        }).start();
        if (OWN_FRAME) {
            frame.setUndecorated(true);
            outer.add(titleBar(), BorderLayout.NORTH);

            if (header_comp != null) { header_comp.addMouseListener(win_drag); header_comp.addMouseMotionListener(win_drag); }
            frame.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) { shape(); }
            });
            resizer(outer);
        }
        outer.add(inside, BorderLayout.CENTER);
        return outer;
    }

    void shape() {
        try {
            if (!GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                    .isWindowTranslucencySupported(java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT)) return;
            frame.setShape(maxed ? null : notch(0, 0, frame.getWidth(), frame.getHeight(), NOTCH));
        } catch (Throwable ignored) { }
    }

    JComponent titleBar() {
        JPanel t = new JPanel(new BorderLayout());
        t.setOpaque(false);
        t.setPreferredSize(new Dimension(10, 30));
        JLabel title = caps(frame.getTitle(), 11);
        title.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));

        title_refresh = () -> {
            String[] t2 = frame.getTitle().toUpperCase(Locale.ROOT).split(" · ", 2);
            Color a = accent(), dk = new Color((int) (a.getRed() * 0.82), (int) (a.getGreen() * 0.82), (int) (a.getBlue() * 0.82));

            String nm = t2[0], open = nm.startsWith("OPEN") ? "<span style='color:" + (Laf.dark ? "#FFFFFF" : "#3A3A3A") + "'>OPEN</span>" : "";
            title.setText("<html>" + open + "<span style='color:" + hex(dk) + "'>" + nm.substring(open.isEmpty() ? 0 : 4) + "</span>"
                    + (t2.length > 1 ? " <span style='color:" + hex(dim()) + "'>·</span> <span style='color:" + hex(a) + "'>" + t2[1] + "</span>" : "") + "</html>");
        };
        title_refresh.run();
        frame.addPropertyChangeListener("title", e -> title_refresh.run());
        t.add(title, BorderLayout.CENTER);
        title_lbl = title;
        JPanel btns = new JPanel(new GridLayout(1, 3, 0, 0));
        btns.setOpaque(false);
        btns.add(glyph(new String[] { ".....", ".....", "#####", ".....", "....." }, false, () -> frame.setExtendedState(java.awt.Frame.ICONIFIED)));
        btns.add(glyph(new String[] { "#####", "#####", "#...#", "#...#", "#####" }, false, this::toggleMax));
        btns.add(glyph(new String[] { "#...#", ".#.#.", "..#..", ".#.#.", "#...#" }, true, this::askToStop));
        btns.setBorder(BorderFactory.createEmptyBorder(UNIT * 2, 0, 0, UNIT));
        t.add(btns, BorderLayout.EAST);
        title_btns = btns;
        MouseAdapter drag = new MouseAdapter() {
            Point grab;
            @Override public void mousePressed(MouseEvent e) {
                grab = maxed || corner_drag != null ? null : e.getLocationOnScreen();
                if (grab != null) { grab.translate(-frame.getX(), -frame.getY()); moving = true; }
            }
            @Override public void mouseReleased(MouseEvent e) { moving = false; }
            @Override public void mouseDragged(MouseEvent e) { if (grab != null) frame.setLocation(e.getXOnScreen() - grab.x, e.getYOnScreen() - grab.y); }
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) toggleMax(); }
        };
        t.addMouseListener(drag);
        t.addMouseMotionListener(drag);
        title.addMouseListener(drag);
        title.addMouseMotionListener(drag);
        win_drag = drag;
        return t;
    }

    static JButton glyph(String[] pic, boolean close, Runnable r) {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(getModel().isRollover() ? (close ? bad() : accent()) : dim());
                int n = pic.length, x0 = (getWidth() - n * UNIT) / 2, y0 = (getHeight() - n * UNIT) / 2;
                for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
            }
        };
        b.setPreferredSize(new Dimension(38, 28));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setFocusable(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.addActionListener(e -> r.run());
        return b;
    }

    void toggleMax() {
        if (maxed) {
            maxed = false;
            if (normal_bounds != null) frame.setBounds(normal_bounds);
        } else {
            normal_bounds = frame.getBounds();
            java.awt.GraphicsConfiguration gc = frame.getGraphicsConfiguration();
            Rectangle b = gc.getBounds();
            java.awt.Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            maxed = true;
            frame.setBounds(b.x + in.left, b.y + in.top, b.width - in.left - in.right, b.height - in.top - in.bottom);
        }
        shape();
        frame.getContentPane().repaint();
    }

    static final int CORNER = 14;
    int[] corner_drag;
    Point corner_start;
    Rectangle corner_was;
    Component corner_cursor_on;
    java.awt.Cursor corner_cursor_was;

    void cornerGrips() {
        Toolkit.getDefaultToolkit().addAWTEventListener(ev -> {
            if (!(ev instanceof MouseEvent) || maxed || !frame.isShowing()) return;
            MouseEvent e = (MouseEvent) ev;
            Component src = e.getComponent();
            if (src == null || (src != frame && SwingUtilities.getWindowAncestor(src) != frame)) return;
            Point p = SwingUtilities.convertPoint(src, e.getPoint(), frame);
            int w = frame.getWidth(), h = frame.getHeight();
            int cx = p.x < CORNER ? -1 : p.x >= w - CORNER ? 1 : 0, cy = p.y < CORNER ? -1 : p.y >= h - CORNER ? 1 : 0;
            boolean in = cx != 0 && cy != 0;
            switch (e.getID()) {
                case MouseEvent.MOUSE_MOVED:
                    if (in) {
                        if (corner_cursor_on != src) {
                            if (corner_cursor_on != null) corner_cursor_on.setCursor(corner_cursor_was);
                            corner_cursor_on = src;
                            corner_cursor_was = src.isCursorSet() ? src.getCursor() : null;
                        }
                        java.awt.Cursor want = java.awt.Cursor.getPredefinedCursor(cx < 0 ? (cy < 0 ? java.awt.Cursor.NW_RESIZE_CURSOR : java.awt.Cursor.SW_RESIZE_CURSOR)
                                : (cy < 0 ? java.awt.Cursor.NE_RESIZE_CURSOR : java.awt.Cursor.SE_RESIZE_CURSOR));

                        if (!src.isCursorSet() || src.getCursor() != want) src.setCursor(want);
                    } else if (corner_cursor_on != null) {
                        corner_cursor_on.setCursor(corner_cursor_was);
                        corner_cursor_on = null;
                    }
                    break;
                case MouseEvent.MOUSE_PRESSED:
                    if (in && SwingUtilities.isLeftMouseButton(e)) {
                        corner_drag = new int[] { cx, cy };
                        corner_start = e.getLocationOnScreen();
                        corner_was = frame.getBounds();
                        moving = true;
                        e.consume();
                    }
                    break;
                case MouseEvent.MOUSE_DRAGGED:
                    if (corner_drag != null) {
                        Dimension min = frame.getMinimumSize();
                        int mx = e.getXOnScreen() - corner_start.x, my = e.getYOnScreen() - corner_start.y;
                        Rectangle r = new Rectangle(corner_was);
                        if (corner_drag[0] > 0) r.width = Math.max(min.width, corner_was.width + mx);
                        else { r.width = Math.max(min.width, corner_was.width - mx); r.x = corner_was.x + corner_was.width - r.width; }
                        if (corner_drag[1] > 0) r.height = Math.max(min.height, corner_was.height + my);
                        else { r.height = Math.max(min.height, corner_was.height - my); r.y = corner_was.y + corner_was.height - r.height; }
                        frame.setBounds(r);
                        frame.validate();
                        e.consume();
                    }
                    break;
                case MouseEvent.MOUSE_RELEASED:
                    if (corner_drag != null) { corner_drag = null; moving = false; e.consume(); }
                    break;
            }
        }, java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }

    void resizer(JComponent outer) {
        cornerGrips();
        MouseAdapter m = new MouseAdapter() {
            int dx, dy;
            Point start;
            Rectangle was;
            void edges(Point p) {
                dx = p.x < GRAB ? -1 : p.x >= outer.getWidth() - GRAB ? 1 : 0;
                dy = p.y < GRAB ? -1 : p.y >= outer.getHeight() - GRAB ? 1 : 0;
            }
            @Override public void mouseMoved(MouseEvent e) {

                if (corner_cursor_on != null) return;
                edges(e.getPoint());
                int c = maxed ? java.awt.Cursor.DEFAULT_CURSOR
                        : dx < 0 ? (dy < 0 ? java.awt.Cursor.NW_RESIZE_CURSOR : dy > 0 ? java.awt.Cursor.SW_RESIZE_CURSOR : java.awt.Cursor.W_RESIZE_CURSOR)
                        : dx > 0 ? (dy < 0 ? java.awt.Cursor.NE_RESIZE_CURSOR : dy > 0 ? java.awt.Cursor.SE_RESIZE_CURSOR : java.awt.Cursor.E_RESIZE_CURSOR)
                        : dy < 0 ? java.awt.Cursor.N_RESIZE_CURSOR : dy > 0 ? java.awt.Cursor.S_RESIZE_CURSOR : java.awt.Cursor.DEFAULT_CURSOR;
                if (!outer.isCursorSet() || outer.getCursor().getType() != c) outer.setCursor(java.awt.Cursor.getPredefinedCursor(c));
            }
            @Override public void mouseExited(MouseEvent e) { outer.setCursor(null); }
            @Override public void mousePressed(MouseEvent e) {
                edges(e.getPoint());
                start = maxed || corner_drag != null || (dx == 0 && dy == 0) ? null : e.getLocationOnScreen();
                was = frame.getBounds();
                moving = start != null;
            }
            @Override public void mouseReleased(MouseEvent e) { moving = false; }
            @Override public void mouseDragged(MouseEvent e) {
                if (start == null) return;
                Dimension min = frame.getMinimumSize();
                int mx = e.getXOnScreen() - start.x, my = e.getYOnScreen() - start.y;
                Rectangle r = new Rectangle(was);
                if (dx > 0) r.width = Math.max(min.width, was.width + mx);
                if (dx < 0) { r.width = Math.max(min.width, was.width - mx); r.x = was.x + was.width - r.width; }
                if (dy > 0) r.height = Math.max(min.height, was.height + my);
                if (dy < 0) { r.height = Math.max(min.height, was.height - my); r.y = was.y + was.height - r.height; }
                frame.setBounds(r);
                frame.validate();
            }
        };
        outer.addMouseListener(m);
        outer.addMouseMotionListener(m);
    }

    static final class CodeLabel extends JLabel {
        static final int PX = UNIT * 2;
        static final java.util.Map<Character, String[]> G = new java.util.HashMap<>();
        static void g(char c, String... rows) { G.put(c, rows); }
        static {
            g('A', ".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
            g('B', "####.", "#...#", "#...#", "####.", "#...#", "#...#", "####.");
            g('C', ".###.", "#...#", "#....", "#....", "#....", "#...#", ".###.");
            g('D', "####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####.");
            g('E', "#####", "#....", "#....", "####.", "#....", "#....", "#####");
            g('F', "#####", "#....", "#....", "####.", "#....", "#....", "#....");
            g('G', ".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".####");
            g('H', "#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#");
            g('I', ".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###.");
            g('J', "..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##..");
            g('K', "#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#");
            g('L', "#....", "#....", "#....", "#....", "#....", "#....", "#####");
            g('M', "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#");
            g('N', "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#");
            g('O', ".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
            g('P', "####.", "#...#", "#...#", "####.", "#....", "#....", "#....");
            g('Q', ".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#");
            g('R', "####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#");
            g('S', ".####", "#....", "#....", ".###.", "....#", "....#", "####.");
            g('T', "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..");
            g('U', "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###.");
            g('V', "#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#..");
            g('W', "#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#");
            g('X', "#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#");
            g('Y', "#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#..");
            g('Z', "#####", "....#", "...#.", "..#..", ".#...", "#....", "#####");
            g('0', ".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###.");
            g('1', "..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###.");
            g('2', ".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####");
            g('3', "####.", "....#", "....#", ".###.", "....#", "....#", "####.");
            g('4', "...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#.");
            g('5', "#####", "#....", "####.", "....#", "....#", "#...#", ".###.");
            g('6', ".###.", "#....", "#....", "####.", "#...#", "#...#", ".###.");
            g('7', "#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#...");
            g('8', ".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.");
            g('9', ".###.", "#...#", "#...#", ".####", "....#", "....#", ".###.");
            g('.', ".....", ".....", ".....", ".....", ".....", ".....", "..#..");
            g('…', ".....", ".....", ".....", ".....", ".....", ".....", "#.#.#");
            g('-', ".....", ".....", ".....", ".###.", ".....", ".....", ".....");
        }
        boolean hot;
        CodeLabel(String s) { super(s); }
        @Override public Color getForeground() { Color c = super.getForeground(); return hot && c != null ? mix(c, Color.WHITE, 0.7f) : c; }
        boolean pixel() { return Laf.oh_font; }
        String shown() { return getText() == null ? "" : getText().toUpperCase(Locale.ROOT); }
        @Override public Dimension getPreferredSize() {
            if (!pixel()) return super.getPreferredSize();
            int n = Math.max(1, shown().length());
            return new Dimension(n * 6 * PX - PX, 7 * PX + 2 * UNIT);
        }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        @Override protected void paintComponent(Graphics g) {
            if (!pixel()) { super.paintComponent(g); return; }
            g.setColor(getForeground());
            String s = shown();
            int y0 = (getHeight() - 7 * PX) / 2;
            for (int i = 0; i < s.length(); i++) {
                String[] rows = G.get(s.charAt(i));
                if (rows == null) continue;
                int x0 = i * 6 * PX;
                for (int y = 0; y < 7; y++) for (int x = 0; x < 5; x++) if (rows[y].charAt(x) == '#') g.fillRect(x0 + x * PX, y0 + y * PX, PX, PX);
            }
        }
    }

    static final class Season {
        final String key;
        final int accent, deep, ring, rim, bg, box, edge;
        Season(String key, int accent, int deep, int ring, int rim, int bg, int box, int edge) {
            this.key = key; this.accent = accent; this.deep = deep; this.ring = ring; this.rim = rim; this.bg = bg; this.box = box; this.edge = edge;
        }

        static Season NOW = pick();
        static Season pick() {
            String v = HostUi.read("openhost-look", "auto").trim().toLowerCase(Locale.ROOT), k = v;
            if (v.equals("none")) return null;
            if (v.startsWith("#")) {
                try { return custom(new Color(Integer.parseInt(v.substring(1), 16))); } catch (NumberFormatException e) { return null; }
            }
            if (v.equals("auto")) {
                try { k = openhouse.mod.Holiday.today(); } catch (Throwable t) { return null; }
                if (k == null) return null;
            }
            switch (k) {

                case "christmas":    return new Season(k, 0xEE5A62, 0xA81C28, 0x8E2630, 0x3C2E34, 0x0C0E12, 0x12161C, 0x26303C);
                case "halloween":    return new Season(k, 0xE8761E, 0xBA5418, 0x4E2C6E, 0x301A44, 0x0F0C13, 0x17121C, 0x2E2638);
                case "newyear":      return new Season(k, 0xFFD246, 0x9A7410, 0x2B3680, 0x1C2258, 0x0B0C15, 0x11131F, 0x252A4C);
                case "valentine":    return new Season(k, 0xFF6B8E, 0xB0244A, 0xB22C60, 0x5E2838, 0x120C0F, 0x1A1216, 0x36222C);
                case "stpatricks":   return new Season(k, 0x6CC85C, 0x247634, 0x247634, 0x1E4A2A, 0x0B110D, 0x111912, 0x22331F);
                case "easter":       return new Season(k, 0xB794F0, 0x684C9C, 0x926CC8, 0x4C3A70, 0x100E14, 0x17141C, 0x2E2840);
                case "thanksgiving": return new Season(k, 0xE58A3C, 0x96461E, 0x842826, 0x522818, 0x110C0A, 0x19120E, 0x36261C);
                default: return null;
            }
        }

        static Season custom(Color a) {
            float[] h = Color.RGBtoHSB(a.getRed(), a.getGreen(), a.getBlue(), null);
            if (h[2] < 0.6f) a = Color.getHSBColor(h[0], h[1], 0.6f);
            Color deep = Color.getHSBColor(h[0], Math.max(h[1], 0.5f), 0.45f);
            int dk = 0x0E0D0C, bx = 0x151311, ed = 0x2B2621;
            return new Season("custom", rgb(a), rgb(deep), rgb(mix(a, new Color(dk), 0.42f)), rgb(mix(a, new Color(dk), 0.2f)),
                    rgb(mix(a, new Color(dk), 0.025f)), rgb(mix(a, new Color(bx), 0.035f)), rgb(mix(a, new Color(ed), 0.1f)));
        }
        static int rgb(Color c) { return c.getRGB() & 0xFFFFFF; }
    }

    JComponent header_comp, title_lbl, title_btns;
    MouseAdapter win_drag;
    int[] drift, icicle;
    String drift_key;
    long look_checked = System.currentTimeMillis();
    volatile boolean moving;

    static int hsh(int i) { i ^= i >>> 16; i *= 0x45d9f3b; i ^= i >>> 16; i *= 0x45d9f3b; i ^= i >>> 16; return i & 0x7fffffff; }

    static void spr(Graphics2D g, int x, int y, String[] rows, Color... pal) {
        for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length(); c++) {
            char ch = rows[r].charAt(c);
            if (ch < '1' || ch > '9') continue;
            g.setColor(pal[ch - '1']);
            g.fillRect(x + c * UNIT, y + r * UNIT, UNIT, UNIT);
        }
    }

    static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a))); }

    Rectangle rel(JComponent outer, Component c) {
        return c == null || !c.isShowing() ? null : SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), outer);
    }

    boolean clear_of_title(JComponent outer, int x0, int x1) {
        for (JComponent c : new JComponent[] { title_lbl, title_btns }) {
            Rectangle r = rel(outer, c);
            if (r == null) continue;
            int w = c == title_lbl ? c.getInsets().left + ((JLabel) c).getPreferredSize().width + 8 : r.width;
            int a = c == title_lbl ? r.x : r.x - 8;
            if (x1 > a && x0 < a + w) return false;
        }
        return true;
    }

    List<int[]> ledges(JComponent outer) {
        List<int[]> l = new ArrayList<>();
        for (Component c : new Component[] { chipPlayers, chipTps, chipMem, chipUp, run_btn }) {
            Rectangle r = rel(outer, c);
            if (r != null) l.add(new int[] { r.x + UNIT, r.x + r.width - UNIT, r.y });
        }
        for (JTabbedPane tp : new JTabbedPane[] { left, side }) {
            Component sel = tp.getSelectedComponent();
            Rectangle r = rel(outer, sel), tr = tp.getTabCount() > 0 ? tp.getBoundsAt(tp.getTabCount() - 1) : null;
            if (r == null || tr == null) continue;
            int after = SwingUtilities.convertRectangle(tp, tr, outer).x + tr.width + 6 * UNIT;

            int end = tp == left && left.getSelectedIndex() == 0 ? r.x + r.width / 2 : r.x + r.width - 2 * UNIT;
            if (end - after > 12 * UNIT) l.add(new int[] { after, end, r.y });
        }
        return l;
    }

    void paint_season(Graphics2D g, JComponent outer, long t) {
        Season s = Season.NOW;
        if (s == null) return;
        int W = outer.getWidth(), H = outer.getHeight(), top = OWN_FRAME && !maxed ? RING : 0, bot = OWN_FRAME && !maxed ? H - RING : H;
        Rectangle hb = rel(outer, header_comp);
        int band = hb == null ? 120 : hb.y + hb.height;
        switch (s.key) {
            case "christmas": christmas(g, outer, W, H, top, bot, band, t); break;
            case "halloween": halloween(g, outer, W, H, top, bot, band, t); break;
            case "newyear": newyear(g, outer, W, top, band, t); break;
            case "valentine": garland(g, outer, W, top, t, HEART, new Color(0xD64276), new Color(0xFF5C84), new Color(0xFFB2CA)); drift(g, W, top, band, t, HEART_S, -1, new Color(0xFF84AA), new Color(0xFFD0DC)); break;
            case "stpatricks": garland(g, outer, W, top, t, CLOVER, new Color(0x349640), new Color(0x5CB848), new Color(0x165C28)); rainbow(g, W, band - 2); break;
            case "easter": grass(g, W, band - 2); basket(g, outer); break;
            case "thanksgiving": leaves(g, W, top, band, t); piles(g, W, bot); break;
        }
    }

    void christmas(Graphics2D g, JComponent outer, int W, int H, int top, int bot, int band, long t) {

        if (!Laf.dark) { lights(g, outer, W, top, t); return; }
        Color snow = new Color(Laf.dark ? 0xF4F8FF : 0xE4EEFA), snow2 = new Color(Laf.dark ? 0xDCE8F6 : 0xCFDDF0), shade = new Color(Laf.dark ? 0xA9C1DC : 0x8EA9CC), ice = new Color(0xC8DCF0);
        int cols = W / UNIT;
        String key = W + "|" + (title_lbl instanceof JLabel ? ((JLabel) title_lbl).getText() : "");
        if (!key.equals(drift_key)) {

            drift = new int[cols];
            icicle = new int[cols];
            for (int c = 0; c < cols; c++) {
                int x = c * UNIT;
                double n = Math.sin(c * 0.29) + Math.sin(c * 0.113 + 2.1) * 0.9 + Math.sin(c * 0.051 + 4) * 0.7;

                boolean open_air = clear_of_title(outer, x - 2 * UNIT, x + 3 * UNIT);
                drift[c] = 3 + (int) Math.round((n + 2.6) / 5.2 * (open_air ? 5 : 1));
                icicle[c] = hsh(c * 7 + 3) % 19 == 0 && clear_of_title(outer, x - UNIT, x + 2 * UNIT) ? 2 + hsh(c) % 4 : 0;
            }
            drift_key = key;
        }
        for (int c = 0; c < cols; c++) {
            int x = c * UNIT;
            int y1 = top + drift[c] * UNIT;
            g.setColor(snow); g.fillRect(x, 0, UNIT, y1 - UNIT);
            g.setColor(snow2); g.fillRect(x, y1 - UNIT * 2, UNIT, UNIT);
            g.setColor(shade); g.fillRect(x, y1 - UNIT, UNIT, UNIT);

            if (icicle[c] > 0) {
                int len = icicle[c];
                for (int k = 0; k < len; k++) { g.setColor(k == len - 1 ? shade : k == 0 ? snow2 : ice); g.fillRect(x, y1 + k * UNIT, UNIT, UNIT); }
            }
        }
        for (int[] l : ledges(outer)) {
            for (int x = l[0]; x < l[1]; x += UNIT) {
                int c = x / UNIT, d = 1 + (Math.sin(c * 0.5) + Math.sin(c * 0.23 + 1) > 0.4 ? 1 : 0);
                g.setColor(snow); g.fillRect(x, l[2] - d * UNIT, UNIT, d * UNIT);
                g.setColor(shade); g.fillRect(x, l[2], UNIT, UNIT);
            }

            g.setColor(shade); g.fillRect(l[0] - UNIT, l[2], UNIT, UNIT); g.fillRect(l[1], l[2], UNIT, UNIT);
        }

        int n = W / 26;
        for (int i = 0; i < n; i++) {
            int h = hsh(i * 31 + 7), sp = 10 + h % 16, span = Math.max(1, band - top - 8 * UNIT);
            int y = top + 6 * UNIT + (int) ((h / 7 % span + t * sp / 1000) % span);
            int x = (int) (hsh(i * 13 + 1) % Math.max(1, W) + Math.sin(t / 1100.0 + i) * 6);
            int a = 190 + h % 66;
            if (h % 5 < 3) spr(g, x, y, new String[] { ".1.", "111", ".1." }, alpha(snow, a));
            else { g.setColor(alpha(snow, a)); g.fillRect(x, y, UNIT, UNIT); }
        }
    }

    static final int[] BULBS = { 0xE8404A, 0x3FA34D, 0xF2B632, 0x3C7FD8, 0xD25CC8 };

    void lights(Graphics2D g, JComponent outer, int W, int top, long t) {
        int span = 26, cols = W / UNIT, y0 = top + UNIT;
        Color wire = new Color(0x2F5A36);
        for (int c = 0; c < cols; c++) {
            double u = (c % span) / (double) span;
            int y = y0 + (int) Math.round(3 * 4 * u * (1 - u)) * UNIT;
            g.setColor(wire);
            g.fillRect(c * UNIT, y, UNIT, UNIT);
            if (c % 4 != 2) continue;
            int x = c * UNIT;
            if (!clear_of_title(outer, x - UNIT, x + 2 * UNIT)) continue;
            int i = c / 4, h = hsh(i * 17 + 5);
            Color b = new Color(BULBS[i % BULBS.length]);

            boolean dim = (t / (700 + h % 500) + h) % 7 == 0;
            if (dim) b = mix(b, new Color(0x606060), 0.45f);
            g.setColor(new Color(0x4A4A4A));
            g.fillRect(x, y + UNIT, UNIT, UNIT);
            spr(g, x - UNIT, y + 2 * UNIT, new String[] { "111", "121", "111", ".1." }, b, dim ? b : mix(b, Color.WHITE, 0.55f));
        }
    }

    static final String[] SPIDER = { "1..222..1", ".1.222.1.", "..23232..", "1.22222.1", ".1.222.1.", "1.......1" };
    static final String[][] BAT = {
            { "1.......1", "11.111.11", ".1111111.", "...1.1..." },
            { ".........", "...111...", ".1111111.", "11.1.1.11" } };

    void halloween(Graphics2D g, JComponent outer, int W, int H, int top, int bot, int band, long t) {
        Color web = new Color(0x9A92A8, false);
        web = alpha(web, 110);
        cobweb(g, OWN_FRAME ? RING : 0, bot, 1, -1, web);

        int sx = (int) (W * 0.43) / UNIT * UNIT, sy = top + 16 * UNIT + (int) Math.round(Math.sin(t / 900.0) * 4) * UNIT;
        g.setColor(alpha(web, 150));
        g.fillRect(sx + 4 * UNIT, top, UNIT / 2 + 1, sy - top);
        spr(g, sx, sy, SPIDER, new Color(0x8A62B8), new Color(0x4E2C6E), new Color(0xFFA040));
        List<Rectangle> obstacles = header_things(outer);

        for (int b = 0; b < 2; b++) {
            long slot_len = 7000 + b * 2300, tt = t + b * 3100, n = tt / slot_len, in = tt % slot_len;
            int h = hsh((int) n * 977 + b * 131 + 17);
            if (h % 5 < 2) continue;
            long start = h / 5 % 2400, dur = 2600 + h / 11 % 2800;
            if (in < start || in > start + dur) continue;
            double u = (in - start) / (double) dur;
            boolean rtl = (h >> 7 & 1) == 1;
            int span = Math.max(1, band - top - 10 * UNIT);
            int y0 = top + 4 * UNIT + h / 13 % span;
            double amp = 3 + h / 17 % 9, per = 180 + h / 19 % 220;
            double swoop = (h / 23 % 3 == 0) ? (h / 29 % 2 == 0 ? 1 : -1) * (8 + h / 31 % 14) : 0;
            int x = (int) (rtl ? W + 20 - (W + 40) * u : -20 + (W + 40) * u);
            int y = y0 + (int) (Math.sin((in - start) / per) * amp + Math.sin(Math.PI * u) * swoop);

            int sum = 0, cnt = 0;
            for (int k = -4; k <= 4; k++) {
                int c = coast(obstacles, x + k * 14, y, 9 * UNIT, 4 * UNIT, top + 2 * UNIT, band - 4 * UNIT);
                if (c != Integer.MIN_VALUE) { sum += c; cnt++; }
            }
            if (cnt == 0) continue;

            Rectangle me = new Rectangle(x, sum / cnt, 9 * UNIT, 4 * UNIT);
            boolean hit = false;
            for (Rectangle r : obstacles) if (r.intersects(me)) { hit = true; break; }
            y = hit ? coast(obstacles, x, y, 9 * UNIT, 4 * UNIT, top + 2 * UNIT, band - 4 * UNIT) : sum / cnt;
            if (y == Integer.MIN_VALUE) continue;
            spr(g, x, y, BAT[(int) ((t + b * 70) / (130 + h % 60) % 2)], new Color(0x8A62B8));
        }
    }

    List<Rectangle> header_things(JComponent outer) {
        List<Rectangle> l = new ArrayList<>();
        for (JComponent c : new JComponent[] { title_lbl, title_btns }) {
            Rectangle r = rel(outer, c);
            if (r == null) continue;
            if (c == title_lbl) r.width = c.getInsets().left + c.getPreferredSize().width;
            r.grow(4, 2);
            l.add(r);
        }
        java.util.ArrayDeque<Component> q = new java.util.ArrayDeque<>();
        if (header_comp != null) q.add(header_comp);
        while (!q.isEmpty()) {
            Component c = q.poll();
            boolean leaf = !(c instanceof java.awt.Container) || ((java.awt.Container) c).getComponentCount() == 0
                    || c instanceof javax.swing.AbstractButton || c instanceof JLabel;
            if (leaf && c != header_comp) {
                Rectangle r = rel(outer, c);

                if (r != null && c instanceof JLabel && !(c instanceof Chip) && r.width > c.getPreferredSize().width) {
                    int pw = c.getPreferredSize().width, al = ((JLabel) c).getHorizontalAlignment();
                    int off = al == javax.swing.SwingConstants.CENTER ? (r.width - pw) / 2 : al == javax.swing.SwingConstants.RIGHT || al == javax.swing.SwingConstants.TRAILING ? r.width - pw : 0;
                    r.x += off; r.width = pw;
                }
                if (r != null && r.width > 0 && r.height > 0 && !(c instanceof JLabel && ((JLabel) c).getText() != null && ((JLabel) c).getText().trim().isEmpty())) { r.grow(4, 3); l.add(r); }
            } else if (c instanceof java.awt.Container) for (Component k : ((java.awt.Container) c).getComponents()) q.add(k);
        }
        return l;
    }

    static int coast(List<Rectangle> obs, int x, int want, int w, int h, int lo, int hi) {
        int look = 26;
        for (int d = 0; d <= hi - lo; d += 2) {
            for (int y : new int[] { want - d, want + d }) {
                if (y < lo || y + h > hi) continue;
                Rectangle me = new Rectangle(x - look, y, w + 2 * look, h);
                boolean hit = false;
                for (Rectangle r : obs) if (r.intersects(me)) { hit = true; break; }
                if (!hit) return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    void cobweb(Graphics2D g, int cx, int cy, int dx, int dy, Color c) {
        g.setColor(c);
        double[] ang = { 0, Math.PI / 6, Math.PI / 3, Math.PI / 2 };
        int R = 20;
        int[][] pts = new int[ang.length][];
        for (int i = 0; i < ang.length; i++) {
            for (int r = 0; r <= R; r++) {
                int ux = (int) Math.round(Math.cos(ang[i]) * r), uy = (int) Math.round(Math.sin(ang[i]) * r);
                g.fillRect(cx + dx * ux * UNIT - (dx < 0 ? UNIT : 0), cy + dy * uy * UNIT - (dy < 0 ? UNIT : 0), UNIT, UNIT);
            }
        }
        for (int ring : new int[] { 6, 12, 18 }) {
            for (int i = 0; i + 1 < ang.length; i++) {
                double a0 = ang[i], a1 = ang[i + 1];
                for (int k = 0; k <= ring; k++) {
                    double a = a0 + (a1 - a0) * k / ring;

                    double rr = ring - 1.2 * Math.sin(Math.PI * k / ring);
                    int ux = (int) Math.round(Math.cos(a) * rr), uy = (int) Math.round(Math.sin(a) * rr);
                    g.fillRect(cx + dx * ux * UNIT - (dx < 0 ? UNIT : 0), cy + dy * uy * UNIT - (dy < 0 ? UNIT : 0), UNIT, UNIT);
                }
            }
        }
    }

    void newyear(Graphics2D g, JComponent outer, int W, int top, int band, long t) {
        Color[] cf = { new Color(0xFFD246), new Color(0xFFFFFF), new Color(0x7C8CFF), new Color(0xFF84AA), new Color(0x6CDCC8) };
        for (int x = 2 * UNIT; x < W - 2 * UNIT; x += UNIT) {
            int h = hsh(x * 3 + 11);
            if (h % 4 != 0) continue;
            g.setColor(cf[h / 4 % cf.length]);
            g.fillRect(x, top + (h / 20 % 2) * UNIT, (h % 3 == 0 ? 2 : 1) * UNIT, UNIT);
        }
        int n = W / 45;
        for (int i = 0; i < n; i++) {
            int h = hsh(i * 17 + 5), sp = 14 + h % 18, span = Math.max(1, band - top - 6 * UNIT);
            int y = top + 4 * UNIT + (int) ((h / 3 % span + t * sp / 1000) % span);
            int x = (int) (hsh(i * 29 + 3) % Math.max(1, W) + Math.sin(t / 700.0 + i * 1.7) * 8);
            g.setColor(alpha(cf[h % cf.length], 210));
            if ((t / 220 + i) % 2 == 0) g.fillRect(x, y, UNIT, 2 * UNIT); else g.fillRect(x, y, 2 * UNIT, UNIT);
        }
        for (int i = 0; i < 6; i++) {
            int h = hsh(i * 41 + 9);
            int x = (int) (W * (0.36 + 0.09 * i)) / UNIT * UNIT, y = top + 4 * UNIT + (h % Math.max(1, (band - top) / 2)) / UNIT * UNIT;
            int a = (int) (255 * (0.5 + 0.5 * Math.sin(t / 380.0 + i * 1.3)));
            if (a < 40) continue;
            spr(g, x, y, new String[] { "..1..", "..1..", "11211", "..1..", "..1.." }, alpha(new Color(0xFFD246), a), alpha(Color.WHITE, a));
        }
    }

    static final String[] HEART = { ".22.22.", "2322222", "2222222", ".22222.", "..222..", "...2..." };
    static final String[] HEART_S = { "11.11", "11111", ".111.", "..1.." };
    static final String[] CLOVER = { ".22.22.", "2222222", ".22222.", "2222222", ".22.22.", "...3...", "..3...." };

    void garland(Graphics2D g, JComponent outer, int W, int top, long t, String[] charm, Color string, Color main, Color third) {
        int span = 44 * UNIT, sag = 5;
        int cw = charm[0].length() * UNIT;
        Color light = main.brighter();
        for (int x0 = 6 * UNIT; x0 + span <= W - 6 * UNIT; x0 += span) {
            if (!clear_of_title(outer, x0 - cw, x0 + span + cw)) continue;
            int sw = (int) Math.round(Math.sin(t / 1300.0 + x0) * 1);
            g.setColor(string);
            int lowX = x0, lowY = top;
            for (int c = 0; c <= span / UNIT; c++) {
                double u = (double) c / (span / UNIT);
                int y = top + (int) Math.round((sag + sw) * 4 * u * (1 - u)) * UNIT;
                g.fillRect(x0 + c * UNIT, y, UNIT, UNIT);
                if (y > lowY) { lowY = y; lowX = x0 + c * UNIT; }
            }
            Color[] pal = charm == CLOVER ? new Color[] { null, main, third } : new Color[] { null, main, light };
            spr(g, lowX - cw / 2, lowY + UNIT, charm, pal[1], pal[1], pal[2]);
            spr(g, x0 - cw / 2, top + UNIT, charm, pal[1], pal[1], pal[2]);
        }
    }

    void drift(Graphics2D g, int W, int top, int band, long t, String[] pic, int dir, Color a, Color b) {
        int n = W / 120, span = Math.max(1, band - top - 6 * UNIT);
        for (int i = 0; i < n; i++) {
            int h = hsh(i * 23 + 17), sp = 9 + h % 10;
            int k = (int) ((h / 5 % span + t * sp / 1000) % span);
            int y = dir < 0 ? band - 2 * UNIT - k : top + 4 * UNIT + k;
            int x = (int) (hsh(i * 7 + 2) % Math.max(1, W) + Math.sin(t / 900.0 + i) * 7);
            int al = (int) (220 * Math.sin(Math.PI * k / span));
            spr(g, x, y, pic, alpha(h % 2 == 0 ? a : b, al));
        }
    }

    static final int[] BOW = { 0xE8404A, 0xF08A30, 0xF6D24A, 0x5CB848, 0x4A90E0, 0x8A62C8 };

    static final String[] CLOUD = {
            "......111.......",
            "...11.11111.11..",
            "..1111111111111.",
            ".111111111111111",
            "1111113333311111",
            "2113333333333312",
            ".22222222222222." };

    static String[] mirror(String[] rows) {
        String[] m = new String[rows.length];
        for (int i = 0; i < rows.length; i++) m[i] = new StringBuilder(rows[i]).reverse().toString();
        return m;
    }

    void rainbow(Graphics2D g, int W, int rule) {
        int R = 22, cx = W / 2 / UNIT * UNIT;
        for (int uy = 0; uy < R; uy++) for (int ux = -R; ux < R; ux++) {
            double d = Math.sqrt((ux + 0.5) * (ux + 0.5) + (uy + 0.5) * (uy + 0.5));
            if (d >= R || d < R - BOW.length) continue;
            g.setColor(new Color(BOW[(int) (R - d)]));
            g.fillRect(cx + ux * UNIT, rule - (uy + 1) * UNIT, UNIT, UNIT);
        }
        Color white = new Color(Laf.dark ? 0xF4F8FF : 0xFFFFFF), shade = new Color(0xB8CCE2), mid = new Color(0xE2ECF8);

        int cw = CLOUD[0].length(), left = -R - 6;
        spr(g, cx + left * UNIT, rule - CLOUD.length * UNIT, CLOUD, white, shade, mid);
        spr(g, cx + (-left - cw) * UNIT, rule - CLOUD.length * UNIT, mirror(CLOUD), white, shade, mid);
    }

    static final String[] BASKET = {
            ".aa..bbb..cc..",
            "aaahbbbbhcccc.",
            "WWWWWWWWWWWWWW",
            "wWwWwWwWwWwWwW",
            "WwWwWwWwWwWwWw",
            ".wWwWwWwWwWwW.",
            "..wwwwwwwwww.." };

    void basket(Graphics2D g, JComponent outer) {
        Rectangle r = rel(outer, run_btn);
        if (r == null) return;
        int w = BASKET[0].length(), x0 = (r.x + r.width / 2) / UNIT * UNIT - w / 2 * UNIT, y0 = r.y - BASKET.length * UNIT;
        java.util.Map<Character, Color> pal = new java.util.HashMap<>();
        pal.put('a', new Color(0xFFB2CA)); pal.put('b', new Color(0xA8C8F0)); pal.put('c', new Color(0xFFF2A0));
        pal.put('h', new Color(0xFFFFFF)); pal.put('W', new Color(0xD6A564)); pal.put('w', new Color(0x9A6A36));
        for (int y = 0; y < BASKET.length; y++) for (int x = 0; x < w; x++) {
            Color c = pal.get(BASKET[y].charAt(x));
            if (c == null) continue;
            g.setColor(c);
            g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
        }
    }

    void grass(Graphics2D g, int W, int rule) {
        Color g1 = new Color(0x60B846), g2 = new Color(0x307430);
        for (int x = 4 * UNIT; x < W - 4 * UNIT; x += UNIT) {
            int h = hsh(x * 5 + 1), hh = 1 + h % 3;
            g.setColor(g2); g.fillRect(x, rule - UNIT, UNIT, UNIT);
            g.setColor(g1); g.fillRect(x, rule - hh * UNIT, UNIT, (hh - 1) * UNIT);
            if (h % 41 == 0) spr(g, x - UNIT, rule - 6 * UNIT, new String[] { ".1.", "121", ".1.", "..3", ".3." },
                    new Color(h % 2 == 0 ? 0xFFFFFF : 0xF8C8E0), new Color(0xFFD640), g1);
        }
    }

    static final String[][] LEAF = { { "..1..", ".111.", "11111", ".121.", "..2.." }, { "...11", "..111", ".111.", "2111.", "2...." } };

    void leaves(Graphics2D g, int W, int top, int band, long t) {
        Color[] lc = { new Color(0xCC6024), new Color(0xB83A30), new Color(0xFAD060), new Color(0xE0882A) };
        int n = W / 70, span = Math.max(1, band - top - 6 * UNIT);
        for (int i = 0; i < n; i++) {
            int h = hsh(i * 19 + 4), sp = 12 + h % 14;
            int y = top + 3 * UNIT + (int) ((h / 3 % span + t * sp / 1000) % span);
            int x = (int) (hsh(i * 11 + 6) % Math.max(1, W) + Math.sin(t / 800.0 + i * 2) * 12);
            spr(g, x, y, LEAF[(int) ((t / 300 + i) % 2)], lc[h % lc.length], new Color(0x5A2A18));
        }
    }

    void piles(Graphics2D g, int W, int bot) {
        Color[] lc = { new Color(0xCC6024), new Color(0xB83A30), new Color(0xFAD060), new Color(0xE0882A), new Color(0x842826) };
        for (int side = 0; side < 2; side++) {
            for (int c = 0; c < 26; c++) {
                int hh = (int) Math.round(4 * Math.sin(Math.PI * (c + 1) / 27.0));
                int x = side == 0 ? NOTCH + c * UNIT : W - NOTCH - (c + 1) * UNIT;
                for (int r = 0; r < hh; r++) {
                    g.setColor(lc[hsh(c * 13 + r * 7 + side * 101) % lc.length]);
                    g.fillRect(x, bot - (r + 1) * UNIT, UNIT, UNIT);
                }
            }
        }
    }

    static void paint_thumb(Graphics2D g, Rectangle r, boolean hot) {
        String k = Season.NOW == null ? "" : Season.NOW.key;
        Color[] c;
        boolean sparkle = false;
        switch (k) {
            case "christmas": c = new Color[] { new Color(0xE8404A), new Color(0xF4F4F8) }; break;
            case "halloween": c = new Color[] { new Color(0xE8761E), new Color(0x5E3A86) }; break;
            case "newyear": c = new Color[] { new Color(0xD8A92E) }; sparkle = true; break;
            case "valentine": c = new Color[] { new Color(0xFF6B8E), new Color(0xFFC4D2) }; break;
            case "stpatricks": c = new Color[] { new Color(0x349640), new Color(0x6CC85C) }; break;
            case "easter": c = new Color[] { new Color(0xFFB2CA), new Color(0xA8C8F0), new Color(0xFFF2A0) }; break;
            case "thanksgiving": c = new Color[] { new Color(0xCC6024), new Color(0xB83A30), new Color(0xFAD060) }; break;
            default: c = new Color[] { mix(ring(), box(), Laf.dark ? 0.6f : 0.75f) };
        }
        int cols = Math.max(1, r.width / UNIT), rows = Math.max(1, r.height / UNIT);
        for (int uy = 0; uy < rows; uy++) for (int ux = 0; ux < cols; ux++) {

            if ((ux == 0 || ux == cols - 1) && (uy == 0 || uy == rows - 1)) continue;
            Color col = c.length == 1 ? c[0] : c[((ux + uy) / 2) % c.length];
            if (sparkle && hsh(ux * 31 + uy * 7) % 7 == 0) col = new Color(0xFFF2C0);
            if (hot) col = mix(col, Color.WHITE, 0.8f);
            g.setColor(col);
            g.fillRect(r.x + ux * UNIT, r.y + uy * UNIT, UNIT, UNIT);
        }
    }

    static final class CopyIcon extends JButton {
        static final String[] CLIP = { "..####..", "###..###", "#.####.#", "#......#", "#......#", "#.####.#", "#......#", "#.###..#", "#......#", "#......#", "########" };
        static final String[] TICK = { "........", "........", ".......#", "......##", ".....##.", "#...##..", "##.##...", ".###....", "..#.....", "........", "........" };
        long copied_until;
        CopyIcon() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setToolTipText("Copy");
            Dimension d = new Dimension(8 * UNIT + 12, 11 * UNIT + 8);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            boolean done = System.currentTimeMillis() < copied_until;
            String[] pic = done ? TICK : CLIP;
            g.setColor(done ? ok() : getModel().isRollover() ? text() : Laf.dark ? new Color(0xB4ADA3) : new Color(0x8A7F70));
            int x0 = (getWidth() - 8 * UNIT) / 2, y0 = (getHeight() - 11 * UNIT) / 2;
            for (int y = 0; y < 11; y++) for (int x = 0; x < 8; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
        }
    }

    static final class DiskIcon extends JButton {
        static final String[] DISK = { "#########.", "#.#####.##", "#.#####..#", "#.#####..#", "#........#", "#........#", "#.######.#", "#.#....#.#", "#.#....#.#", "##########" };
        static final String[] TICK = { "..........", ".........#", "........##", ".......##.", "#.....##..", "##...##...", ".##.##....", "..###.....", "...#......", ".........." };
        long saved_until;
        DiskIcon() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setToolTipText("Save world");
            Dimension d = new Dimension(10 * UNIT + 12, 10 * UNIT + 12);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d);
        }
        void saved() {
            saved_until = System.currentTimeMillis() + 1400;
            repaint();
            Timer t = new Timer(1450, e -> repaint());
            t.setRepeats(false);
            t.start();
        }
        @Override protected void paintComponent(Graphics g) {
            boolean done = System.currentTimeMillis() < saved_until;
            String[] pic = done ? TICK : DISK;
            g.setColor(done ? ok() : getModel().isRollover() ? text() : Laf.dark ? new Color(0xB4ADA3) : new Color(0x8A7F70));
            int x0 = (getWidth() - 10 * UNIT) / 2, y0 = (getHeight() - 10 * UNIT) / 2;
            for (int y = 0; y < 10; y++) for (int x = 0; x < 10; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
        }
    }

    static JLabel caps(String s, int size) {
        JLabel l = new JLabel(s.toUpperCase(Locale.ROOT));
        l.setFont(Laf.caps(size));
        l.setAlignmentX(0);
        return l;
    }

    static JButton link(String s, int tint_dark, int tint_light) {
        JButton b = new JButton(s) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                Color t = new Color(Laf.dark ? tint_dark : tint_light), d = dim();
                g2.setColor(getModel().isRollover() ? t : new Color((t.getRed() + d.getRed()) / 2, (t.getGreen() + d.getGreen()) / 2, (t.getBlue() + d.getBlue()) / 2));
                g2.drawString(getText(), 0, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont());
                return new Dimension(Math.max(fm.stringWidth(getText()), fm.stringWidth("COPIED")) + 4, fm.getHeight() + 6);
            }
        };
        b.setFont(Laf.caps(11));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return b;
    }

    static final class Chip extends JLabel {
        String tail = "";
        Chip() {
            super(" ");
            setOpaque(false);
            setFont(Laf.text(Font.PLAIN, 12));
            setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        }
        void set(String head, Color head_col, String tail) {
            setForeground(head_col);
            this.tail = tail;
            setText(head);
            revalidate();
        }
        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            java.awt.Insets in = getInsets();
            return new Dimension(fm.stringWidth(getText() + tail) + in.left + in.right, fm.getAscent() + fm.getDescent() + in.top + in.bottom);
        }
        @Override protected void paintComponent(Graphics g) {
            g.setColor(box());
            g.fillRect(0, 0, getWidth(), getHeight());
            Px.paint_edge(g, 0, 0, getWidth(), getHeight(), edge());
            Px.cut(g, new Rectangle(0, 0, getWidth(), getHeight()), bg());
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            Rectangle digit = getFont().createGlyphVector(g2.getFontRenderContext(), "0").getVisualBounds().getBounds();
            int base = (getHeight() - digit.height) / 2 - digit.y;
            int x = (getWidth() - fm.stringWidth(getText() + tail)) / 2;
            g2.setColor(getForeground());
            g2.drawString(getText(), x, base);
            g2.setColor(dim());
            g2.drawString(tail, x + fm.stringWidth(getText()), base);
            g2.dispose();
        }
    }

    JComponent consolePanel() {

        JPanel tools = new JPanel(new java.awt.GridBagLayout());
        tools.setOpaque(false);
        java.awt.GridBagConstraints gc = new java.awt.GridBagConstraints();
        gc.weightx = 1;
        tools.add(Box.createHorizontalStrut(8), gc);
        gc.weightx = 0;

        gc.insets = new java.awt.Insets(-1, 8, 5, 0);
        filter.setColumns(14);
        filter.putClientProperty("JTextField.placeholderText", "Filter");
        filter.getDocument().addDocumentListener(onChange(this::rebuildConsole));
        JCheckBox auto = new JCheckBox("Follow", true);
        auto.addActionListener(e -> follow = auto.isSelected());
        JButton clear = hand(new JButton("Clear"));
        clear.addActionListener(e -> { lines.clear(); rebuildConsole(); });
        filter.setMinimumSize(new Dimension(70, filter.getPreferredSize().height));
        gc.fill = java.awt.GridBagConstraints.HORIZONTAL;
        tools.add(filter, gc);
        gc.fill = java.awt.GridBagConstraints.NONE;
        tools.add(auto, gc);
        tools.add(clear, gc);
        console.setEditable(false);
        console.setBackground(consoleBg());
        console.setForeground(consoleFg());
        console.setFont(Laf.text(Font.PLAIN, 13));
        console.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        left.addTab("CONSOLE", new JScrollPane(console));
        left.addTab("SETTINGS", settings());
        left.setSelectedIndex(0);
        left.addChangeListener(e -> tools.setVisible(left.getSelectedIndex() == 0));
        if (Laf.flat) {
            left.putClientProperty("JTabbedPane.trailingComponent", tools);
            return left;
        }

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(tools, BorderLayout.NORTH);
        p.add(left, BorderLayout.CENTER);
        return p;
    }

    JComponent sidebar() {
        side.setPreferredSize(new Dimension(340, 100));

        playerList.setCellRenderer(new PlayerCell());
        hoverRows(playerList);
        playerList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        playerList.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { pop(e); }
            @Override public void mouseReleased(MouseEvent e) { pop(e); }
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { PlayerRow r = playerList.getSelectedValue(); if (r != null) prefill("msg " + r.name + " "); }
            }
            void pop(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int i = playerList.locationToIndex(e.getPoint());
                if (i < 0) return;
                playerList.setSelectedIndex(i);
                playerMenu(players.get(i).name).show(playerList, e.getX(), e.getY());
            }
        });

        playerList.setToolTipText("Right-click for actions, double-click to message");
        JPanel pp = new JPanel(new BorderLayout());
        pp.setOpaque(false);

        JPanel emptyBox = new JPanel(new java.awt.GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(box());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        emptyBox.setBorder(new Px(0, 0));
        JPanel empty = new JPanel(new GridLayout(0, 1, 0, 2));
        empty.setOpaque(false);
        JLabel e1 = new JLabel("No one's on yet", JLabel.CENTER);
        e1.setFont(Laf.ui(Font.PLAIN, 13));
        JLabel e2 = new JLabel("Friends join with Multiplayer › Room Code", JLabel.CENTER);
        e2.setFont(Laf.ui(Font.PLAIN, 11));
        e2.setForeground(dim());
        empty.add(e1);
        empty.add(e2);
        emptyBox.add(empty);
        playerCards.setOpaque(false);
        playerCards.add(new JScrollPane(playerList), "list");
        playerCards.add(emptyBox, "empty");
        pp.add(playerCards, BorderLayout.CENTER);
        side.addTab("PLAYERS", pp);

        loadMods();
        hoverRows(modList);
        modList.setCellRenderer(new javax.swing.ListCellRenderer<ModRow>() {
            boolean hot;
            final JPanel row = new JPanel(new BorderLayout(10, 0)) {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (hot) Px.cut(g, new Rectangle(0, 0, getWidth(), getHeight()), box());
                }
            };
            final JLabel name = new JLabel(), ver = new JLabel();
            {
                row.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
                row.add(name, BorderLayout.CENTER);
                row.add(ver, BorderLayout.EAST);
            }
            public Component getListCellRendererComponent(JList<? extends ModRow> l, ModRow v, int i, boolean s, boolean f) {
                boolean off = "off".equals(v.pending) || "away".equals(v.pending) || (!v.loaded && v.pending == null);
                String state = v.pending == null ? (v.loaded ? null : "OFF") : v.pending.equals("off") ? "OFF NEXT START" : v.pending.equals("on") ? "ON NEXT START" : "REMOVED";
                name.setText(v.name);
                name.setFont(l.getFont());
                name.setForeground(off ? dim() : s ? l.getSelectionForeground() : l.getForeground());
                ver.setText(state != null ? state : v.version);
                ver.setFont(state != null ? Laf.ui(Font.BOLD, 10) : Laf.mono(Font.PLAIN, 11));
                ver.setForeground(state != null && v.pending != null ? accent() : dim());
                hot = !s && hot_row(l) == i;
                row.setBackground(s ? l.getSelectionBackground() : hot ? rowHover() : l.getBackground());
                return row;
            }
        });
        modList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        modList.setToolTipText("Right-click to turn a mod off or remove it");
        modList.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { pop(e); }
            @Override public void mouseReleased(MouseEvent e) { pop(e); }
            void pop(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int i = modList.locationToIndex(e.getPoint());
                if (i < 0 || !modList.getCellBounds(i, i).contains(e.getPoint())) { modMenu(null).show(modList, e.getX(), e.getY()); return; }
                modList.setSelectedIndex(i);
                modMenu(mods.get(i)).show(modList, e.getX(), e.getY());
            }
        });
        JPanel mp = new JPanel(new BorderLayout());
        mp.setOpaque(false);
        mp.add(new JScrollPane(modList), BorderLayout.CENTER);
        side.addTab("MODS " + loadedMods(), mp);

        String demoTab = System.getProperty("openhouse.openhost.demotab");
        if (demoTab != null) try { int i = Integer.parseInt(demoTab); if (i == 2) left.setSelectedIndex(1); else side.setSelectedIndex(i); } catch (RuntimeException ignored) { }
        return side;
    }

    JComponent settings() {

        JPanel p = new WidthTracking();
        p.setLayout(new TwoCols());
        p.setBorder(BorderFactory.createEmptyBorder(2, 18, 16, 18));
        JPanel a = new JPanel(), b = new JPanel();
        for (JPanel c : new JPanel[] { a, b }) { c.setOpaque(false); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS)); p.add(c); }

        p.addComponentListener(new java.awt.event.ComponentAdapter() {
            boolean was;
            @Override public void componentResized(java.awt.event.ComponentEvent e) { boolean w = TwoCols.wide(p); if (w != was) { was = w; p.revalidate(); } }
        });

        a.add(section("Room"));
        JCheckBox on = new JCheckBox("", ServerRoom.get().enabled);
        on.addActionListener(e -> run(on.isSelected() ? "oh on" : "oh off"));
        a.add(row("Join by code", null, on));
        JButton pick = new JButton("Pick…");
        pick.addActionListener(e -> changeCode());
        a.add(row("Own code", null, pick));
        JButton setPw = new JButton("Set…");
        setPw.addActionListener(e -> setPassword());
        JButton noPw = hand(new JButton("Remove"));
        noPw.addActionListener(e -> {
            if (ServerRoom.get().password.isEmpty()) return;
            ServerRoom.get().setPassword("");
            ServerRoom.LOG.info("the server password was removed");
            note("Password removed. Anyone with the code can join.");
            refresh();
        });
        a.add(row("Password", pwState, setPw, noPw));
        whitelistBox.setText("");
        whitelistBox.addActionListener(e -> {
            boxes_touched = System.currentTimeMillis();
            boolean pub_off = ServerRoom.get().setWhitelist(whitelistBox.isSelected());
            if (pub_off) publicBox.setSelected(false);
            note(whitelistBox.isSelected() ? "Whitelist on. Only players on it (and operators) can join." + (pub_off ? " Taken off the public rooms list." : "") : "Whitelist off. Anyone with the code can join.");
        });
        JButton editWl = new JButton("Edit…");
        editWl.addActionListener(e -> editWhitelist());
        a.add(row("Whitelist only", null, editWl, whitelistBox));
        publicBox.addActionListener(e -> {
            boxes_touched = System.currentTimeMillis();
            ServerRoom room = ServerRoom.get();
            boolean wl_off = room.setPublic(publicBox.isSelected());
            if (wl_off) whitelistBox.setSelected(false);
            note(publicBox.isSelected() ? "On the public rooms list. Anyone can see the code there and join." + (wl_off ? " Whitelist off." : "") + (room.password.isEmpty() ? " There's no password." : "")
                    : "Off the public rooms list. The code still works for whoever has it.");
        });
        a.add(row("Public room", null, publicBox));
        locatorBox.setText("");
        locatorBox.addActionListener(e -> { boxes_touched = System.currentTimeMillis(); run("oh locator " + (locatorBox.isSelected() ? "on" : "off")); });
        a.add(row("Friends through walls", null, locatorBox));

        int had = 20;
        try { had = MinecraftServer.getInstance().maxPlayers; } catch (Throwable ignored) { }
        javax.swing.JSpinner capBox = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(Math.max(1, Math.min(500, had)), 1, 500, 1));
        capBox.addChangeListener(e -> {
            int n = (Integer) capBox.getValue();
            try { MinecraftServer.getInstance().maxPlayers = n; } catch (Throwable ignored) { }
            HostUi.write("max-players", String.valueOf(n));
            note("Player limit: " + n + ".");
        });
        a.add(row("Player limit", null, capBox));

        b.add(section("World"));
        b.add(icon_row(
                icon_btn("Day", "time set day", DAY_SUN, 0xFBBF24, 0xB45309, 0xFDE68A, 0xD97706, () -> is_day(true)),
                icon_btn("Night", "time set night", MOON, 0xA78BFA, 0x6D28D9, 0xFDE68A, 0xB45309, () -> is_day(false))));

        b.add(section("Weather"));
        b.add(icon_row(
                icon_btn("Clear", "weather clear", SUN, 0x38BDF8, 0x0369A1, 0xBAE6FD, 0x38BDF8, () -> is_weather("clear")),
                icon_btn("Rain", "weather overworld.rain", RAIN, 0x94A3B8, 0x475569, 0x60A5FA, 0x1D4ED8, () -> is_weather("rain")),
                icon_btn("Snow", "weather overworld.snow", FLAKE, 0xE0F2FE, 0x0E7490, 0xE0F2FE, 0x0E7490, () -> is_weather("snow")),
                icon_btn("Storm", "weather overworld.storm", STORM, 0x94A3B8, 0x475569, 0xFACC15, 0xCA8A04, () -> is_weather("storm")),
                icon_btn("Fog", "weather overworld.fog", FOG, 0xCBD5E1, 0x64748B, 0xCBD5E1, 0x64748B, () -> is_weather("fog"))));

        b.add(section("Server"));
        long ram = totalRam();
        JLabel memNow = new JLabel("Now " + gb(Runtime.getRuntime().maxMemory()) + (ram > 0 ? " of " + gb(ram) : ""));
        java.util.List<String[]> choices = memoryChoices(ram);
        javax.swing.JComboBox<String> mem = new javax.swing.JComboBox<>();
        String cur = OpenHost.memoryValue(HostUi.read(OpenHost.MEMORY_KEY, "auto"));
        int sel = 0;
        for (int i = 0; i < choices.size(); i++) {
            mem.addItem(choices.get(i)[0]);
            if (cur != null && cur.equalsIgnoreCase(choices.get(i)[1])) sel = i;
        }
        mem.setSelectedIndex(sel);
        mem.setPreferredSize(new Dimension(130, mem.getPreferredSize().height));
        mem.addActionListener(e -> {
            String[] c = choices.get(mem.getSelectedIndex());
            HostUi.write(OpenHost.MEMORY_KEY, c[1]);
            note("Memory: " + c[0] + " from the next start. Restart to use it straight away.");
        });
        b.add(row("Memory", memNow, mem));

        String[] vs = OpenHost.versions();
        String now_v = HostUi.read("openhost-bta", vs[0]).trim();
        javax.swing.JComboBox<String> game = new javax.swing.JComboBox<>();
        int gsel = -1;
        for (int i = 0; i < vs.length; i++) { game.addItem(vs[i].equals("b1.7.3") ? "Beta 1.7.3" : "BTA " + vs[i]); if (vs[i].equals(now_v)) gsel = i; }
        if (gsel < 0) { game.addItem("BTA " + now_v); gsel = vs.length; }
        game.setSelectedIndex(gsel);
        final int[] game_at = { gsel };
        game.setPreferredSize(new Dimension(130, game.getPreferredSize().height));
        game.addActionListener(e -> {
            int i = game.getSelectedIndex();
            if (i == game_at[0] || i < 0 || i >= vs.length) return;
            String msg = "<html><body style='width:360px'>Switch this server to " + game.getItemAt(i) + "?<br><br>"
                    + OpenHost.SWITCH_WARNING.replace("\n\n", "<br><br>")
                    + "<br><br><span style='color:" + hex(dim()) + "'>It switches at the next start. OpenHost keeps a copy of the world as it is now.</span></body></html>";
            if (!confirm("Switch game", new Object[] { msg }, "Switch at my own risk")) { game.setSelectedIndex(game_at[0]); return; }
            game_at[0] = i;
            HostUi.write("openhost-bta", vs[i]);
            HostUi.write("openhost-switch-ok", vs[i]);
            note("Game: " + game.getItemAt(i) + " from the next start. Restart to switch now.");
        });
        b.add(row("Game", new JLabel("What the server runs"), game));
        b.add(Box.createVerticalStrut(6));
        JPanel rs = new JPanel(new GridLayout(1, 2, 6, 0));
        rs.setOpaque(false);
        rs.setAlignmentX(0);
        JButton restart = new JButton("Restart");
        restart.addActionListener(e -> askToRestart());
        JButton stop = new JButton("Stop server");
        stop.addActionListener(e -> askToStop());
        rs.add(restart);
        rs.add(solidRed(stop, 0xDC2626));
        rs.setMaximumSize(new Dimension(Integer.MAX_VALUE, rs.getPreferredSize().height));
        b.add(rs);

        a.add(section("Window"));

        JButton look = new JButton(look_name()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                String[] pic = { "#...#", ".#.#.", "..#.." };
                g.setColor(getModel().isRollover() ? accent() : dim());
                int x0 = getWidth() - 12 - 5 * UNIT, y0 = (getHeight() - 3 * UNIT) / 2;
                for (int y = 0; y < 3; y++) for (int x = 0; x < 5; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
            }
        };
        look.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        look.setPreferredSize(new Dimension(130, look.getPreferredSize().height));
        look_btn = look;
        look.addActionListener(e -> lookMenu(look).show(look, 0, look.getHeight()));
        a.add(row("Look", null, look));
        JCheckBox dark = new JCheckBox("", Laf.dark);
        dark.addActionListener(e -> { Laf.setDark(dark.isSelected()); recolor(); });
        a.add(row("Dark theme", null, dark));
        JCheckBox ohf = new JCheckBox("", Laf.oh_font);
        ohf.addActionListener(e -> { Laf.setOhFont(ohf.isSelected()); fonts_changed(); });
        if (Laf.OH != null) a.add(row("OpenHouse font", null, ohf));
        JScrollPane sp = new JScrollPane(p);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);

        new Timer(1000, e -> { if (sp.isShowing()) for (JButton nb : now_btns) nb.repaint(); }).start();

        DiskIcon disk = new DiskIcon();
        disk.addActionListener(e -> { run("save all"); disk.saved(); });
        JPanel wrap = new JPanel(null) {
            @Override public void doLayout() {
                sp.setBounds(0, 0, getWidth(), getHeight());
                Dimension d = disk.getPreferredSize();
                int sb = sp.getVerticalScrollBar().isVisible() ? sp.getVerticalScrollBar().getWidth() : 0;
                disk.setBounds(getWidth() - d.width - 10 - sb, getHeight() - d.height - 8, d.width, d.height);
            }
            @Override public boolean isOptimizedDrawingEnabled() { return false; }
        };
        wrap.setOpaque(false);
        wrap.add(disk);
        wrap.add(sp);
        sp.getVerticalScrollBar().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentShown(java.awt.event.ComponentEvent e) { wrap.revalidate(); }
            @Override public void componentHidden(java.awt.event.ComponentEvent e) { wrap.revalidate(); }
        });
        return wrap;
    }

    static JComponent row(String label, JLabel sub, JComponent... ctl) {
        JPanel r = new JPanel(new BorderLayout(10, 0));
        r.setOpaque(false);
        r.setAlignmentX(0);
        r.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        JPanel l = new JPanel(new GridLayout(0, 1, 0, 0));
        l.setOpaque(false);
        JLabel t = new JLabel(label);
        t.setFont(Laf.ui(Font.PLAIN, 13));
        l.add(t);
        if (sub != null) {
            if (!sub.isForegroundSet()) sub.setForeground(dim());
            sub.setFont(Laf.ui(Font.PLAIN, 11));
            l.add(sub);
        }
        JPanel lw = new JPanel(new java.awt.GridBagLayout());
        lw.setOpaque(false);
        java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
        c.weightx = 1;
        c.fill = java.awt.GridBagConstraints.HORIZONTAL;
        lw.add(l, c);
        r.add(lw, BorderLayout.CENTER);
        JPanel cw = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        cw.setOpaque(false);
        for (JComponent k : ctl) cw.add(k);
        JPanel cwrap = new JPanel(new java.awt.GridBagLayout());
        cwrap.setOpaque(false);
        cwrap.add(cw);
        r.add(cwrap, BorderLayout.EAST);
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, r.getPreferredSize().height));
        return r;
    }

    static final class WidthTracking extends JPanel implements javax.swing.Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
        @Override protected void paintComponent(Graphics g) { g.setColor(box()); g.fillRect(0, 0, getWidth(), getHeight()); }
    }

    static JComponent section(String s) {
        JLabel l = caps(s, 11);
        l.setForeground(accent());
        JPanel h = new JPanel(new BorderLayout(8, 0));
        h.setOpaque(false);
        h.setAlignmentX(0);
        h.add(l, BorderLayout.WEST);
        h.add(new JComponent() {
            @Override protected void paintComponent(Graphics g) { g.setColor(edge()); g.fillRect(0, getHeight() / 2 - 1, getWidth(), UNIT); }
        }, BorderLayout.CENTER);
        h.setBorder(BorderFactory.createEmptyBorder(16, 0, 6, 0));
        h.setMaximumSize(new Dimension(Integer.MAX_VALUE, h.getPreferredSize().height));
        return h;
    }

    static final String[] DAY_SUN = { ".....2.....", ".2...2...2.", "..2.....2..", "....111....", "...11111...", "22.11111.22", "...11111...", "....111....", "..2.....2..", ".2...2...2.", ".....2....." };
    static final String[] MOON = { "...1111..", ".11111...", "11111....", "1111.....", "1111.....", "1111.....", "11111....", ".11111...", "...1111.." };
    static final String[] SUN = { "....2....", ".2.....2.", "...111...", "..11111..", "2.11111.2", "..11111..", "...111...", ".2.....2.", "....2...." };
    static final String[] RAIN = { "...111...", "..11111..", ".1111111.", "111111111", ".........", "..2...2..", ".2...2...", "....2...2", "...2...2." };
    static final String[] FLAKE = { "....1....", ".1..1..1.", "..1.1.1..", "...111...", "111121111", "...111...", "..1.1.1..", ".1..1..1.", "....1...." };
    static final String[] STORM = { "...111...", "..11111..", ".1111111.", "111111111", "....22...", "...22....", "..2222...", "....2....", "...2....." };
    static final String[] FOG = { ".11..11..", "1..11..11", ".........", "..11..11.", "11..11..1", ".........", ".11..11..", "1..11..11", "........." };

    static boolean is_day(boolean want) {
        try {
            net.minecraft.core.world.World w = LocatorCommand.overworld(MinecraftServer.getInstance());
            return w != null && openhouse.mod.cmds.QolCmds.day_now(w) == want;
        } catch (Throwable t) { return false; }
    }

    static boolean is_weather(String key) {
        try {
            net.minecraft.core.world.World w = LocatorCommand.overworld(MinecraftServer.getInstance());
            if (w == null || w.getCurrentWeather() == null) return false;
            String k = w.getCurrentWeather().getLanguageKey();

            if (key.equals("clear")) return k.endsWith(".clear");
            return k.contains("." + key);
        } catch (Throwable t) { return false; }
    }

    final List<JButton> now_btns = new ArrayList<>();

    JButton icon_btn(String tip, String cmd, String[] pic, int c1d, int c1l, int c2d, int c2l, java.util.function.BooleanSupplier now) {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                boolean hot = getModel().isRollover();
                Color a = new Color(Laf.dark ? c1d : c1l), z = new Color(Laf.dark ? c2d : c2l);
                Color base = a;
                if (hot) { a = mix(a, Color.WHITE, 0.8f); z = mix(z, Color.WHITE, 0.8f); }
                if (now.getAsBoolean()) Px.paint_edge(g, 2 * UNIT, 2 * UNIT, getWidth() - 4 * UNIT, getHeight() - 4 * UNIT, mix(base, bg(), 0.75f));
                int x0 = (getWidth() - pic[0].length() * UNIT) / 2 / UNIT * UNIT, y0 = (getHeight() - pic.length * UNIT) / 2 / UNIT * UNIT;
                for (int y = 0; y < pic.length; y++) for (int x = 0; x < pic[y].length(); x++) {
                    char ch = pic[y].charAt(x);
                    if (ch == '.') continue;
                    g.setColor(ch == '1' ? a : z);
                    g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
                }
            }
        };
        b.setToolTipText(tip);
        b.setFocusable(false);
        Dimension d = new Dimension(40, 40);
        b.setPreferredSize(d); b.setMinimumSize(d); b.setMaximumSize(d);
        b.addActionListener(e -> run(cmd));
        now_btns.add(b);
        return hand(b);
    }

    static JComponent icon_row(JButton... bs) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        r.setOpaque(false);
        r.setAlignmentX(0);
        for (int i = 0; i < bs.length; i++) {
            if (i > 0) r.add(Box.createHorizontalStrut(6));
            r.add(bs[i]);
        }
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, r.getPreferredSize().height));
        return r;
    }

    static <T extends java.awt.Component> T hand(T c) {
        c.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return c;
    }

    final List<Object[]> tinted = new ArrayList<>();

    static JButton solidRed(JButton b, int rgb) {
        b.setBackground(new Color(rgb));
        b.setForeground(Color.WHITE);
        return b;
    }

    JButton tint(JButton b, int onDark, int onLight) {
        tinted.add(new Object[] { b, new Color(onDark), new Color(onLight) });
        b.setForeground(Laf.dark ? new Color(onDark) : new Color(onLight));
        return b;
    }

    JComponent inputPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 4));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14 - GRAB, 16));

        String[] chev = { "#...", ".#..", "..#.", "...#", "..#.", ".#..", "#..." };
        JComponent prompt = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(accent());
                int x0 = (getWidth() - 4 * UNIT) / 2, y0 = (getHeight() - 7 * UNIT) / 2;
                for (int y = 0; y < 7; y++) for (int x = 0; x < 4; x++) if (chev[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
            }
        };
        prompt.setPreferredSize(new Dimension(4 * UNIT + 6, 7 * UNIT));
        p.add(prompt, BorderLayout.WEST);
        input.setFont(Laf.text(Font.PLAIN, 15));
        input.putClientProperty("JTextField.placeholderText", "Type a command");
        input.setToolTipText("Tab completes, Up and Down for history");
        input.setFocusTraversalKeysEnabled(false);
        input.getDocument().addDocumentListener(onChange(() -> { historyAt = -1; suggest.schedule(); }));
        input.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { key(e); }
        });
        p.add(input, BorderLayout.CENTER);
        if (!stray_hooked) { stray_hooked = true; java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(HostWindow::stray_key); }
        run_btn.addActionListener(e -> submit());
        hand(run_btn);
        p.add(run_btn, BorderLayout.EAST);

        hint.setFont(Laf.text(Font.PLAIN, 12));
        hint.setForeground(dim());
        input.side = hint;
        hint.addPropertyChangeListener("text", e -> input.repaint());
        hint.addPropertyChangeListener("foreground", e -> input.repaint());
        return p;
    }

    static DocumentListener onChange(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    void key(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_TAB:
                e.consume();
                suggest.tab(e.isShiftDown());
                break;
            case KeyEvent.VK_ENTER:
                e.consume();
                if (suggest.popupShown() && suggest.picked) suggest.accept();
                else submit();
                break;
            case KeyEvent.VK_ESCAPE:
                suggest.hide();
                break;
            case KeyEvent.VK_UP:
                e.consume();
                if (suggest.popupShown()) suggest.move(-1);
                else historyStep(1);
                break;
            case KeyEvent.VK_DOWN:
                e.consume();
                if (suggest.popupShown()) suggest.move(1);
                else historyStep(-1);
                break;
            case KeyEvent.VK_RIGHT:

                if (input.getCaretPosition() == input.getText().length() && !input.ghost.isEmpty()) { e.consume(); suggest.acceptGhost(); }
                break;
        }
    }

    void historyStep(int dir) {
        if (history.isEmpty()) return;
        historyAt = Math.max(-1, Math.min(history.size() - 1, historyAt + dir));
        String t = historyAt < 0 ? "" : history.get(history.size() - 1 - historyAt);
        int keep = historyAt;
        input.setText(t);
        historyAt = keep;
        input.setCaretPosition(t.length());
    }

    void submit() {
        String t = input.getText().trim();
        if (t.isEmpty()) return;
        suggest.hide();

        String shown = ServerRoom.hideSecret(t);
        boolean secret = !shown.equals(t);
        if (!secret && (history.isEmpty() || !history.get(history.size() - 1).equals(t))) history.add(t);
        historyAt = -1;
        input.setText("");
        echo("> " + shown);
        run(t);
    }

    void run(String cmd) {
        MinecraftServer s = MinecraftServer.getInstance();
        if (s == null) { note("The server is still starting. Try again in a moment."); return; }
        String c = cmd.startsWith("/") ? cmd.substring(1) : cmd;
        s.addCommand(c, new net.minecraft.core.net.ICommandListener() {
            public void logInfo(String msg) { SwingUtilities.invokeLater(() -> echo(msg)); }
            public String getUsername() { return "OpenHost"; }
        });
    }

    void prefill(String t) {
        input.setText(t);
        input.setCaretPosition(t.length());
        input.requestFocusInWindow();
    }

    static long totalRam() {
        try {
            return ((com.sun.management.OperatingSystemMXBean) java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize();
        } catch (Throwable t) {
            return 0;
        }
    }

    static String gb(long bytes) {
        double g = bytes / (1024.0 * 1024 * 1024);
        return (g >= 10 || g == Math.rint(g) ? String.format(Locale.ROOT, "%.0f", g) : String.format(Locale.ROOT, "%.1f", g)) + " GB";
    }

    static java.util.List<String[]> memoryChoices(long ram) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        out.add(new String[] { ram > 0 ? "Auto (" + gb(ram / 4) + ")" : "Auto", "auto" });
        long top = ram > 0 ? ram - 2L * 1024 * 1024 * 1024 : 16L * 1024 * 1024 * 1024;
        for (int g : new int[] { 1, 2, 3, 4, 6, 8, 12, 16, 24, 32, 48, 64 })
            if (g == 1 || (long) g * 1024 * 1024 * 1024 <= top) out.add(new String[] { g + " GB", g + "G" });
        String cur = OpenHost.memoryValue(HostUi.read(OpenHost.MEMORY_KEY, "auto"));
        boolean listed = cur == null;
        for (String[] c : out) if (c[1].equalsIgnoreCase(cur)) listed = true;
        if (!listed) out.add(new String[] { cur.replace("G", " GB").replace("M", " MB"), cur });
        return out;
    }

    void askToRestart() {
        MinecraftServer s = MinecraftServer.getInstance();
        if (s == null || stopping) return;
        int n = s.playerList == null ? 0 : s.playerList.playerEntities.size();
        String live = ServerRoom.get().liveCode;
        String msg = "<html>Restart the server now? The world is saved first."
                + (n > 0 ? "<br>" + n + (n == 1 ? " player is" : " players are") + " on. They can join again in a minute." : "")
                + (live != null ? "<br><span style='color:" + hex(dim()) + "'>The room code stays " + live + ".</span>" : "")
                + "</html>";
        if (!confirm("Restart", new Object[] { msg }, "Restart")) return;
        stopping = true;
        note("Restarting, saving the world first...");
        refresh();
        ServerRoom.restart(s);
    }

    void setPassword() {
        javax.swing.JPasswordField f = new javax.swing.JPasswordField(18);
        Object[] msg = { "<html><div style='text-align:center'>Players type this once when they join (OpenHouse remembers it).<br>"
                + "<span style='color:" + hex(dim()) + "'>Anyone already on stays.</span></div></html>", f };
        SwingUtilities.invokeLater(f::requestFocusInWindow);
        boolean ok = confirm("Server password", msg, "Set");
        String pw = new String(f.getPassword());
        if (!ok || pw.isEmpty()) return;
        ServerRoom.get().setPassword(pw);
        ServerRoom.LOG.info("the server password was changed");
        note("Password set. Players type it once when they join; anyone already on stays.");
        refresh();
    }

    void editWhitelist() {
        ServerRoom room = ServerRoom.get();
        java.util.List<String> had = room.whitelisted();
        javax.swing.JTextArea a = new javax.swing.JTextArea(String.join("\n", had), 10, 18);
        a.setFont(Laf.text(Font.PLAIN, 13));
        a.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        Object[] msg = { "Player names, one per line", new JScrollPane(a) };
        if (!confirm("Whitelist", msg, "Save")) return;
        java.util.LinkedHashSet<String> want = new java.util.LinkedHashSet<>();
        java.util.List<String> bad = new java.util.ArrayList<>();
        for (String n : a.getText().split("[\\s,]+")) {
            if (n.isEmpty()) continue;
            if (RoomCommand.validName(n)) want.add(n.toLowerCase(Locale.ROOT)); else bad.add(n);
        }
        int added = 0, removed = 0;
        for (String n : had) if (!want.contains(n) && room.whitelistRemove(n)) removed++;
        for (String n : want) if (room.whitelistAdd(n)) added++;
        note("Whitelist: " + added + " added, " + removed + " removed, " + room.whitelisted().size() + " on it."
                + (room.whitelist ? "" : " (It's off: Settings, Whitelist only.)")
                + (bad.isEmpty() ? "" : " Not names: " + String.join(", ", bad)));
    }

    void changeCode() {
        String cur = ServerRoom.get().liveCode;
        Object v = askText("Room code",
                "<html><div style='text-align:center'>A code of your own: " + openhouse.Rtc.PICKED_RULE + ".<br>"
                        + "<span style='color:" + hex(dim()) + "'>If another server already uses it, you'll be told here.</span></div></html>",
                cur != null && openhouse.Rtc.isPicked(cur) ? cur : "");
        if (v == null) return;
        String c = openhouse.Rtc.normalizeCode(v.toString());
        if (c == null || !openhouse.Rtc.isPicked(c)) {
            JButton ok = new JButton("OK");
            ask("Room code", new Object[] { "That can't be a room code. Use " + openhouse.Rtc.PICKED_RULE + ", like MYWORLD." }, new JButton[] { ok }, ok);
            return;
        }
        run("oh set " + c);
    }

    void askToStop() {
        MinecraftServer s = MinecraftServer.getInstance();
        int n = s == null ? 0 : s.playerList.playerEntities.size();
        String msg = stopping ? "Still saving the world. Force stop without waiting for it?"
                : n > 0 ? "Stop the server? " + n + (n == 1 ? " player is" : " players are") + " on. The world is saved first."
                : "Stop the server? The world is saved first.";

        JButton save = solidRed(new JButton("Stop & save"), 0xEF5350);
        JButton force = new JButton("Force stop");
        solidRed(force, 0x991B1B);
        force.setToolTipText("Close right now without saving the world");
        JButton cancel = new JButton(stopping ? "Keep waiting" : "Cancel");
        int[] choice = { 0 };
        int k = ask("Stop", new Object[] { msg }, stopping ? new JButton[] { force, cancel } : new JButton[] { save, force, cancel }, stopping ? cancel : save);
        JButton hit = k < 0 ? cancel : (stopping ? new JButton[] { force, cancel } : new JButton[] { save, force, cancel })[k];
        choice[0] = hit == save ? 1 : hit == force ? 2 : 0;
        if (choice[0] == 2) {
            ServerRoom.LOG.warn("Force stop - closing without saving the world");

            Runtime.getRuntime().halt(0);
        }
        if (choice[0] != 1) return;
        stopping = true;
        refresh();
        Thread t = new Thread(() -> {
            if (s != null) {
                s.initiateShutdown();
                while (!s.serverStopped) { try { Thread.sleep(100); } catch (InterruptedException ignored) { } }
            }
            System.exit(0);
        }, "OpenHost window stop");
        t.setDaemon(true);
        t.start();
    }
    volatile boolean stopping;

    JPopupMenu playerMenu(String name) {
        JPopupMenu m = new JPopupMenu();
        m.setBackground(box());
        m.add(item("Message…", () -> prefill("msg " + name + " ")));
        m.add(item("Give…", () -> prefill("give " + name + " ")));
        m.add(item("Teleport to…", () -> prefill("tp " + name + " ")));
        m.add(item("Teleport to spawn", () -> run("tp " + name + " spawn")));
        JMenu gm = new JMenu("Game mode") {
            @Override protected void paintComponent(Graphics g) { menuRow(g, this, isSelected(), true); }
            @Override public Dimension getPreferredSize() { return menuSize(this, true); }
        };
        for (String mode : new String[] { "survival", "creative" }) gm.add(item(Character.toUpperCase(mode.charAt(0)) + mode.substring(1), () -> run("gamemode " + mode + " " + name)));
        m.add(gm);

        m.add(item("Heal", () -> run("heal " + name + " 32768")));
        m.add(menuLine());

        JMenuItem op = item("Make op", () -> run("op " + name));
        op.setToolTipText("Full control over themselves only, until they leave");
        m.add(op);
        JMenuItem sup = item("Make super op", () -> run("superop " + name));
        sup.setToolTipText("Control over the world and everyone. Stays.");
        m.add(sup);
        m.add(item("Remove op", () -> run("deop " + name)));
        m.add(item("Add to whitelist", () -> run("oh whitelist add " + name)));
        m.add(menuLine());
        m.add(danger(item("Kick…", () -> {
            String why = askText("Kick", "Kick " + name + "? A reason, if you like", "");
            if (why != null) run(why.trim().isEmpty() ? "kick " + name : "oh kick " + name + " " + why.trim());
        })));
        m.add(danger(item("Ban…", () -> {
            if (confirm("Ban", new Object[] { "Ban " + name + "?" }, "Ban")) run("ban username " + name);
        })));
        return m;
    }

    static JMenuItem item(String label, Runnable r) {
        JMenuItem i = new JMenuItem(label) {
            @Override protected void paintComponent(Graphics g) { menuRow(g, this, isArmed() || isSelected(), false); }
            @Override public Dimension getPreferredSize() { return menuSize(this, false); }
        };
        i.addActionListener(e -> r.run());
        return i;
    }

    static boolean stray_hooked;

    static boolean stray_key(KeyEvent e) {
        HostWindow w = current;
        if (w == null || e.getID() != KeyEvent.KEY_TYPED) return false;
        char ch = e.getKeyChar();

        if (ch == KeyEvent.CHAR_UNDEFINED || ch <= ' ' || ch == 127) return false;
        if ((e.getModifiersEx() & (KeyEvent.CTRL_DOWN_MASK | KeyEvent.ALT_DOWN_MASK | KeyEvent.META_DOWN_MASK)) != 0) return false;
        Component c = e.getComponent();
        if (c == null || (c != w.frame && SwingUtilities.getWindowAncestor(c) != w.frame)) return false;
        if (c instanceof javax.swing.text.JTextComponent && ((javax.swing.text.JTextComponent) c).isEditable()) return false;
        if (SwingUtilities.getAncestorOfClass(javax.swing.JSpinner.class, c) != null || SwingUtilities.getAncestorOfClass(javax.swing.JComboBox.class, c) != null) return false;
        if (javax.swing.MenuSelectionManager.defaultManager().getSelectedPath().length > 0) return false;
        if (!w.input.isShowing() || !w.input.isEditable()) return false;
        w.input.requestFocusInWindow();
        w.input.setCaretPosition(w.input.getDocument().getLength());
        w.input.replaceSelection(String.valueOf(ch));
        return true;
    }

    static final String[][] LOOKS = { { "auto", "Auto" }, { "none", "OpenHouse" }, { "christmas", "Christmas" }, { "halloween", "Halloween" },
            { "newyear", "New Year" }, { "valentine", "Valentine's" }, { "stpatricks", "St Patrick's" }, { "easter", "Easter" }, { "thanksgiving", "Thanksgiving" } };

    JPopupMenu lookMenu(JButton btn) {
        JPopupMenu m = new JPopupMenu();
        m.setBackground(box());
        String cur = HostUi.read("openhost-look", "auto").trim().toLowerCase(Locale.ROOT);
        m.add(item("BTA", () -> HostUi.switchTo("classic", null)));
        m.add(menuLine());
        for (int i = 0; i < LOOKS.length; i++) {
            String k = LOOKS[i][0], nm = LOOKS[i][1];
            JMenuItem it = item(nm, () -> { HostUi.save("modern"); set_look(k); btn.setText(look_name()); });
            if (k.equals(cur)) it.putClientProperty("current", true);
            m.add(it);
            if (i == 1) m.add(menuLine());
        }
        m.add(menuLine());
        m.add(colorBox(cur));
        return m;
    }

    static String look_name() {
        String cur = HostUi.read("openhost-look", "auto").trim().toLowerCase(Locale.ROOT);
        for (String[] l : LOOKS) if (l[0].equals(cur)) return l[1];
        return cur.startsWith("#") ? "Own colour" : "Auto";
    }

    JComponent colorBox(String cur) {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(4, 14, 10, 14));
        Color now = cur.startsWith("#") ? parseColor(cur) : null;
        JTextField f = new JTextField(now == null ? "" : hex(now), 9);
        f.putClientProperty("JTextField.placeholderText", "Hex or RGB");
        JComponent sw = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Color c = parseColor(f.getText());
                g.setColor(c != null ? c : box());
                g.fillRect(UNIT, UNIT, getWidth() - 2 * UNIT, getHeight() - 2 * UNIT);
                Px.paint_edge(g, 0, 0, getWidth(), getHeight(), edge());
                if (c == null && !f.getText().trim().isEmpty()) { g.setColor(bad()); g.fillRect(getWidth() / 2 - UNIT / 2, getHeight() / 2 - 3 * UNIT, UNIT, 4 * UNIT); g.fillRect(getWidth() / 2 - UNIT / 2, getHeight() / 2 + 2 * UNIT, UNIT, UNIT); }
            }
        };
        sw.setPreferredSize(new Dimension(26, 26));
        f.getDocument().addDocumentListener(onChange(sw::repaint));
        f.addActionListener(e -> {
            Color c = parseColor(f.getText());
            if (c == null) return;
            javax.swing.MenuSelectionManager.defaultManager().clearSelectedPath();
            HostUi.save("modern");
            set_look(hex(c));
        });
        p.add(f, BorderLayout.CENTER);
        p.add(sw, BorderLayout.EAST);
        if (cur.startsWith("#")) p.putClientProperty("current", true);
        return p;
    }

    static Color parseColor(String s) {
        s = s.trim().toLowerCase(Locale.ROOT);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(?:rgb\\s*\\(?)?\\s*(\\d{1,3})\\D+(\\d{1,3})\\D+(\\d{1,3})\\s*\\)?$").matcher(s);
        if (m.find()) {
            int r = Integer.parseInt(m.group(1)), g = Integer.parseInt(m.group(2)), b = Integer.parseInt(m.group(3));
            return r > 255 || g > 255 || b > 255 ? null : new Color(r, g, b);
        }
        String h = s.startsWith("#") ? s.substring(1) : s;
        if (h.matches("[0-9a-f]{6}")) return new Color(Integer.parseInt(h, 16));
        if (h.matches("[0-9a-f]{3}")) return new Color(Integer.parseInt("" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2), 16));
        return null;
    }

    JButton look_btn;

    void set_look(String v) {
        int oa = TWINS[0][0], od = TWINS[0][1];
        HostUi.write("openhost-look", v);
        if (look_btn != null) look_btn.setText(look_name());
        Season.NOW = Season.pick();
        TWINS[0][0] = Season.NOW != null ? Season.NOW.accent : 0xF2A541;
        TWINS[0][1] = Season.NOW != null ? Season.NOW.deep : 0xC2610C;
        remap(frame.getContentPane(), oa, od);
        if (Laf.flat) try { Laf.setup(); } catch (Throwable ignored) { }
        Image ic = icon();
        if (ic != null) { LOGO[0] = ic; frame.setIconImages(icons(ic)); }
        recolor();
        frame.getContentPane().repaint();
    }

    static void remap(Component c, int oa, int od) {
        if (c.isForegroundSet() && c.getForeground() != null) {
            int rgb = c.getForeground().getRGB() & 0xFFFFFF;
            if (rgb == oa) c.setForeground(new Color(TWINS[0][0]));
            else if (rgb == od) c.setForeground(new Color(TWINS[0][1]));
        }
        if (c instanceof java.awt.Container) for (Component k : ((java.awt.Container) c).getComponents()) remap(k, oa, od);
    }

    int ask(String title, Object[] body, JButton[] buttons, JButton dflt) {
        javax.swing.JDialog d = new javax.swing.JDialog(frame, title, true);
        d.setUndecorated(true);
        int[] pick = { -1 };
        JPanel outer = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(bg());
                g2.fillRect(0, 0, getWidth(), getHeight());
                paint_frame(g2, getWidth(), getHeight());
            }
        };
        outer.setBorder(BorderFactory.createEmptyBorder(RING, RING, RING + 14, RING));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setPreferredSize(new Dimension(10, 30));
        JLabel t = caps(title, 11);
        t.setForeground(accent());
        t.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        top.add(t, BorderLayout.CENTER);
        JButton x = glyph(new String[] { "#...#", ".#.#.", "..#..", ".#.#.", "#...#" }, true, d::dispose);
        JPanel xw = new JPanel(new BorderLayout());
        xw.setOpaque(false);
        xw.setBorder(BorderFactory.createEmptyBorder(UNIT, 0, 0, UNIT * 2));
        xw.add(x);
        top.add(xw, BorderLayout.EAST);
        MouseAdapter drag = new MouseAdapter() {
            Point grab;
            @Override public void mousePressed(MouseEvent e) { grab = e.getLocationOnScreen(); grab.translate(-d.getX(), -d.getY()); }
            @Override public void mouseDragged(MouseEvent e) { if (grab != null) d.setLocation(e.getXOnScreen() - grab.x, e.getYOnScreen() - grab.y); }
        };
        top.addMouseListener(drag);
        top.addMouseMotionListener(drag);
        outer.add(top, BorderLayout.NORTH);

        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        mid.setBorder(BorderFactory.createEmptyBorder(10, 22, 16, 22));
        for (Object o : body) {
            JComponent c;
            if (o instanceof JComponent) c = (JComponent) o;
            else {
                String sv = String.valueOf(o);

                if (sv.startsWith("<html>") && !sv.contains("text-align")) sv = "<html><div style='text-align:center'>" + sv.substring(6);
                JLabel l = new JLabel(sv);
                l.setFont(Laf.ui(Font.PLAIN, 13));
                c = l;
            }
            c.setAlignmentX(0.5f);
            if (c instanceof JLabel) ((JLabel) c).setHorizontalAlignment(JLabel.CENTER);
            if (mid.getComponentCount() > 0) mid.add(Box.createVerticalStrut(10));
            mid.add(c);
        }
        outer.add(mid, BorderLayout.CENTER);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        row.setOpaque(false);
        for (int i = 0; i < buttons.length; i++) {
            int k = i;
            buttons[i].addActionListener(e -> { pick[0] = k; d.dispose(); });
            hand(buttons[i]);
            row.add(buttons[i]);
        }
        outer.add(row, BorderLayout.SOUTH);
        d.setContentPane(outer);
        if (dflt != null) d.getRootPane().setDefaultButton(dflt);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setSize(Math.max(d.getWidth(), 340), d.getHeight());
        d.setLocationRelativeTo(frame);
        try {
            if (GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                    .isWindowTranslucencySupported(java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT))
                d.setShape(notch(0, 0, d.getWidth(), d.getHeight(), NOTCH));
        } catch (Throwable ignored) { }
        d.setVisible(true);
        return pick[0];
    }

    boolean confirm(String title, Object[] body, String yes) {
        JButton ok = new JButton(yes);
        return ask(title, body, new JButton[] { ok, new JButton("Cancel") }, ok) == 0;
    }

    String askText(String title, Object msg, String now) {
        JTextField f = new JTextField(now, 18);
        SwingUtilities.invokeLater(f::requestFocusInWindow);
        JButton ok = new JButton("OK");
        return ask(title, new Object[] { msg, f }, new JButton[] { ok, new JButton("Cancel") }, ok) == 0 ? f.getText() : null;
    }

    static final class ModRow {
        final String name, version;
        File file;
        final boolean loaded, mine;
        String pending;
        ModRow(String name, String version, File file, boolean loaded, boolean mine) {
            this.name = name; this.version = version; this.file = file; this.loaded = loaded; this.mine = mine;
        }
    }

    final DefaultListModel<ModRow> mods = new DefaultListModel<>();
    final JList<ModRow> modList = new JList<>(mods);

    static File serverDir() {
        try { return FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().toFile(); } catch (Throwable t) { return new File(".").getAbsoluteFile(); }
    }

    static File modsDir() { return new File(serverDir(), "mods"); }

    void loadMods() {
        List<ModRow> rows = new ArrayList<>();
        java.nio.file.Path dir = modsDir().toPath().toAbsolutePath().normalize();
        try {
            for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
                String id = m.getMetadata().getId();
                if (id.equals("java") || id.equals("minecraft") || id.equals("fabricloader") || id.equals("mixinextras")) continue;
                File f = null;
                try {
                    if (m.getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH)
                        for (java.nio.file.Path x : m.getOrigin().getPaths()) {
                            java.nio.file.Path n = x.toAbsolutePath().normalize();
                            if (dir.equals(n.getParent()) && n.getFileName().toString().endsWith(".jar")) f = n.toFile();
                        }
                } catch (Throwable ignored) { }
                rows.add(new ModRow(m.getMetadata().getName(), m.getMetadata().getVersion().getFriendlyString(), f, true, id.equals("openhouse")));
            }
        } catch (Throwable ignored) { }
        File[] off = modsDir().listFiles((d, n) -> n.endsWith(".jar.disabled"));
        if (off != null) for (File f : off) rows.add(new ModRow(f.getName().substring(0, f.getName().length() - ".jar.disabled".length()), "", f, false, false));
        rows.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        mods.clear();
        for (ModRow r : rows) mods.addElement(r);
    }

    int loadedMods() {
        int n = 0;
        for (int i = 0; i < mods.size(); i++) if (mods.get(i).loaded) n++;
        return n;
    }

    JPopupMenu modMenu(ModRow r) {
        JPopupMenu m = new JPopupMenu();
        m.setBackground(box());
        if (r != null && r.file != null && !r.mine) {
            if (r.pending != null) m.add(item("Undo", () -> undoMod(r)));
            else {
                m.add(item(r.loaded ? "Turn off" : "Turn on", () -> { if (r.loaded) modOff(r); else modOn(r); }));
                m.add(danger(item("Remove…", () -> modAway(r))));
            }
            m.add(menuLine());
        }
        m.add(item("Open mods folder", () -> {
            try { java.awt.Desktop.getDesktop().open(modsDir()); } catch (Throwable t) { note("Couldn't open " + modsDir() + "."); }
        }));
        boolean waiting = false;
        for (int i = 0; i < mods.size(); i++) waiting |= mods.get(i).pending != null;
        if (waiting) m.add(item("Restart now", this::askToRestart));
        return m;
    }

    void modOff(ModRow r) {
        File to = new File(r.file.getPath() + ".disabled");
        if (!r.file.renameTo(to)) queue("off " + r.file.getName(), true);
        r.pending = "off";
        note(r.name + " is off from the next start.");
        modList.repaint();
    }

    void modOn(ModRow r) {
        File to = new File(r.file.getPath().substring(0, r.file.getPath().length() - ".disabled".length()));
        if (!r.file.renameTo(to)) { note("Couldn't turn " + r.name + " on: " + r.file.getName() + " is in use."); return; }
        r.file = to;
        r.pending = "on";
        note(r.name + " is on from the next start.");
        modList.repaint();
    }

    void modAway(ModRow r) {
        if (!confirm("Remove", new Object[] { "Remove " + r.name + "? It's kept in openhouse/removed-mods." }, "Remove")) return;
        File bin = new File(serverDir(), "openhouse/removed-mods");
        bin.mkdirs();
        try {
            java.nio.file.Files.move(r.file.toPath(), new File(bin, r.file.getName()).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) {
            if (!r.loaded) { note("Couldn't remove " + r.name + ": " + e.getMessage()); return; }
            queue("away " + r.file.getName(), true);
        }
        r.pending = "away";
        note(r.name + " is gone from the next start.");
        modList.repaint();
    }

    void undoMod(ModRow r) {
        String p = r.pending;
        File off = new File(r.file.getPath() + ".disabled"), away = new File(serverDir(), "openhouse/removed-mods/" + r.file.getName());
        if (p.equals("off")) { if (off.isFile() && !r.file.exists()) off.renameTo(r.file); else queue("off " + r.file.getName(), false); }
        else if (p.equals("on")) {
            File back = new File(r.file.getPath() + ".disabled");
            if (!r.file.renameTo(back)) { note("Couldn't undo: " + r.file.getName() + " is in use."); return; }
            r.file = back;
        } else if (p.equals("away")) {
            if (away.isFile() && !r.file.exists()) {
                try { java.nio.file.Files.move(away.toPath(), r.file.toPath()); } catch (java.io.IOException e) { note("Couldn't put " + r.name + " back: " + e.getMessage()); return; }
            } else queue("away " + r.file.getName(), false);
        }
        r.pending = null;
        note(r.name + " stays as it was.");
        modList.repaint();
    }

    static void queue(String line, boolean add) {
        File f = new File(serverDir(), "openhouse/mod-changes.txt");
        try {
            f.getParentFile().mkdirs();
            if (add) {
                java.nio.file.Files.write(f.toPath(), (line + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                return;
            }
            if (!f.isFile()) return;
            List<String> keep = new ArrayList<>();
            for (String l : java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8)) if (!l.trim().equals(line)) keep.add(l);
            java.nio.file.Files.write(f.toPath(), keep, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            ServerRoom.LOG.warn("couldn't write {}: {}", f, e.toString());
        }
    }

    static JMenuItem danger(JMenuItem i) {
        i.putClientProperty("danger", true);
        return i;
    }

    static void menuRow(Graphics g, javax.swing.AbstractButton b, boolean hot, boolean sub) {
        Graphics2D g2 = (Graphics2D) g.create();
        int w = b.getWidth(), h = b.getHeight();
        Color under = b.getParent() != null ? b.getParent().getBackground() : box();
        g2.setColor(under);
        g2.fillRect(0, 0, w, h);
        if (hot) {
            Rectangle r = new Rectangle(UNIT * 2, 1, w - UNIT * 4, h - 2);
            g2.setColor(hoverTint());
            g2.fillRect(r.x, r.y, r.width, r.height);
            Px.cut(g2, r, under);
        }
        boolean danger = Boolean.TRUE.equals(b.getClientProperty("danger")), cur = Boolean.TRUE.equals(b.getClientProperty("current"));
        if (cur) { g2.setColor(accent()); g2.fillRect(7, h / 2 - UNIT / 2, UNIT, UNIT); }
        g2.setColor(hot || cur ? accent() : danger ? bad() : UIManager.getColor("MenuItem.foreground"));
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(b.getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(b.getText(), 16, (h + fm.getAscent() - fm.getDescent()) / 2);
        if (sub) {
            String[] chev = { "#..", ".#.", "..#", ".#.", "#.." };
            int x0 = w - 16 - 3 * UNIT, y0 = (h - 5 * UNIT) / 2;
            for (int y = 0; y < 5; y++) for (int x = 0; x < 3; x++) if (chev[y].charAt(x) == '#') g2.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
        }
        g2.dispose();
    }

    static Dimension menuSize(javax.swing.AbstractButton b, boolean sub) {
        FontMetrics fm = b.getFontMetrics(b.getFont());
        return new Dimension(Math.max(150, fm.stringWidth(b.getText()) + 32 + (sub ? 24 : 0)), 28);
    }

    static JComponent menuLine() {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(edge());
                g.fillRect(UNIT * 2, getHeight() / 2 - 1, getWidth() - UNIT * 4, UNIT);
            }
        };
        c.setPreferredSize(new Dimension(10, 10));
        return c;
    }

    void refresh() {
        MinecraftServer s = MinecraftServer.getInstance();
        ServerRoom room = ServerRoom.get();

        boolean up = s != null && TICKS.get() > 0 && !s.serverStopped;
        if (up && !wasUp) suggest.schedule();
        wasUp = up;
        String st = stopping || (s != null && s.serverStopped) ? "Stopping…" : up ? "Online" : "Starting…";
        Color sc = stopping ? warn() : up ? ok() : info();
        status.setText(st);
        status.setForeground(sc);

        String live = room.liveCode, taken = room.takenCode;
        if (!room.enabled) { code.setText("off"); codeNote.setText("room codes are off"); }
        else if (taken != null && live == null) { code.setText(taken); code.setForeground(bad()); codeNote.setText("taken by another server, change it"); }

        else if (live != null) { code.setText(live); code.setForeground(accent()); codeNote.setText(""); }
        else { code.setText("…"); code.setForeground(accent()); codeNote.setText(up ? "registering…" : " "); }
        frame.setTitle(live != null ? "OpenHost · " + live : "OpenHost");

        pwState.setText(room.password.isEmpty() ? "None" : "Set, players need it");
        pwState.setForeground(room.password.isEmpty() ? dim() : ok());
        boolean settled = System.currentTimeMillis() - boxes_touched > 3000;
        if (settled && whitelistBox.isSelected() != room.whitelist) whitelistBox.setSelected(room.whitelist);
        if (settled && publicBox.isSelected() != room.pub) publicBox.setSelected(room.pub);
        boolean loc = LocatorCommand.rule_on(MinecraftServer.getInstance());
        if (settled && locatorBox.isSelected() != loc) locatorBox.setSelected(loc);

        long now = System.currentTimeMillis(), ticks = TICKS.get();
        if (ticks > 0 && firstTickAt == 0) firstTickAt = now;
        tickSamples.addLast(new long[] { now, ticks });
        while (tickSamples.size() > 6) tickSamples.removeFirst();
        long[] old = tickSamples.peekFirst();
        double tps = now > old[0] ? Math.min(20.0, (ticks - old[1]) * 1000.0 / (now - old[0])) : 20.0;

        boolean steady = firstTickAt > 0 && now - firstTickAt > 8000;
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        chipTps.setText(up && steady ? String.format(Locale.ROOT, "TPS %.1f", tps) : "TPS –");
        chipTps.setForeground(!up || !steady ? dim() : tps >= 18 ? ok() : tps >= 12 ? warn() : bad());

        double full = max > 0 ? (double) used / max : 0;
        Color uc = full < 0.5 ? ok() : full < 0.8 ? warn() : bad();
        chipMem.set(String.valueOf(used), uc, " / " + max + " MB");
        long secs = (now - STARTED) / 1000;
        chipUp.setText(String.format(Locale.ROOT, "%d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60));

        List<PlayerRow> rows = new ArrayList<>();
        if (s != null) {
            try {
                for (PlayerServer p : new ArrayList<>(s.playerList.playerEntities)) rows.add(new PlayerRow(p));
            } catch (Throwable ignored) { }
        }
        chipPlayers.setText(rows.size() + (rows.size() == 1 ? " player" : " players"));
        String sel = playerList.getSelectedValue() == null ? null : playerList.getSelectedValue().name;
        boolean same = rows.size() == players.size();
        for (int i = 0; same && i < rows.size(); i++) same = rows.get(i).equals(players.get(i));
        if (!same) {
            players.clear();
            for (PlayerRow r : rows) players.addElement(r);
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).name.equals(sel)) playerList.setSelectedIndex(i);
        }
        side.setTitleAt(0, "PLAYERS " + rows.size());
        ((java.awt.CardLayout) playerCards.getLayout()).show(playerCards, rows.isEmpty() ? "empty" : "list");
    }

    static final class PlayerRow {
        final String name;
        String detail;
        int color;
        java.util.UUID uuid;
        PlayerRow(PlayerServer p) {
            name = p.username;
            color = BTA_CHAT[(p.chatColor != 0 ? p.chatColor : openhouse.mod.NameColor.code_of(p.username)) & 15];
            uuid = p.uuid;
            String mode = "";
            try { mode = p.gamemode == null ? "" : LazyCommands.shortName(p.gamemode.getId()); } catch (Throwable ignored) { }
            String dim = p.dimension == 0 ? "Overworld" : p.dimension == 1 ? "Nether" : "dimension " + p.dimension;
            detail = (mode.isEmpty() ? "" : mode + " · ") + dim + String.format(Locale.ROOT, " · %d %d %d", (int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z))
                    + " · " + p.getHealth() + " HP";
            String net = NetTags.plain(p);
            if (!net.isEmpty()) detail += " · " + net;
        }
        @Override public boolean equals(Object o) { return o instanceof PlayerRow && ((PlayerRow) o).name.equals(name) && ((PlayerRow) o).detail.equals(detail) && ((PlayerRow) o).color == color; }
        @Override public int hashCode() { return name.hashCode(); }
    }

    static final int[] BTA_CHAT = { 0xFFFFFF, 0xFFAA00, 0xFC26A3, 0x5ED2FF, 0xFFF152, 0x65EA13, 0xFF7FEC, 0x6E6E6E,
            0xB3B3B3, 0x09A0AE, 0x7824FF, 0x0D4DFF, 0x8F5224, 0x268217, 0xE82020, 0x303030 };

    static Color readable(int rgb) {
        Color c = new Color(rgb);
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        if (Laf.dark) return hsb[2] < 0.55f ? Color.getHSBColor(hsb[0], hsb[1], 0.7f) : c;
        return hsb[2] > 0.6f ? Color.getHSBColor(hsb[0], Math.max(hsb[1], 0.6f), 0.55f) : c;
    }

    static final class Faces {
        static final java.util.Map<String, Object> got = new java.util.concurrent.ConcurrentHashMap<>();
        static final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "OpenHost faces");
            t.setDaemon(true);
            return t;
        });
        static final Object FETCHING = new Object();

        static Image get(String name, java.util.UUID uuid) {
            String k = name.toLowerCase(Locale.ROOT);
            Object v = got.get(k);
            if (v instanceof Image) return (Image) v;
            if (v == FETCHING || (v instanceof Long && System.currentTimeMillis() - (Long) v < 300_000)) return def();
            got.put(k, FETCHING);
            pool.execute(() -> {
                Image img = null;
                try { img = fetch(name, uuid); } catch (Throwable ignored) { }
                got.put(k, img != null ? img : (Object) System.currentTimeMillis());
                if (img != null) repaint();
            });
            return def();
        }

        static void repaint() { SwingUtilities.invokeLater(() -> { HostWindow w = current; if (w != null) w.playerList.repaint(); }); }

        static final String STEVE = "https://textures.minecraft.net/texture/31f477eb1a7beee631c2ca64d06f8f68fa93a3386d04452ab27f43acdf1b60cb";
        static volatile Image def;
        static boolean def_tried;

        static Image def() {
            if (def != null || def_tried) return def;
            def_tried = true;
            pool.execute(() -> {
                try (java.io.InputStream in = HostWindow.class.getResourceAsStream("/assets/minecraft/textures/entity/char/0.png")) {
                    java.awt.image.BufferedImage skin = in != null ? javax.imageio.ImageIO.read(in) : null;
                    if (skin == null) skin = javax.imageio.ImageIO.read(new java.net.URL(STEVE));
                    def = face(skin);
                } catch (Throwable ignored) { }
                if (def != null) repaint();
            });
            return null;
        }

        static Image face(java.awt.image.BufferedImage skin) {
            if (skin == null || skin.getWidth() < 64) return null;
            java.awt.image.BufferedImage face = new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = face.createGraphics();
            g.drawImage(skin.getSubimage(8, 8, 8, 8), 0, 0, null);
            g.drawImage(skin.getSubimage(40, 8, 8, 8), 0, 0, null);
            g.dispose();
            return face;
        }

        static String http(String url) throws java.io.IOException {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            if (c.getResponseCode() != 200) return null;
            try (java.io.InputStream in = c.getInputStream()) { return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
        }

        static String pick(String json, String re) {
            if (json == null) return null;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(re).matcher(json);
            return m.find() ? m.group(1) : null;
        }

        static Image fetch(String name, java.util.UUID uuid) throws java.io.IOException {

            String id = uuid != null && uuid.version() == 4 ? uuid.toString().replace("-", "")
                    : pick(http("https://api.minecraftservices.com/minecraft/profile/lookup/name/" + name), "\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
            if (id == null) return null;
            String b64 = pick(http("https://sessionserver.mojang.com/session/minecraft/profile/" + id), "\"value\"\\s*:\\s*\"([A-Za-z0-9+/=]+)\"");
            if (b64 == null) return null;
            String tex = new String(java.util.Base64.getDecoder().decode(b64), java.nio.charset.StandardCharsets.UTF_8);
            String url = pick(tex, "\"SKIN\"\\s*:\\s*\\{\\s*\"url\"\\s*:\\s*\"([^\"]+)\"");
            if (url == null) return null;
            return face(javax.imageio.ImageIO.read(new java.net.URL(url.replace("http://", "https://"))));
        }
    }

    static void hoverRows(JList<?> l) {
        MouseAdapter m = new MouseAdapter() {
            void at(int i) { if (hot_row(l) != i) { l.putClientProperty("hot", i); l.repaint(); } if (i >= 0) Unstick.lit(l); }
            @Override public void mouseMoved(MouseEvent e) {
                int i = l.locationToIndex(e.getPoint());
                at(i >= 0 && l.getCellBounds(i, i).contains(e.getPoint()) ? i : -1);
            }
            @Override public void mouseExited(MouseEvent e) { at(-1); }
        };
        l.addMouseListener(m);
        l.addMouseMotionListener(m);
    }

    static int hot_row(JList<?> l) { Object v = l.getClientProperty("hot"); return v instanceof Integer ? (Integer) v : -1; }

    static Color rowHover() { return Laf.dark ? mix(accentFill(), box(), 0.06f) : mix(accentFill(), Color.WHITE, 0.1f); }

    static final class PlayerCell extends JPanel implements javax.swing.ListCellRenderer<PlayerRow> {
        PlayerRow row;
        boolean selected, hot;
        PlayerCell() { setPreferredSize(new Dimension(10, 48)); }
        public Component getListCellRendererComponent(JList<? extends PlayerRow> l, PlayerRow v, int i, boolean s, boolean f) {
            row = v;
            selected = s;
            hot = !s && hot_row(l) == i;
            setBackground(s ? l.getSelectionBackground() : hot ? rowHover() : l.getBackground());
            return this;
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (hot) Px.cut(g, new Rectangle(0, 0, getWidth(), getHeight()), box());
            if (row == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (selected) { g2.setColor(accentFill()); g2.fillRect(0, 0, 2, getHeight()); }
            Color own = readable(row.color);
            Image face = Faces.get(row.name, row.uuid);
            if (face != null) {

                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.drawImage(face, 12, 8, 32, 32, null);
            } else {

                g2.setColor(own.darker());
                g2.fillRect(12, 8, 32, 32);
                g2.setColor(own.darker().darker());
                g2.fillRect(12, 36, 32, 4);
                g2.setColor(Color.WHITE);
                g2.setFont(Laf.ui(Font.BOLD, 15));
                String ini = row.name.isEmpty() ? "?" : row.name.substring(0, 1).toUpperCase(Locale.ROOT);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(ini, 28 - fm.stringWidth(ini) / 2, 22 + fm.getAscent() / 2 - 2);
            }
            g2.setColor(own);
            g2.setFont(Laf.ui(Font.BOLD, 13));
            g2.drawString(fit(g2, row.name, getWidth() - 66), 56, 22);
            g2.setColor(dim());
            g2.setFont(Laf.ui(Font.PLAIN, 11));
            g2.drawString(fit(g2, row.detail, getWidth() - 66), 56, 38);
            g2.dispose();
        }
    }

    static final class PxCheck implements javax.swing.Icon, javax.swing.plaf.UIResource {
        static final String[] TICK = { ".....", "....#", "...#.", "#.#..", ".#..." };
        public int getIconWidth() { return 9 * UNIT; }
        public int getIconHeight() { return 9 * UNIT; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            javax.swing.ButtonModel m = ((javax.swing.AbstractButton) c).getModel();
            boolean on = m.isSelected(), hot = c.isEnabled() && (m.isRollover() || m.isPressed());
            int w = 9 * UNIT;
            Color fill = !c.isEnabled() ? edge() : on ? (hot ? mix(accentFill(), Color.WHITE, 0.75f) : accentFill()) : box();
            g.setColor(fill);
            g.fillRect(x + UNIT, y, w - 2 * UNIT, w);
            g.fillRect(x, y + UNIT, w, w - 2 * UNIT);
            if (!on) Px.paint_edge(g, x, y, w, w, hot ? accentFill() : edge());
            else {
                g.setColor(bg());
                for (int r = 0; r < 5; r++) for (int k = 0; k < 5; k++) if (TICK[r].charAt(k) == '#') g.fillRect(x + (2 + k) * UNIT, y + (2 + r) * UNIT, UNIT, UNIT);
            }
        }
    }

    static javax.swing.ListCellRenderer<Object> comboRow() {
        return new javax.swing.ListCellRenderer<Object>() {
            boolean hot;
            final JLabel l = new JLabel() {
                @Override protected void paintComponent(Graphics g) {
                    if (hot) {
                        Rectangle r = new Rectangle(UNIT, 1, getWidth() - 2 * UNIT, getHeight() - 2);
                        g.setColor(hoverTint());
                        g.fillRect(r.x, r.y, r.width, r.height);
                        Px.cut(g, r, box());
                    }
                    super.paintComponent(g);
                }
            };
            public Component getListCellRendererComponent(JList<?> list, Object v, int i, boolean sel, boolean f) {
                hot = sel && i >= 0;
                l.setText(String.valueOf(v));
                l.setFont(Laf.ui(Font.PLAIN, 13));
                l.setForeground(hot ? accent() : list.getForeground());
                l.setOpaque(false);
                l.setBorder(i < 0 ? BorderFactory.createEmptyBorder(0, 2, 0, 0) : BorderFactory.createEmptyBorder(6, 12, 6, 12));
                return l;
            }
        };
    }

    static String fit(Graphics2D g, String s, int w) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= w) return s;
        int n = s.length();
        while (n > 0 && fm.stringWidth(s.substring(0, n) + "…") > w) n--;
        return s.substring(0, n) + "…";
    }

    static class Px extends javax.swing.border.AbstractBorder implements javax.swing.plaf.UIResource {
        final int pad_v, pad_h;
        Px(int pad_v, int pad_h) { this.pad_v = pad_v; this.pad_h = pad_h; }
        @Override public java.awt.Insets getBorderInsets(Component c, java.awt.Insets i) {
            i.set(2 + pad_v, 2 + pad_h, 2 + pad_v, 2 + pad_h);
            return i;
        }
        Color col(Component c) {
            if (!c.isEnabled()) return edge();
            if (c instanceof javax.swing.AbstractButton) {
                javax.swing.ButtonModel m = ((javax.swing.AbstractButton) c).getModel();
                Object tint = ((JComponent) c).getClientProperty("px.tint");
                if (tint instanceof Color) return m.isRollover() || m.isPressed() ? (Color) tint : mix((Color) tint, edge(), 0.55f);
                if (m.isRollover() || m.isPressed()) return accentFill();
                if (c.isBackgroundSet() && !(c.getBackground() instanceof javax.swing.plaf.UIResource)) return c.getBackground().darker();
                return edge();
            }

            Component f = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner();
            if (f != null && !(c instanceof JScrollPane) && SwingUtilities.isDescendingFrom(f, c)) return accentFill();
            return edge();
        }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            paint_edge(g, x, y, w, h, col(c));
            cut(g, new Rectangle(x, y, w, h), under(c));
        }

        static void cut(Graphics g, Rectangle r, Color under) {
            g.setColor(under);
            g.fillRect(r.x, r.y, UNIT, UNIT);
            g.fillRect(r.x + r.width - UNIT, r.y, UNIT, UNIT);
            g.fillRect(r.x, r.y + r.height - UNIT, UNIT, UNIT);
            g.fillRect(r.x + r.width - UNIT, r.y + r.height - UNIT, UNIT, UNIT);
        }

        static Color under(Component c) {
            for (Component p = c.getParent(); p != null; p = p.getParent()) {
                if (p instanceof WidthTracking) return box();
                if (p.isOpaque() && p.getBackground() != null) return p.getBackground();
            }
            return bg();
        }
        static void paint_edge(Graphics g, int x, int y, int w, int h, Color col) {
            g.setColor(col);
            g.fillRect(x + 2, y, w - 4, 2);
            g.fillRect(x + 2, y + h - 2, w - 4, 2);
            g.fillRect(x, y + 2, 2, h - 4);
            g.fillRect(x + w - 2, y + 2, 2, h - 4);
        }
    }

    static final int TAB_H = 34;

    static final class FilterField extends JTextField {
        static final String[] GLASS = { ".###...", "#...#..", "#...#..", "#...#..", ".####..", ".....#.", "......#" };
        boolean over, open;
        long touched;

        final JButton clear = glyph(new String[] { "#...#", ".#.#.", "..#..", ".#.#.", "#...#" }, false, () -> { setText(""); requestFocusInWindow(); });
        FilterField() {
            clear.setPreferredSize(new Dimension(32, 10));
            clear.setVisible(false);
            hand(clear);
            putClientProperty("JTextField.trailingComponent", clear);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { over = true; touch(); Unstick.lit(FilterField.this); }
                @Override public void mouseExited(MouseEvent e) { over = false; touch(); }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) { touch(); }
                @Override public void focusLost(java.awt.event.FocusEvent e) { changed(); }
            });
            getDocument().addDocumentListener(onChange(this::touch));

            new Timer(200, e -> {
                if (!open || over || !getText().isEmpty() || !isShowing()) return;
                java.awt.PointerInfo pi = java.awt.MouseInfo.getPointerInfo();
                boolean far = pi != null && Unstick.far(new Rectangle(getLocationOnScreen(), getSize()), pi.getLocation());
                if (!far && System.currentTimeMillis() - touched < 1000) return;
                open = false;
                if (hasFocus()) { HostWindow w = current; if (w != null) w.input.requestFocusInWindow(); }
                changed();
            }).start();
        }
        void touch() {
            touched = System.currentTimeMillis();
            if (over || hasFocus() || !getText().isEmpty()) open = true;
            changed();
        }
        boolean small() { return !open && getText().isEmpty(); }
        void changed() {
            clear.setVisible(!getText().isEmpty());
            revalidate();

            javax.swing.JRootPane rp = SwingUtilities.getRootPane(this);
            if (rp != null) rp.validate();
            repaint();
            if (getParent() != null) getParent().repaint();
        }
        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return small() ? new Dimension(d.height, d.height) : d;
        }
        @Override public Dimension getMinimumSize() { return small() ? getPreferredSize() : super.getMinimumSize(); }
        @Override protected void paintComponent(Graphics g) {
            if (!small()) { super.paintComponent(g); return; }
            g.setColor(box());
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(dim());
            int x0 = (getWidth() - 7 * UNIT) / 2, y0 = (getHeight() - 7 * UNIT) / 2;
            for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) if (GLASS[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
        }
    }

    static final class Unstick {
        static final int FAR = 80;
        static final java.util.Set<JComponent> lit = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        static final java.util.Set<javax.swing.JComboBox<?>> open = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

        static void lit(JComponent c) { lit.add(c); }

        static void start(JFrame f) {

            Toolkit.getDefaultToolkit().addAWTEventListener(e -> {
                if (e.getID() == MouseEvent.MOUSE_ENTERED && e.getSource() instanceof javax.swing.AbstractButton) lit((JComponent) e.getSource());
            }, java.awt.AWTEvent.MOUSE_EVENT_MASK);
            new Timer(120, e -> tick(false)).start();
            f.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override public void windowLostFocus(java.awt.event.WindowEvent e) {

                    if (e.getOppositeWindow() == null) tick(true);
                }
            });
        }

        static void tick(boolean all) {
            java.awt.PointerInfo pi = java.awt.MouseInfo.getPointerInfo();
            Point at = pi == null ? null : pi.getLocation();
            for (JComponent c : new ArrayList<>(lit)) {
                if (!all && c.isShowing() && c.getMousePosition() != null) continue;
                lit.remove(c);
                if (c instanceof javax.swing.AbstractButton) ((javax.swing.AbstractButton) c).getModel().setRollover(false);
                else if (c instanceof JList) { c.putClientProperty("hot", -1); c.repaint(); }
                else if (c instanceof PxTabs) { ((PxTabs) c).hot = -1; c.repaint(); }
                else if (c instanceof FilterField) { ((FilterField) c).over = false; ((FilterField) c).changed(); }
                else if (c instanceof CodeLabel) { ((CodeLabel) c).hot = false; c.repaint(); }
            }

            HostWindow w = current;
            Component fo = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner();
            if (w != null && fo != null && fo != w.input && fo != w.console && !(fo instanceof FilterField) && fo.isShowing()
                    && SwingUtilities.getWindowAncestor(fo) == w.frame) {
                Component box = fo;
                for (Component k = fo; k != null; k = k.getParent()) if (k instanceof javax.swing.JComboBox || k instanceof javax.swing.JSpinner) box = k;

                boolean listing = box instanceof javax.swing.JComboBox && ((javax.swing.JComboBox<?>) box).isPopupVisible()
                        || javax.swing.MenuSelectionManager.defaultManager().getSelectedPath().length > 0;
                if (!listing && (all || far(new Rectangle(box.getLocationOnScreen(), box.getSize()), at))) w.input.requestFocusInWindow();
            }

            javax.swing.MenuSelectionManager msm = javax.swing.MenuSelectionManager.defaultManager();
            Rectangle area = null;
            for (javax.swing.MenuElement m : msm.getSelectedPath()) {
                Component k = m.getComponent();
                if (k instanceof JPopupMenu && k.isShowing()) area = grow(area, new Rectangle(k.getLocationOnScreen(), k.getSize()));
            }
            if (area != null && (all || far(area, at))) msm.clearSelectedPath();

            for (javax.swing.JComboBox<?> cb : new ArrayList<>(open)) {
                if (!cb.isShowing() || !cb.isPopupVisible()) { open.remove(cb); continue; }
                Rectangle r = new Rectangle(cb.getLocationOnScreen(), cb.getSize());
                Object pop = cb.getUI().getAccessibleChild(cb, 0);
                if (pop instanceof Component && ((Component) pop).isShowing()) r = grow(r, new Rectangle(((Component) pop).getLocationOnScreen(), ((Component) pop).getSize()));
                if (all || far(r, at)) cb.hidePopup();
            }
        }

        static Rectangle grow(Rectangle a, Rectangle b) { return a == null ? b : a.union(b); }

        static boolean far(Rectangle r, Point p) {
            if (p == null) return false;
            Rectangle g = new Rectangle(r);
            g.grow(FAR, FAR);
            return !g.contains(p);
        }
    }

    static final class PxTabs extends JTabbedPane {
        int hot = -1;
        PxTabs() {
            setFont(Laf.caps(12));
            putClientProperty("JTabbedPane.showContentSeparator", false);
            putClientProperty("JTabbedPane.tabHeight", TAB_H);
            MouseAdapter m = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { int i = indexAtLocation(e.getX(), e.getY()); if (i != hot) { hot = i; repaint(); } if (i >= 0) Unstick.lit(PxTabs.this); }
                @Override public void mouseExited(MouseEvent e) { hot = -1; repaint(); }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (hot >= 0 && hot < getTabCount()) Px.cut(g, getBoundsAt(hot), bg());
        }
    }

    static final class TwoCols implements java.awt.LayoutManager {
        static final int GAP = 28, MIN = 290;
        public void addLayoutComponent(String n, Component c) { }
        public void removeLayoutComponent(Component c) { }
        static boolean wide(Container p) { java.awt.Insets in = p.getInsets(); return p.getWidth() - in.left - in.right >= 2 * MIN + GAP; }
        public Dimension preferredLayoutSize(Container p) {
            java.awt.Insets in = p.getInsets();
            Dimension a = p.getComponent(0).getPreferredSize(), b = p.getComponent(1).getPreferredSize();
            int h = wide(p) ? Math.max(a.height, b.height) : a.height + b.height;
            return new Dimension(Math.max(a.width, b.width) + in.left + in.right, h + in.top + in.bottom);
        }
        public Dimension minimumLayoutSize(Container p) { return preferredLayoutSize(p); }
        public void layoutContainer(Container p) {
            java.awt.Insets in = p.getInsets();
            int w = p.getWidth() - in.left - in.right;
            Component a = p.getComponent(0), b = p.getComponent(1);
            int ha = a.getPreferredSize().height, hb = b.getPreferredSize().height;
            if (wide(p)) {
                int cw = (w - GAP) / 2;
                a.setBounds(in.left, in.top, cw, ha);
                b.setBounds(in.left + cw + GAP, in.top, w - cw - GAP, hb);
            } else {
                a.setBounds(in.left, in.top, w, ha);
                b.setBounds(in.left, in.top + ha, w, hb);
            }
        }
    }

    void drainLog() {
        Line l;
        int n = 0;
        while ((l = incoming.poll()) != null && n++ < 500) {
            lines.add(l);
            if (matches(l)) append(l);
        }
        if (lines.size() > 6000) { lines.subList(0, lines.size() - 5000).clear(); rebuildConsole(); }
    }

    boolean matches(Line l) {
        String f = filter.getText().trim().toLowerCase(Locale.ROOT);
        return f.isEmpty() || l.text.toLowerCase(Locale.ROOT).contains(f);
    }

    void rebuildConsole() {
        console.setText("");
        for (Line l : lines) if (matches(l)) append(l);
    }

    void echo(String text) {
        Line l = new Line(System.currentTimeMillis(), "CMD", text);
        lines.add(l);
        append(l);
    }

    void note(String text) {
        Line l = new Line(System.currentTimeMillis(), "NOTE", text);
        lines.add(l);
        append(l);
    }

    void append(Line l) {
        StyledDocument d = console.getStyledDocument();
        try {
            SimpleAttributeSet time = new SimpleAttributeSet();
            StyleConstants.setForeground(time, dim());
            d.insertString(d.getLength(), String.format(Locale.ROOT, "%tT  ", l.time), time);
            Color c = consoleFg();
            String lvl = l.level;
            if (lvl.equals("WARN")) c = warn();
            else if (lvl.equals("ERROR") || lvl.equals("FATAL")) c = bad();
            else if (lvl.equals("CMD")) c = accent();
            else if (lvl.equals("NOTE")) c = info();

            if (lvl.equals("INFO") && l.text.indexOf('§') < 0) Highlight.append(d, l.text, c);
            else appendColoured(d, l.text, c);
            d.insertString(d.getLength(), "\n", null);
        } catch (BadLocationException ignored) { }
        if (follow) console.setCaretPosition(d.getLength());
    }

    static final class Highlight {
        static final java.util.regex.Pattern TOKENS = java.util.regex.Pattern.compile(
                "(?<tag>^\\[[A-Za-z][\\w .\\-]{0,30}\\])"
                + "|(?<ran>→\\s+.*$)"
                + "|(?<code>Room code:\\s+)(?<codeval>[A-Z0-9]{5,16})"
                + "|(?<chat>^<[^>\\s]{1,32}>)"
                + "|(?<quote>\"[^\"]*\")"
                + "|(?<dimname>Name: [^\\]]+)"

                + "|(?<path>(?<![\\w/])(?:[A-Za-z]:)?(?:/[\\w.\\-]+)+/?|[\\w\\-]+\\.(?:json|jar|txt|dat|properties|cfg|toml|log|png)\\b|\\*?:\\d{2,5}\\b)"
                + "|(?<good>\\b(?:Done|Online|ready)\\b)"
                + "|(?<num>\\b\\d+(?:[.,]\\d+)*(?:%|ns|ms|MB|GB|KB|s)?)");

        static Color pick(int dark, int light) { return new Color(Laf.dark ? dark : light); }

        static void append(StyledDocument d, String s, Color base) throws BadLocationException {
            java.util.regex.Matcher m = TOKENS.matcher(s);
            int at = 0;
            while (m.find()) {
                if (m.start() > at) put(d, s.substring(at, m.start()), base, false);
                if (m.group("tag") != null) {
                    String t = m.group("tag");
                    String name = t.substring(1, t.length() - 1);
                    put(d, t, name.equals("OpenHouse") ? accent() : Color.getHSBColor((name.hashCode() & 0xffff) / 65535f, 0.45f, Laf.dark ? 0.85f : 0.55f), false);
                } else if (m.group("ran") != null) put(d, m.group("ran"), pick(0x86EFAC, 0x15803D), false);
                else if (m.group("code") != null) { put(d, m.group("code"), base, false); put(d, m.group("codeval"), accent(), true); }
                else if (m.group("chat") != null) {
                    String t = m.group("chat");
                    float hue = (t.substring(1, t.length() - 1).hashCode() & 0xffff) / 65535f;
                    put(d, t, Color.getHSBColor(hue, 0.45f, Laf.dark ? 0.85f : 0.55f), true);
                }
                else if (m.group("quote") != null) put(d, m.group("quote"), pick(0x86EFAC, 0x15803D), false);
                else if (m.group("dimname") != null) put(d, m.group("dimname"), pick(0xFCD34D, 0xA16207), false);
                else if (m.group("path") != null) put(d, m.group("path"), pick(0xC4B5FD, 0x6D28D9), false);
                else if (m.group("good") != null) put(d, m.group("good"), pick(0x4ADE80, 0x15803D), true);
                else put(d, m.group("num"), pick(0x7DD3FC, 0x0369A1), false);
                at = m.end();
            }
            if (at < s.length()) put(d, s.substring(at), base, false);
        }

        static void put(StyledDocument d, String text, Color c, boolean bold) throws BadLocationException {
            SimpleAttributeSet a = new SimpleAttributeSet();
            StyleConstants.setForeground(a, c);
            if (bold) StyleConstants.setBold(a, true);
            d.insertString(d.getLength(), text, a);
        }
    }

    static final int[] MC = { 0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF };

    void appendColoured(StyledDocument d, String s, Color base) throws BadLocationException {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setForeground(a, base);
        int i = 0, run = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            if (ch == '§' && i + 1 < s.length()) {
                d.insertString(d.getLength(), s.substring(run, i), a);
                char k = Character.toLowerCase(s.charAt(i + 1));
                int idx = "0123456789abcdef".indexOf(k);
                a = new SimpleAttributeSet();
                Color col = idx >= 0 ? new Color(MC[idx]) : base;

                if (Laf.dark && idx == 0) col = new Color(0x9AA1AD);
                else if (Laf.dark && idx == 1) col = new Color(0x7B8CFF);
                else if (Laf.dark && idx == 8) col = new Color(0x8A8F98);
                else if (!Laf.dark && idx == 15) col = consoleFg();
                StyleConstants.setForeground(a, k == 'r' ? base : col);
                i += 2;
                run = i;
                continue;
            }
            i++;
        }
        d.insertString(d.getLength(), s.substring(run), a);
    }

    static final int[][] TWINS = { { Season.NOW != null ? Season.NOW.accent : 0xF2A541, Season.NOW != null ? Season.NOW.deep : 0xC2610C }, { 0x4ADE80, 0x15803D }, { 0xFBBF24, 0xB45309 },
            { 0xF87171, 0xB91C1C }, { 0x60A5FA, 0x1D4ED8 }, { 0x8C857C, 0x776D60 }, { 0xD9D4CC, 0x2A2620 } };

    static void swapTheme(Component c) {
        if (c.isForegroundSet() && c.getForeground() != null) {
            int rgb = c.getForeground().getRGB() & 0xFFFFFF;
            for (int[] t : TWINS) {
                if (Laf.dark && rgb == t[1]) { c.setForeground(new Color(t[0])); break; }
                if (!Laf.dark && rgb == t[0]) { c.setForeground(new Color(t[1])); break; }
            }
        }
        if (c instanceof java.awt.Container) for (Component k : ((java.awt.Container) c).getComponents()) swapTheme(k);
    }

    void fonts_changed() {
        swapFonts(frame.getContentPane());

        code.setFont(Laf.text(Font.BOLD, 30));
        for (Chip c : new Chip[] { chipPlayers, chipTps, chipMem, chipUp }) c.setFont(Laf.text(Font.PLAIN, 12));
        console.setFont(Laf.text(Font.PLAIN, 13));
        input.setFont(Laf.text(Font.PLAIN, 15));
        hint.setFont(Laf.text(Font.PLAIN, 12));
        if (suggest.list != null) suggest.list.setFont(Laf.text(Font.PLAIN, 13));
        recolor();
    }

    static void swapFonts(Component c) {
        Font f = c.getFont();
        if (c instanceof JComponent && c.isFontSet() && f != null && !(f instanceof javax.swing.plaf.UIResource)) {
            String fam = f.getFamily();
            if (fam.equals(Laf.OH_CAPS)) c.setFont(Laf.caps(f.getSize()));
            else if (f.getAttributes().get(java.awt.font.TextAttribute.TRACKING) != null) c.setFont(Laf.caps(f.getSize()));
            else if (!fam.equals(Laf.mono(Font.PLAIN, 12).getFamily())) c.setFont(Laf.ui(f.getStyle(), f.getSize()));
        }
        if (c instanceof java.awt.Container) for (Component k : ((java.awt.Container) c).getComponents()) swapFonts(k);
    }

    void recolor() {
        console.setBackground(consoleBg());
        console.setForeground(consoleFg());
        SwingUtilities.updateComponentTreeUI(frame);
        for (Object[] t : tinted) ((JButton) t[0]).setForeground((Color) (Laf.dark ? t[1] : t[2]));
        swapTheme(frame.getContentPane());
        refresh();
        rebuildConsole();
        suggest.recolor();
        title_refresh.run();
    }

    static final class GhostField extends JTextField {
        String ghost = "";
        JLabel side;
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int end = 0, base = -1;
            try {
                Rectangle r = modelToView(getText().length());
                if (r != null) {
                    end = r.x;
                    FontMetrics tf = getFontMetrics(getFont());
                    base = r.y + tf.getAscent() + (r.height - tf.getHeight()) / 2;
                    if (!ghost.isEmpty() && getCaretPosition() == getText().length()) {
                        g2.setFont(getFont());
                        g2.setColor(dim());
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(ghost, r.x + 1, r.y + fm.getAscent() + (r.height - fm.getHeight()) / 2);
                        end += fm.stringWidth(ghost);
                    }
                }
            } catch (BadLocationException ignored) { }
            String h = side == null || getText().trim().isEmpty() ? "" : side.getText().trim();
            if (!h.isEmpty()) {
                g2.setFont(side.getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = getWidth() - getInsets().right - fm.stringWidth(h) - 4;
                if (x > end + 16) {
                    g2.setColor(side.getForeground());

                    g2.drawString(h, x, base >= 0 ? base : (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                }
            }
            g2.dispose();
        }
    }

    final class Suggest {
        final Timer debounce = new Timer(110, e -> update());
        List<String> options = new ArrayList<>();
        int at = 0;
        boolean picked;
        String base = "";

        JScrollPane popup;
        JList<String> list;
        boolean cycling;

        Suggest() { debounce.setRepeats(false); }

        void schedule() {
            if (cycling) return;
            picked = false;
            debounce.restart();
        }

        void update() {
            MinecraftServer s = MinecraftServer.getInstance();
            String t = input.getText();
            base = t;
            options = s == null || t.trim().isEmpty() ? new ArrayList<>() : LazyCommands.complete(s, t);
            at = 0;
            ghost();
            showPopup();
            explain(s, t);
        }

        void ghost() {
            String t = input.getText();
            String g = "";
            if (!options.isEmpty()) {
                String o = options.get(at);
                if (o.toLowerCase(Locale.ROOT).startsWith(t.toLowerCase(Locale.ROOT))) g = o.substring(t.length());
            }
            input.ghost = g;
            input.repaint();
        }

        void tab(boolean back) {
            if (options.isEmpty()) { update(); if (options.isEmpty()) return; }
            String t = input.getText();
            boolean showing = options.get(at).equalsIgnoreCase(t);
            if (showing && options.size() > 1) at = (at + (back ? options.size() - 1 : 1)) % options.size();
            set(options.get(at));
        }

        void acceptGhost() { if (!options.isEmpty()) set(options.get(at)); }

        void accept() { set(options.get(at)); picked = false; hide(); }

        void move(int d) {
            if (options.isEmpty()) return;
            at = (at + d + options.size()) % options.size();
            picked = true;
            list.setSelectedIndex(at);
            list.ensureIndexIsVisible(at);
            ghost();
        }

        void set(String text) {
            cycling = true;
            input.setText(text);
            input.setCaretPosition(text.length());
            cycling = false;
            if (list != null) { list.setSelectedIndex(at); list.ensureIndexIsVisible(at); }
            ghost();
            explain(MinecraftServer.getInstance(), text);
        }

        boolean popupShown() { return popup != null && popup.isVisible(); }

        void hide() {
            if (popup == null || !popup.isVisible()) return;
            popup.setVisible(false);
            frame.getLayeredPane().repaint(popup.getBounds());
        }

        void showPopup() {
            if (options.size() < 2 || !input.isShowing()) { hide(); return; }
            if (popup == null) {
                list = new JList<>();
                list.setFont(Laf.text(Font.PLAIN, 13));

                list.setFocusable(false);
                list.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        int i = list.locationToIndex(e.getPoint());
                        if (i >= 0) { at = i; accept(); input.requestFocusInWindow(); }
                    }
                });
                popup = new JScrollPane(list);
                popup.setBorder(new Px(0, 0) { @Override Color col(Component c) { return accentFill(); } });
                popup.setVisible(false);
                frame.getLayeredPane().add(popup, javax.swing.JLayeredPane.POPUP_LAYER);
            }
            DefaultListModel<String> m = new DefaultListModel<>();
            int cut = base.lastIndexOf(' ') + 1;
            for (String o : options) m.addElement(o.substring(Math.min(cut, o.length())));
            list.setModel(m);
            list.setSelectedIndex(at);
            int rows = Math.min(8, options.size());
            int h = rows * list.getFontMetrics(list.getFont()).getHeight() + 8;

            JComponent lp = frame.getLayeredPane();
            Point p = SwingUtilities.convertPoint(input, 0, 0, lp);
            int x = p.x;
            try {
                Rectangle r = input.modelToView(Math.min(cut, input.getText().length()));
                if (r != null) x += r.x;
            } catch (BadLocationException ignored) { }
            int w = Math.min(380, lp.getWidth());
            x = Math.max(0, Math.min(x, lp.getWidth() - w));
            int y = Math.max(0, p.y - h - 4);
            popup.setBounds(x, y, w, p.y - 4 - y);
            popup.setVisible(true);
            popup.revalidate();
            lp.repaint();
        }

        void recolor() { if (popup != null) SwingUtilities.updateComponentTreeUI(popup); }

        void explain(MinecraftServer s, String t) {
            if (t.trim().isEmpty() || s == null) { hint.setText(" "); runTint(null); return; }
            LazyCommands.Result r = LazyCommands.resolve(s, t);
            runTint(r == null ? bad() : risky(r.command) ? warn() : ok());
            if (r != null) {
                hint.setForeground(r.changed ? accent() : ok());

                hint.setText(r.changed ? "→ runs:  " + r.command : "ready, Enter runs it");
                return;
            }
            String u = LazyCommands.usage(s, t);
            hint.setForeground(dim());
            hint.setText(u == null ? "not a command yet" : u);
        }
    }

    static final java.util.Set<String> KNOWN = new java.util.HashSet<>(java.util.Arrays.asList(
            "achievement", "biome", "chunk", "clear", "damage", "gamemode", "gm", "clone", "give", "gamerule", "fill", "heal", "kill",
            "msg", "tell", "w", "message", "help", "mobspawning", "particle", "place", "say", "seed", "playsound", "setblock", "setspawn",
            "spawn", "structure", "summon", "tellraw", "tp", "teleport", "testfor", "time", "weather", "kick", "deop", "whois", "unban",
            "stop", "op", "score", "list", "nickname", "nick", "difficulty", "emotes", "ban", "me", "save", "whitelist", "color",
            "oh", "afk", "locator", "voice", "superop"));
    static final java.util.Set<String> RISKY = new java.util.HashSet<>(java.util.Arrays.asList(
            "ban", "kick", "op", "superop", "deop", "stop", "kill", "clear", "whitelist", "gamerule", "difficulty", "fill", "clone", "structure",
            "setblock", "place", "damage", "mobspawning"));
    static final java.util.Set<String> RISKY_OH = new java.util.HashSet<>(java.util.Arrays.asList("off", "password", "kick", "restart", "stop", "whitelist"));

    static boolean risky(String cmd) {
        String[] w = cmd.trim().replaceFirst("^/", "").toLowerCase(Locale.ROOT).split("\\s+");
        if (w.length == 0) return true;

        String to = openhouse.mod.cmds.fuzz.Aliases.target_of(w[0]);
        if (to != null) w[0] = to;
        if (!KNOWN.contains(w[0]) && openhouse.mod.cmds.fuzz.Tiers.get(w[0]) == openhouse.mod.cmds.fuzz.Tiers.MOD) return true;
        if (w[0].equals("oh")) return w.length > 1 && RISKY_OH.contains(w[1]);
        return RISKY.contains(w[0]);
    }

    void runTint(Color c) {
        run_btn.putClientProperty("px.tint", c);
        run_btn.setForeground(c == null ? null : mix(c, text(), 0.6f));
        run_btn.repaint();
    }

    static Color mix(Color a, Color b, float k) {
        return new Color((int) (a.getRed() * k + b.getRed() * (1 - k)), (int) (a.getGreen() * k + b.getGreen() * (1 - k)), (int) (a.getBlue() * k + b.getBlue() * (1 - k)));
    }

    static final class Laf {
        static boolean dark = !"light".equalsIgnoreCase(HostUi.theme());
        static boolean flat;

        static void apply() {
            loadFonts();
            try {
                setup();
                flat = true;
            } catch (Throwable t) {
                try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            }
        }

        static void setup() {
            java.util.Map<String, String> extra = new java.util.HashMap<>();
            extra.put("@accentColor", hex(accentFill()));

            String bg = hex(bg()), box = hex(box()), edge = hex(edge()), dim = hex(dim());
            if (dark) {
                extra.put("@foreground", "#E6E1DA");
                extra.put("@selectionBackground", hex(mix(accentFill(), bg(), 0.18f)));
                extra.put("@selectionForeground", "#F5EDE2");
                extra.put("@selectionInactiveBackground", hex(mix(accentFill(), bg(), 0.1f)));
                extra.put("@disabledForeground", "#5E5850");
                extra.put("ScrollBar.thumb", "#2E2924");
                extra.put("ScrollBar.hoverThumbColor", "#4A3F33");
                extra.put("ScrollBar.pressedThumbColor", "#5A4C3D");
            } else {
                extra.put("@foreground", "#2A2620");
                extra.put("@selectionBackground", "#F8D9AE");
                extra.put("@selectionForeground", "#2A2620");
                extra.put("@selectionInactiveBackground", "#F1E4D0");
                extra.put("ScrollBar.thumb", "#DCCFBB");
                extra.put("ScrollBar.hoverThumbColor", "#C9BBA3");
                extra.put("ScrollBar.pressedThumbColor", "#B8A88E");
            }
            extra.put("@background", bg);
            extra.put("@componentBackground", box);
            extra.put("@buttonBackground", box);
            extra.put("Component.borderColor", edge);
            extra.put("Component.disabledBorderColor", edge);
            extra.put("Component.focusedBorderColor", hex(accentFill()));
            extra.put("Component.focusColor", hex(accentFill()));
            extra.put("TitlePane.background", bg);
            extra.put("TitlePane.inactiveBackground", bg);
            extra.put("TabbedPane.background", bg);
            extra.put("TabbedPane.selectedBackground", bg);
            extra.put("TabbedPane.hoverColor", box);
            extra.put("TabbedPane.hoverForeground", dark ? "#E6E1DA" : "#2A2620");
            extra.put("TabbedPane.focusColor", bg);
            extra.put("TabbedPane.contentAreaColor", bg);
            extra.put("TabbedPane.foreground", dim);
            extra.put("TabbedPane.selectedForeground", hex(accent()));
            extra.put("TabbedPane.underlineColor", hex(accentFill()));
            extra.put("TabbedPane.inactiveUnderlineColor", hex(accentFill()));
            extra.put("TabbedPane.tabSelectionHeight", "2");
            extra.put("TabbedPane.tabInsets", "4,12,4,12");
            extra.put("TabbedPane.showTabSeparators", "false");
            extra.put("List.background", box);
            extra.put("Viewport.background", box);
            extra.put("ScrollPane.background", box);
            extra.put("ScrollBar.track", box);
            extra.put("ScrollBar.thumbInsets", "2,2,2,2");
            extra.put("SplitPane.background", bg);
            extra.put("SplitPaneDivider.style", "plain");
            extra.put("SplitPaneDivider.draggingColor", hex(rim()));
            extra.put("PopupMenu.borderColor", edge);
            extra.put("ToolTip.background", box);
            extra.put("CheckBox.icon.selectedBackground", hex(accentFill()));
            extra.put("CheckBox.icon.selectedBorderColor", hex(accentFill()));
            extra.put("CheckBox.icon.checkmarkColor", bg);
            extra.put("CheckBox.icon.borderColor", edge);
            extra.put("CheckBox.icon.background", box);
            extra.put("Button.focusedBackground", box);

            for (String k : new String[] { "TextField", "PasswordField", "FormattedTextField", "TextArea", "TextPane", "EditorPane" })
                extra.put(k + ".caretForeground", hex(accent()));
            extra.put("TextField.placeholderForeground", dim);

            extra.put("ComboBox.buttonStyle", "none");
            for (String k : new String[] { "ComboBox.background", "ComboBox.focusedBackground", "ComboBox.popupBackground", "ComboBox.buttonBackground",
                    "ComboBox.buttonFocusedBackground", "ComboBox.buttonEditableBackground", "ComboBox.buttonSeparatorColor" }) extra.put(k, box);
            extra.put("ComboBox.buttonSeparatorWidth", "0");
            extra.put("Spinner.buttonBackground", box);
            extra.put("Spinner.buttonSeparatorWidth", "0");
            extra.put("Spinner.buttonStyle", "none");
            com.formdev.flatlaf.FlatLaf.setGlobalExtraDefaults(extra);

            put("defaultFont", oh() ? new javax.swing.plaf.FontUIResource(OH, Font.PLAIN, 13) : null);
            if (dark) com.formdev.flatlaf.themes.FlatMacDarkLaf.setup(); else com.formdev.flatlaf.themes.FlatMacLightLaf.setup();

            for (String k : new String[] { "Component.arc", "Button.arc", "TextComponent.arc", "CheckBox.arc", "ScrollBar.thumbArc", "Component.focusWidth", "Component.innerFocusWidth", "Button.innerFocusWidth",
                    "TabbedPane.tabArc", "TabbedPane.tabSelectionArc", "TabbedPane.cardTabArc", "TabbedPane.buttonArc", "TabbedPane.closeArc",
                    "List.selectionArc", "Tree.selectionArc", "ComboBox.selectionArc", "MenuItem.selectionArc", "MenuBar.selectionArc", "ProgressBar.arc", "ToolBar.hoverButtonGroupArc",
                    "Popup.borderCornerRadius", "PopupMenu.borderCornerRadius", "ComboBox.borderCornerRadius", "ToolTip.borderCornerRadius" })
                put(k, 0);
            put("MenuItem.selectionInsets", new java.awt.Insets(0, 0, 0, 0));
            put("ComboBox.selectionInsets", new java.awt.Insets(0, 0, 0, 0));
            put("ScrollBar.width", 12);
            put("ScrollBarUI", PxScrollUI.class.getName());
            put("SpinnerUI", PxSpinnerUI.class.getName());
            put(PxSpinnerUI.class.getName(), PxSpinnerUI.class);
            put(PxScrollUI.class.getName(), PxScrollUI.class);
            put("Caret.width", UNIT);

            put("Button.border", new PxButton());
            put("TextField.border", new Px(5, 8));
            put("PasswordField.border", new Px(5, 8));
            put("FormattedTextField.border", new Px(3, 6));
            put("ComboBox.border", new Px(2, 4));
            put("Spinner.border", new Px(1, 2));
            put("ScrollPane.border", new Px(0, 0));
            put("PopupMenu.border", new Px(3, 0));
            put("ToolTip.border", new Px(3, 6));
            put("CheckBox.icon", new PxCheck());
            put("ComboBoxUI", PxComboUI.class.getName());
            put(PxComboUI.class.getName(), PxComboUI.class);
            put("ComboBox.popupInsets", new java.awt.Insets(UNIT, 0, UNIT, 0));
        }

        static final java.util.Set<Object> OURS = new java.util.HashSet<>();
        static void put(Object k, Object v) { OURS.add(k); UIManager.put(k, v); }

        static void plain() {
            for (Object k : OURS) UIManager.put(k, null);
            OURS.clear();
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        }

        public static final class PxComboUI extends com.formdev.flatlaf.ui.FlatComboBoxUI {
            public static javax.swing.plaf.ComponentUI createUI(JComponent c) { return new PxComboUI(); }
            @Override public void installUI(JComponent c) {
                super.installUI(c);
                @SuppressWarnings("unchecked") javax.swing.JComboBox<Object> cb = (javax.swing.JComboBox<Object>) c;
                if (cb.getRenderer() == null || cb.getRenderer() instanceof javax.swing.plaf.UIResource) cb.setRenderer(comboRow());

                cb.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
                    public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                        Unstick.open.add(cb);
                        SwingUtilities.invokeLater(() -> { if (popup instanceof JComponent) { ((JComponent) popup).setBorder(new Px(2, 0)); ((JComponent) popup).repaint(); } });
                    }
                    public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) { Unstick.open.remove(cb); }
                    public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) { }
                });
            }
            @Override protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        String[] pic = { "#...#", ".#.#.", "..#.." };
                        g.setColor(comboBox != null && comboBox.isEnabled() && (getModel().isRollover() || comboBox.isPopupVisible()) ? accent() : dim());
                        int x0 = (getWidth() - 5 * UNIT) / 2, y0 = (getHeight() - 3 * UNIT) / 2;
                        for (int y = 0; y < 3; y++) for (int x = 0; x < 5; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
                    }
                };
                b.setName("ComboBox.arrowButton");
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusable(false);
                b.setOpaque(false);
                b.setRolloverEnabled(true);
                b.setPreferredSize(new Dimension(24, 10));
                return b;
            }
            @Override protected javax.swing.plaf.basic.ComboPopup createPopup() {
                javax.swing.plaf.basic.ComboPopup p = super.createPopup();
                if (p instanceof JComponent) ((JComponent) p).setBorder(new Px(2, 0));
                return p;
            }
        }

        public static final class PxSpinnerUI extends com.formdev.flatlaf.ui.FlatSpinnerUI {
            public static javax.swing.plaf.ComponentUI createUI(JComponent c) { return new PxSpinnerUI(); }
            @Override protected Component createNextButton() { Component c = arrow(true); installNextButtonListeners(c); return c; }
            @Override protected Component createPreviousButton() { Component c = arrow(false); installPreviousButtonListeners(c); return c; }
            static JButton arrow(boolean up) {
                String[] pic = up ? new String[] { "..#..", ".#.#.", "#...#" } : new String[] { "#...#", ".#.#.", "..#.." };
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g) {
                        g.setColor(!isEnabled() ? edge() : getModel().isRollover() || getModel().isPressed() ? mix(dim(), Laf.dark ? Color.WHITE : Color.BLACK, 0.6f) : dim());

                        int x0 = (getWidth() - 5 * UNIT) / 2, y0 = (getHeight() - 3 * UNIT) / 2 + (up ? -UNIT / 2 : UNIT / 2);
                        for (int y = 0; y < 3; y++) for (int x = 0; x < 5; x++) if (pic[y].charAt(x) == '#') g.fillRect(x0 + x * UNIT, y0 + y * UNIT, UNIT, UNIT);
                    }
                };
                b.setName(up ? "Spinner.nextButton" : "Spinner.previousButton");
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusable(false);
                b.setOpaque(false);
                b.setRolloverEnabled(true);
                b.setPreferredSize(new Dimension(5 * UNIT + 10, 3 * UNIT + 4));
                return hand(b);
            }
        }

        public static final class PxScrollUI extends com.formdev.flatlaf.ui.FlatScrollBarUI {
            public static javax.swing.plaf.ComponentUI createUI(JComponent c) { return new PxScrollUI(); }
            @Override protected void paintThumb(Graphics g, JComponent c, Rectangle tb) {
                if (tb.isEmpty() || !scrollbar.isEnabled()) return;
                paint_thumb((Graphics2D) g, new Rectangle(tb.x + UNIT, tb.y + UNIT, tb.width - 2 * UNIT, tb.height - 2 * UNIT), isThumbRollover() || isDragging);
            }
        }

        public static final class PxButton extends com.formdev.flatlaf.ui.FlatButtonBorder {
            final Px px = new Px(5, 14);
            public PxButton() { }
            static boolean bare(Component c) { return c instanceof JComponent && "toolBarButton".equals(((JComponent) c).getClientProperty("JButton.buttonType")); }
            @Override public java.awt.Insets getBorderInsets(Component c, java.awt.Insets i) { return bare(c) ? super.getBorderInsets(c, i) : px.getBorderInsets(c, i); }
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                if (bare(c)) super.paintBorder(c, g, x, y, w, h); else px.paintBorder(c, g, x, y, w, h);
            }
        }

        static void setDark(boolean d) {
            dark = d;
            HostUi.saveTheme(d ? "dark" : "light");
            if (!flat) return;
            try { setup(); } catch (Throwable ignored) { }
        }

        static boolean oh_font = !"false".equalsIgnoreCase(HostUi.read("openhost-font", "true"));
        static String OH, OH_CAPS;

        static void loadFonts() {
            for (String f : new String[] { "PixelifySans.ttf", "Silkscreen-Regular.ttf", "Silkscreen-Bold.ttf" }) {
                try (java.io.InputStream in = HostWindow.class.getResourceAsStream("/assets/openhouse/fonts/" + f)) {
                    if (in == null) continue;
                    Font ft = Font.createFont(Font.TRUETYPE_FONT, in);
                    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(ft);
                    if (f.startsWith("Pixelify")) OH = ft.getFamily(); else OH_CAPS = ft.getFamily();
                } catch (Throwable ignored) { }
            }
        }

        static boolean oh() { return oh_font && OH != null; }

        static void setOhFont(boolean on) {
            oh_font = on;
            HostUi.write("openhost-font", String.valueOf(on));
            if (!flat) return;
            try { setup(); } catch (Throwable ignored) { }
        }

        static Font ui(int style, int size) { return oh() ? new Font(OH, style, Math.max(12, size)) : new Font(pick("Segoe UI", "SF Pro Text", "Inter", "Dialog"), style, size); }

        static Font caps(int size) {
            if (oh_font && OH_CAPS != null) return new Font(OH_CAPS, Font.BOLD, size);
            return ui(Font.BOLD, size).deriveFont(java.util.Collections.singletonMap(java.awt.font.TextAttribute.TRACKING, 0.06f));
        }

        static Font text(int style, int size) { return oh() ? new Font(OH, style, Math.max(12, size)) : mono(style, size); }

        static Font mono(int style, int size) { return new Font(pick("Consolas", "JetBrains Mono", "Cascadia Mono", "Menlo", "DejaVu Sans Mono", "Monospaced"), style, size); }

        static String[] families;
        static String pick(String... names) {
            if (families == null) {
                try { families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(); } catch (Throwable t) { families = new String[0]; }
            }
            for (String n : names) for (String f : families) if (f.equalsIgnoreCase(n)) return f;
            return names[names.length - 1];
        }
    }
}
