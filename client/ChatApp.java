package client;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.Timer;

public class ChatApp extends JFrame {

    private static final Color BG_DARK      = new Color(12,  14,  20);
    private static final Color BG_PANEL     = new Color(22,  24,  36);
    private static final Color BG_CARD      = new Color(32,  35,  54);
    private static final Color BG_BUBBLE_ME = new Color(59,  91,  219);  
    private static final Color BG_BUBBLE_OT = new Color(32,  35,  54);   
    private static final Color ACCENT       = new Color(59,  91,  219);
    private static final Color ACCENT_HOVER = new Color(76, 110, 245);
    private static final Color ONLINE_CLR   = new Color(45,  212, 191);
    private static final Color OFFLINE_CLR  = new Color(99,  110, 128);
    private static final Color PENDING_CLR  = new Color(245, 158, 11);
    private static final Color TEXT_PRI     = new Color(241, 245, 249);
    private static final Color TEXT_SEC     = new Color(148, 163, 184);
    private static final Color TEXT_MUTED   = new Color(71,  85,  105);
    private static final Color DANGER       = new Color(239, 68,  68);
    private static final Color INPUT_BG     = new Color(26,  27,  38);
    private static final Color BORDER_COLOR = new Color(35,  40,  61);

    private final String myName;
    private final String serverIp;
    private boolean myOnline = true;

    private List<Map<String, String>> contacts = new ArrayList<>();

    private Map<String, List<Map<String, String>>> messages = new LinkedHashMap<>();

    private String activeChat = "";
    private ChatNetworkClient network;

    private JPanel    contactsPanel;
    private JPanel    chatMessagesPanel;
    private JScrollPane chatScrollPane;
    private JLabel    chatTitleLabel;
    private JLabel    chatStatusLabel;
    private JTextArea msgInput;
    private JLabel    statusDotLabel;
    private JButton   statusBtn;
    private JTextField searchField;

    private javax.swing.Timer statusTimer;

    public ChatApp(String myName, String serverIp) {
        this.myName = myName;
        this.serverIp = serverIp;
    }

    public void start() {

        loadData();

        JDialog loadingDialog = showLoadingDialog();

        new Thread(() -> {
            try {
                network = new ChatNetworkClient(
                    myName,
                    serverIp,
                    args -> SwingUtilities.invokeLater(() ->
                        handleIncomingMessage((String) args[0], (String) args[1], (String) args[2]))
                );

                List<Map<String, String>> offlineMsgs = network.connect();

                SwingUtilities.invokeLater(() -> {
                    loadingDialog.dispose();
                    buildUI();
                    renderContacts();

                    for (Map<String, String> msg : offlineMsgs) {
                        if (msg.containsKey("sender") && msg.containsKey("text") && msg.containsKey("time")) {
                            handleIncomingMessage(msg.get("sender"), msg.get("text"), msg.get("time"));
                        }
                    }

                    statusTimer = new javax.swing.Timer(1000, e -> updateStatuses());
                    statusTimer.start();

                    setVisible(true);
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    loadingDialog.dispose();
                    JOptionPane.showMessageDialog(null,
                        "Erro de Conexão:\n" + e.getMessage(),
                        "Erro", JOptionPane.ERROR_MESSAGE);
                    System.exit(0);
                });
            }
        }).start();
    }

    private String getSavePath() {
        return "dados_" + myName + ".json";
    }

    @SuppressWarnings("unchecked")
    private void loadData() {
        File f = new File(getSavePath());
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            String json = sb.toString();

            String contactsJson = extractJsonArray(json, "contacts");
            String messagesJson = extractJsonObject(json, "messages");

            contacts  = parseContactsList(contactsJson);
            messages  = parseMessagesMap(messagesJson);

            for (Map<String, String> c : contacts) c.put("online", "false");

        } catch (Exception e) {
            System.err.println("Erro ao carregar dados locais: " + e.getMessage());
            contacts = new ArrayList<>();
            messages = new LinkedHashMap<>();
        }
    }

    private void saveData() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(getSavePath()))) {
            pw.println("{");
            pw.println("  \"contacts\": [");
            for (int i = 0; i < contacts.size(); i++) {
                Map<String, String> c = contacts.get(i);
                pw.print("    {\"name\":\"" + escapeJson(c.get("name")) + "\","
                       + "\"online\":" + c.getOrDefault("online", "false") + ","
                       + "\"unread\":" + c.getOrDefault("unread", "0") + "}");
                if (i < contacts.size() - 1) pw.print(",");
                pw.println();
            }
            pw.println("  ],");
            pw.println("  \"messages\": {");
            int mi = 0;
            for (Map.Entry<String, List<Map<String, String>>> entry : messages.entrySet()) {
                pw.print("    \"" + escapeJson(entry.getKey()) + "\": [");
                List<Map<String, String>> msgs = entry.getValue();
                for (int i = 0; i < msgs.size(); i++) {
                    Map<String, String> m = msgs.get(i);
                    pw.print("{\"sender\":\"" + escapeJson(m.getOrDefault("sender","")) + "\","
                           + "\"text\":\"" + escapeJson(m.getOrDefault("text","")) + "\","
                           + "\"time\":\"" + escapeJson(m.getOrDefault("time","")) + "\","
                           + "\"pending\":" + m.getOrDefault("pending","false") + "}");
                    if (i < msgs.size() - 1) pw.print(",");
                }
                pw.print("]");
                if (mi < messages.size() - 1) pw.print(",");
                pw.println();
                mi++;
            }
            pw.println("  }");
            pw.println("}");
        } catch (Exception e) {
            System.err.println("Erro ao salvar dados locais: " + e.getMessage());
        }
    }

    private void handleIncomingMessage(String sender, String text, String time) {
        Map<String, String> contact = findContact(sender);

        if (contact == null) {
            boolean isOnline = false;
            try {
                Object[] st = network.getStatus(sender);
                isOnline = Boolean.TRUE.equals(st[0]);
            } catch (Exception ignored) {}

            Map<String, String> newContact = new LinkedHashMap<>();
            newContact.put("name",   sender);
            newContact.put("online", String.valueOf(isOnline));
            newContact.put("unread", "0");
            contacts.add(newContact);
            messages.put(sender, new ArrayList<>());
            contact = newContact;
        }

        String chatName = contact.get("name");
        Map<String, String> msg = new LinkedHashMap<>();
        msg.put("sender",  sender);
        msg.put("text",    text);
        msg.put("time",    time);
        msg.put("pending", "false");

        messages.computeIfAbsent(chatName, k -> new ArrayList<>()).add(msg);

        if (activeChat.equalsIgnoreCase(sender)) {
            renderChat(chatName);
        } else {
            int unread = Integer.parseInt(contact.getOrDefault("unread", "0")) + 1;
            contact.put("unread", String.valueOf(unread));
            renderContacts();
        }
        saveData();
    }

    private void updateStatuses() {
        if (myOnline && network != null) {
            try { network.ensureLogin(); } catch (Exception ignored) {}
        }

        boolean changed = false;
        boolean activeChatStatusChanged = false;
        boolean activeChatUpdated = false;

        for (Map<String, String> c : contacts) {
            try {
                Object[] st = network.getStatus(c.get("name"));
                boolean isOnline = Boolean.TRUE.equals(st[0]);
                boolean wasOnline = "true".equals(c.get("online"));

                if (wasOnline != isOnline) {
                    c.put("online", String.valueOf(isOnline));
                    changed = true;

                    if (!activeChat.isEmpty() && activeChat.equalsIgnoreCase(c.get("name"))) {
                        activeChatStatusChanged = true;
                    }

                    if (isOnline) {

                        List<Map<String, String>> cmsgs = messages.get(c.get("name"));
                        boolean updatedAny = false;
                        if (cmsgs != null) {
                            for (Map<String, String> m : cmsgs) {
                                if ("true".equals(m.get("pending"))) {
                                    m.put("pending", "false");
                                    updatedAny = true;
                                }
                            }
                        }
                        if (updatedAny) {
                            saveData();
                            if (!activeChat.isEmpty() && activeChat.equalsIgnoreCase(c.get("name"))) {
                                activeChatUpdated = true;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        if (changed) renderContacts();
        if (activeChatStatusChanged) {
            Map<String, String> contact = findContact(activeChat);
            if (contact != null && chatStatusLabel != null) {
                boolean online = "true".equals(contact.get("online"));
                chatStatusLabel.setText(online ? "● Online" : "● Offline");
                chatStatusLabel.setForeground(online ? ONLINE_CLR : OFFLINE_CLR);
            }
        }
        if (activeChatUpdated) renderChat(activeChat);
    }

    private void buildUI() {
        setTitle("MessageNet");
        setSize(1000, 680);
        setMinimumSize(new Dimension(800, 560));
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onClosing();
            }
        });

        add(buildTopBar(), BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG_DARK);
        main.add(buildSidebar(),   BorderLayout.WEST);
        main.add(buildChatPanel(), BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_PANEL);
        bar.setPreferredSize(new Dimension(0, 60));
        bar.setBorder(new EmptyBorder(0, 20, 0, 16));

        JLabel logo = new JLabel("✉  MessageNet");
        logo.setForeground(ACCENT_HOVER);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        bar.add(logo, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setBackground(BG_PANEL);
        right.setBorder(new EmptyBorder(0, 0, 0, 0));

        statusDotLabel = new JLabel("●");
        statusDotLabel.setForeground(ONLINE_CLR);
        statusDotLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JLabel nameLabel = new JLabel(myName);
        nameLabel.setForeground(TEXT_PRI);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        statusBtn = createStyledButton("Online", ACCENT, TEXT_PRI, 80, 28);
        statusBtn.addActionListener(e -> toggleMyStatus());

        right.add(statusDotLabel);
        right.add(nameLabel);
        right.add(statusBtn);

        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(BG_PANEL);
        rightWrapper.add(right);
        bar.add(rightWrapper, BorderLayout.EAST);

        return bar;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(BG_PANEL);
        sidebar.setPreferredSize(new Dimension(260, 0));

        searchField = new JTextField();
        searchField.setBackground(INPUT_BG);
        searchField.setForeground(TEXT_PRI);
        searchField.setCaretColor(Color.WHITE);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(6, 10, 6, 10)));
        searchField.putClientProperty("JTextField.placeholderText", "Buscar contatos...");
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { renderContacts(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { renderContacts(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { renderContacts(); }
        });

        JPanel searchWrap = new JPanel(new BorderLayout());
        searchWrap.setBackground(BG_PANEL);
        searchWrap.setBorder(new EmptyBorder(12, 12, 6, 12));
        searchWrap.add(searchField);

        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setBackground(BG_PANEL);
        hdr.setBorder(new EmptyBorder(8, 12, 4, 12));

        JLabel hdrLabel = new JLabel("CONTATOS");
        hdrLabel.setForeground(TEXT_MUTED);
        hdrLabel.setFont(new Font("Segoe UI", Font.BOLD, 9));

        JButton addBtn = new JButton("+");
        addBtn.setBackground(BG_PANEL);
        addBtn.setForeground(ACCENT_HOVER);
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        addBtn.setBorderPainted(false);
        addBtn.setFocusPainted(false);
        addBtn.setContentAreaFilled(false);
        addBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addBtn.addActionListener(e -> addContact());

        hdr.add(hdrLabel, BorderLayout.WEST);
        hdr.add(addBtn,   BorderLayout.EAST);

        contactsPanel = new JPanel();
        contactsPanel.setBackground(BG_PANEL);
        contactsPanel.setLayout(new BoxLayout(contactsPanel, BoxLayout.Y_AXIS));

        JScrollPane scroll = new JScrollPane(contactsPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG_PANEL);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG_PANEL);
        top.add(searchWrap, BorderLayout.NORTH);
        top.add(hdr, BorderLayout.SOUTH);

        sidebar.add(top,    BorderLayout.NORTH);
        sidebar.add(scroll, BorderLayout.CENTER);

        return sidebar;
    }

    private JPanel buildChatPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_PANEL);
        header.setPreferredSize(new Dimension(0, 60));
        header.setBorder(new EmptyBorder(0, 20, 0, 16));

        JPanel headerLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        headerLeft.setBackground(BG_PANEL);
        chatTitleLabel = new JLabel("");
        chatTitleLabel.setForeground(TEXT_PRI);
        chatTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        chatStatusLabel = new JLabel("");
        chatStatusLabel.setForeground(ONLINE_CLR);
        chatStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        headerLeft.add(chatTitleLabel);
        headerLeft.add(chatStatusLabel);

        JPanel headerLeftWrapper = new JPanel(new GridBagLayout());
        headerLeftWrapper.setBackground(BG_PANEL);
        headerLeftWrapper.add(headerLeft);

        JButton removeBtn = createStyledButton("Remover contato", DANGER, TEXT_PRI, 130, 28);
        removeBtn.addActionListener(e -> removeContact());

        JPanel removeBtnWrapper = new JPanel(new GridBagLayout());
        removeBtnWrapper.setBackground(BG_PANEL);
        removeBtnWrapper.add(removeBtn);

        header.add(headerLeftWrapper, BorderLayout.WEST);
        header.add(removeBtnWrapper, BorderLayout.EAST);

        chatMessagesPanel = new JPanel();
        chatMessagesPanel.setBackground(BG_DARK);
        chatMessagesPanel.setLayout(new BoxLayout(chatMessagesPanel, BoxLayout.Y_AXIS));

        chatScrollPane = new JScrollPane(chatMessagesPanel);
        chatScrollPane.setBorder(null);
        chatScrollPane.getViewport().setBackground(BG_DARK);

        JPanel inputBar = new JPanel(new BorderLayout(8, 0));
        inputBar.setBackground(BG_PANEL);
        inputBar.setPreferredSize(new Dimension(0, 70));
        inputBar.setBorder(new EmptyBorder(12, 16, 12, 16));

        msgInput = new JTextArea(1, 20);
        msgInput.setBackground(INPUT_BG);
        msgInput.setForeground(TEXT_PRI);
        msgInput.setCaretColor(Color.WHITE);
        msgInput.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        msgInput.setLineWrap(true);
        msgInput.setWrapStyleWord(true);
        msgInput.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER_COLOR, 1, true),
            new EmptyBorder(8, 10, 8, 10)));

        msgInput.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    e.consume();
                    sendMessage();
                }
            }
        });

        JButton sendBtn = createStyledButton("Enviar ➤", ACCENT, TEXT_PRI, 90, 36);
        sendBtn.addActionListener(e -> sendMessage());

        inputBar.add(new JScrollPane(msgInput), BorderLayout.CENTER);
        inputBar.add(sendBtn, BorderLayout.EAST);

        panel.add(header,       BorderLayout.NORTH);
        panel.add(chatScrollPane, BorderLayout.CENTER);
        panel.add(inputBar,     BorderLayout.SOUTH);

        return panel;
    }

    private void renderContacts() {
        contactsPanel.removeAll();
        String query = searchField != null ? searchField.getText().toLowerCase() : "";

        for (Map<String, String> c : contacts) {
            String name = c.get("name");
            if (!query.isEmpty() && !name.toLowerCase().contains(query)) continue;
            contactsPanel.add(makeContactRow(c));
            contactsPanel.add(Box.createVerticalStrut(2));
        }

        contactsPanel.revalidate();
        contactsPanel.repaint();
    }

    private JPanel makeContactRow(Map<String, String> c) {
        String  name   = c.get("name");
        boolean online = "true".equals(c.get("online"));
        int     unread = Integer.parseInt(c.getOrDefault("unread", "0"));
        boolean active = name.equals(activeChat);

        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(active ? BG_CARD : BG_PANEL);
        row.setBorder(new EmptyBorder(8, 8, 8, 8));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        row.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel avatar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACCENT);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(TEXT_PRI);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
                FontMetrics fm = g2.getFontMetrics();
                String letter = name.substring(0, 1).toUpperCase();
                int x = (getWidth() - fm.stringWidth(letter)) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(letter, x, y);
            }
        };
        avatar.setPreferredSize(new Dimension(36, 36));
        avatar.setOpaque(false);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(row.getBackground());

        JLabel nameLabel = new JLabel(name);
        nameLabel.setForeground(TEXT_PRI);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));

        JLabel statusLabel = new JLabel(online ? "● Online" : "● Offline");
        statusLabel.setForeground(online ? ONLINE_CLR : OFFLINE_CLR);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 9));

        info.add(nameLabel);
        info.add(statusLabel);

        row.add(avatar, BorderLayout.WEST);
        row.add(info,   BorderLayout.CENTER);

        if (unread > 0) {
            JLabel badge = new JLabel(String.valueOf(unread)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(ACCENT);
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            badge.setHorizontalAlignment(SwingConstants.CENTER);
            badge.setForeground(TEXT_PRI);
            badge.setFont(new Font("Segoe UI", Font.BOLD, 9));
            badge.setPreferredSize(new Dimension(20, 20));
            badge.setOpaque(false);
            row.add(badge, BorderLayout.EAST);
        }

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) { openChat(name); }
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!name.equals(activeChat)) row.setBackground(BG_CARD);
            }
            @Override
            public void mouseExited(MouseEvent e) {
                if (!name.equals(activeChat)) row.setBackground(BG_PANEL);
            }
        };
        row.addMouseListener(ma);
        info.addMouseListener(ma);
        nameLabel.addMouseListener(ma);
        statusLabel.addMouseListener(ma);

        return row;
    }

    private void openChat(String name) {
        Map<String, String> contact = findContact(name);
        if (contact != null) contact.put("unread", "0");
        saveData();
        activeChat = name;
        renderContacts();
        renderChat(name);
    }

    private void renderChat(String name) {
        Map<String, String> contact = findContact(name);
        if (contact == null) return;

        boolean online = "true".equals(contact.get("online"));
        chatTitleLabel.setText(name);
        chatStatusLabel.setText(online ? "● Online" : "● Offline");
        chatStatusLabel.setForeground(online ? ONLINE_CLR : OFFLINE_CLR);

        chatMessagesPanel.removeAll();

        List<Map<String, String>> msgs = messages.getOrDefault(name, new ArrayList<>());
        if (msgs.isEmpty()) {
            JLabel empty = new JLabel("Nenhuma mensagem ainda. Diga olá! 👋");
            empty.setForeground(TEXT_MUTED);
            empty.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            empty.setAlignmentX(Component.CENTER_ALIGNMENT);
            chatMessagesPanel.add(Box.createVerticalStrut(40));
            chatMessagesPanel.add(empty);
        } else {
            for (Map<String, String> msg : msgs) {
                chatMessagesPanel.add(makeBubble(msg));
                chatMessagesPanel.add(Box.createVerticalStrut(4));
            }
        }

        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar vsb = chatScrollPane.getVerticalScrollBar();
            vsb.setValue(vsb.getMaximum());
        });
    }

    private JPanel makeBubble(Map<String, String> msg) {
        boolean isMe    = "me".equals(msg.get("sender"));
        boolean pending = "true".equals(msg.get("pending"));
        String  text    = msg.getOrDefault("text", "");
        String  time    = msg.getOrDefault("time", "");

        Color bubbleBg = isMe ? BG_BUBBLE_ME : BG_BUBBLE_OT;
        int   align    = isMe ? FlowLayout.RIGHT : FlowLayout.LEFT;

        JPanel outer = new JPanel(new FlowLayout(align, 16, 0));
        outer.setBackground(BG_DARK);
        outer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bubble = new JPanel();
        bubble.setBackground(bubbleBg);
        bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
        bubble.setBorder(new CompoundBorder(
            new RoundedBorder(12, bubbleBg),
            new EmptyBorder(8, 12, 6, 12)));

        JLabel textLabel = new JLabel("<html><body style='width:280px'>" + escapeHtml(text) + "</body></html>");
        textLabel.setForeground(TEXT_PRI);
        textLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JPanel meta = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        meta.setBackground(bubbleBg);

        JLabel timeLabel = new JLabel(time);
        timeLabel.setForeground(TEXT_SEC);
        timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 8));

        meta.add(timeLabel);

        if (pending) {
            JLabel pendingLabel = new JLabel("⏳ pendente");
            pendingLabel.setForeground(PENDING_CLR);
            pendingLabel.setFont(new Font("Segoe UI", Font.ITALIC, 8));
            meta.add(pendingLabel);
        } else if (isMe) {
            JLabel checkLabel = new JLabel("✓✓");
            checkLabel.setForeground(ONLINE_CLR);
            checkLabel.setFont(new Font("Segoe UI", Font.PLAIN, 8));
            meta.add(checkLabel);
        }

        bubble.add(textLabel);
        bubble.add(meta);

        bubble.setMaximumSize(new Dimension(420, Integer.MAX_VALUE));

        outer.add(bubble);
        return outer;
    }

    private void toggleMyStatus() {
        myOnline = !myOnline;
        if (myOnline) {
            statusDotLabel.setForeground(ONLINE_CLR);
            statusBtn.setText("Online");
            statusBtn.setBackground(ACCENT);
            try {
                List<Map<String, String>> offlineMsgs = network.toggleStatus(true);
                for (Map<String, String> m : offlineMsgs) {
                    handleIncomingMessage(m.get("sender"), m.get("text"), m.get("time"));
                }
            } catch (Exception ignored) {}
        } else {
            statusDotLabel.setForeground(OFFLINE_CLR);
            statusBtn.setText("Offline");
            statusBtn.setBackground(OFFLINE_CLR);
            try { network.toggleStatus(false); } catch (Exception ignored) {}
        }
    }

    private void sendMessage() {
        if (!myOnline) {
            JOptionPane.showMessageDialog(this,
                "Você está offline. Mude seu status para 'Online' para enviar mensagens.",
                "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String text = msgInput.getText().trim();
        if (text.isEmpty()) return;
        msgInput.setText("");

        if (activeChat.isEmpty()) return;

        try {
            Object[] result = network.sendMessage(activeChat, text);
            String  now     = (String)  result[0];
            boolean pending = (Boolean) result[1];

            Map<String, String> msg = new LinkedHashMap<>();
            msg.put("sender",  "me");
            msg.put("text",    text);
            msg.put("time",    now);
            msg.put("pending", String.valueOf(pending));

            messages.computeIfAbsent(activeChat, k -> new ArrayList<>()).add(msg);
            renderChat(activeChat);
            saveData();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Erro de Envio:\n" + e.getMessage(),
                "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addContact() {
        String name = JOptionPane.showInputDialog(this,
            "Nome do novo contato:", "Adicionar Contato", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.trim().isEmpty()) return;
        name = name.trim();

        final String finalName = name;
        boolean exists = contacts.stream()
            .anyMatch(c -> c.get("name").equalsIgnoreCase(finalName));
        if (exists) {
            JOptionPane.showMessageDialog(this,
                "\"" + name + "\" já está na sua lista.",
                "Contato existente", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean isOnline = false;
        try {
            Object[] st = network.getStatus(name);
            isOnline = Boolean.TRUE.equals(st[0]);
        } catch (Exception ignored) {}

        Map<String, String> newContact = new LinkedHashMap<>();
        newContact.put("name",   name);
        newContact.put("online", String.valueOf(isOnline));
        newContact.put("unread", "0");
        contacts.add(newContact);
        messages.put(name, new ArrayList<>());
        renderContacts();
        saveData();
    }

    private void removeContact() {
        if (activeChat.isEmpty()) return;
        int resp = JOptionPane.showConfirmDialog(this,
            "Deseja remover \"" + activeChat + "\" da sua lista de contatos?",
            "Remover contato", JOptionPane.YES_NO_OPTION);
        if (resp != JOptionPane.YES_OPTION) return;

        contacts.removeIf(c -> c.get("name").equals(activeChat));
        messages.remove(activeChat);
        activeChat = "";
        chatMessagesPanel.removeAll();
        chatTitleLabel.setText("");
        chatStatusLabel.setText("");
        chatMessagesPanel.revalidate();
        chatMessagesPanel.repaint();
        renderContacts();
        saveData();
    }

    private void onClosing() {
        if (network != null) {
            try {
                if (myOnline) network.toggleStatus(false);
            } catch (Exception ignored) {}
        }
        saveData();
        System.exit(0);
    }

    private Map<String, String> findContact(String name) {
        return contacts.stream()
            .filter(c -> c.get("name").equalsIgnoreCase(name))
            .findFirst().orElse(null);
    }

    private JButton createStyledButton(String text, Color bg, Color fg, int w, int h) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(w, h));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(bg.brighter()); }
            @Override public void mouseExited(MouseEvent e)  { btn.setBackground(bg); }
        });
        return btn;
    }

    private JDialog showLoadingDialog() {
        JDialog d = new JDialog((JFrame) null, "Conectando...", false);
        d.setSize(300, 100);
        d.setLocationRelativeTo(null);
        d.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        JLabel lbl = new JLabel("Conectando ao servidor...", SwingConstants.CENTER);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        d.add(lbl);
        d.setVisible(true);
        return d;
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\n", "<br>");
    }

    private String extractJsonArray(String json, String key) {
        String marker = "\"" + key + "\":[";
        int s = json.indexOf(marker);
        if (s == -1) return "[]";
        s += marker.length() - 1;
        int depth = 0, i = s;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') { depth--; if (depth == 0) return json.substring(s, i + 1); }
            i++;
        }
        return "[]";
    }

    private String extractJsonObject(String json, String key) {
        String marker = "\"" + key + "\":{";
        int s = json.indexOf(marker);
        if (s == -1) return "{}";
        s += marker.length() - 1;
        int depth = 0, i = s;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') { depth--; if (depth == 0) return json.substring(s, i + 1); }
            i++;
        }
        return "{}";
    }

    private List<Map<String, String>> parseContactsList(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        if (json == null || json.equals("[]")) return list;

        int i = 0;
        while (i < json.length()) {
            int start = json.indexOf('{', i);
            if (start == -1) break;
            int depth = 0, j = start;
            while (j < json.length()) {
                if (json.charAt(j) == '{') depth++;
                else if (json.charAt(j) == '}') { depth--; if (depth == 0) break; }
                j++;
            }
            String obj = json.substring(start, j + 1);
            Map<String, String> m = parseSimpleJsonObject(obj);
            if (m.containsKey("name")) list.add(m);
            i = j + 1;
        }
        return list;
    }

    private Map<String, List<Map<String, String>>> parseMessagesMap(String json) {
        Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();
        if (json == null || json.equals("{}")) return result;

        int i = 1; 
        while (i < json.length() - 1) {

            int qs = json.indexOf('"', i);
            if (qs == -1) break;
            int qe = json.indexOf('"', qs + 1);
            if (qe == -1) break;
            String key = json.substring(qs + 1, qe);
            i = qe + 1;

            int colon = json.indexOf(':', i);
            if (colon == -1) break;
            i = colon + 1;

            while (i < json.length() && json.charAt(i) == ' ') i++;

            if (i >= json.length() || json.charAt(i) != '[') break;
            int arrStart = i;
            int depth = 0, j = i;
            while (j < json.length()) {
                if (json.charAt(j) == '[') depth++;
                else if (json.charAt(j) == ']') { depth--; if (depth == 0) break; }
                j++;
            }
            String arr = json.substring(arrStart + 1, j);
            result.put(key, parseMsgArray(arr));
            i = j + 1;

            while (i < json.length() && (json.charAt(i) == ',' || json.charAt(i) == ' ')) i++;
        }
        return result;
    }

    private List<Map<String, String>> parseMsgArray(String arr) {
        List<Map<String, String>> list = new ArrayList<>();
        int i = 0;
        while (i < arr.length()) {
            int start = arr.indexOf('{', i);
            if (start == -1) break;
            int depth = 0, j = start;
            while (j < arr.length()) {
                if (arr.charAt(j) == '{') depth++;
                else if (arr.charAt(j) == '}') { depth--; if (depth == 0) break; }
                j++;
            }
            list.add(parseSimpleJsonObject(arr.substring(start, j + 1)));
            i = j + 1;
        }
        return list;
    }

    private Map<String, String> parseSimpleJsonObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        int i = 1;
        while (i < json.length() - 1) {

            int ks = json.indexOf('"', i);
            if (ks == -1) break;
            int ke = json.indexOf('"', ks + 1);
            if (ke == -1) break;
            String key = json.substring(ks + 1, ke);
            i = ke + 1;

            int colon = json.indexOf(':', i);
            if (colon == -1) break;
            i = colon + 1;
            while (i < json.length() && json.charAt(i) == ' ') i++;

            String value;
            if (i < json.length() && json.charAt(i) == '"') {
                int vs = i + 1;
                int ve = vs;
                while (ve < json.length()) {
                    if (json.charAt(ve) == '\\') { ve += 2; continue; }
                    if (json.charAt(ve) == '"') break;
                    ve++;
                }
                value = json.substring(vs, ve).replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n");
                i = ve + 1;
            } else {
                int ve = i;
                while (ve < json.length() && json.charAt(ve) != ',' && json.charAt(ve) != '}') ve++;
                value = json.substring(i, ve).trim();
                i = ve;
            }
            map.put(key, value);
            while (i < json.length() && (json.charAt(i) == ',' || json.charAt(i) == ' ')) i++;
        }
        return map;
    }

    private static class RoundedBorder extends AbstractBorder {
        private final int radius;
        private final Color color;
        RoundedBorder(int radius, Color color) { this.radius = radius; this.color = color; }
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(x, y, w - 1, h - 1, radius, radius);
        }
        @Override
        public Insets getBorderInsets(Component c) { return new Insets(radius/2, radius/2, radius/2, radius/2); }
    }
}
