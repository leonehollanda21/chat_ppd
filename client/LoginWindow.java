package client;

import javax.swing.*;
import java.awt.*;

public class LoginWindow extends JFrame {

    private static final Color BG_DARK      = new Color(12,  14,  20);
    private static final Color BG_PANEL     = new Color(22,  24,  36);
    private static final Color ACCENT       = new Color(59,  91,  219);
    private static final Color ACCENT_HOVER = new Color(76, 110, 245);
    private static final Color TEXT_PRI     = new Color(241, 245, 249);
    private static final Color TEXT_SEC     = new Color(148, 163, 184);
    private static final Color INPUT_BG     = new Color(26,  27,  38);
    private static final Color BORDER_COLOR = new Color(35,  40,  61);
    private static final Color DANGER       = new Color(239,  68,  68);

    private JTextField nameField;
    private JTextField ipField;
    private JButton    loginButton;
    private JLabel     statusLabel;

    public LoginWindow() {
        setTitle("MessageNet — Login");
        setSize(420, 340);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        getContentPane().setBackground(BG_DARK);

        buildUI();
        setVisible(true);
    }

    private void buildUI() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_DARK);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(30, 50, 30, 50));

        JLabel logo = new JLabel("✉  MessageNet");
        logo.setForeground(ACCENT_HOVER);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Sistema de Chat Distribuído — PPD");
        subtitle.setForeground(TEXT_SEC);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nameLabel = new JLabel("Seu Nome de Contato:");
        nameLabel.setForeground(TEXT_SEC);
        nameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        nameField = styledField();
        nameField.addActionListener(e -> ipField.requestFocusInWindow());

        JLabel ipLabel = new JLabel("IP do Servidor:");
        ipLabel.setForeground(TEXT_SEC);
        ipLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        ipLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        ipField = styledField();
        ipField.setText(getLocalIp());
        ipField.addActionListener(e -> doLogin());

        loginButton = new JButton("Entrar →");
        loginButton.setBackground(ACCENT);
        loginButton.setForeground(TEXT_PRI);
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(220, 38));
        loginButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginButton.setFocusPainted(false);
        loginButton.setBorderPainted(false);
        loginButton.addActionListener(e -> doLogin());
        loginButton.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { loginButton.setBackground(ACCENT_HOVER); }
            @Override public void mouseExited(java.awt.event.MouseEvent e)  { loginButton.setBackground(ACCENT); }
        });

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(DANGER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(logo);
        panel.add(Box.createVerticalStrut(4));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(24));
        panel.add(nameLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(nameField);
        panel.add(Box.createVerticalStrut(12));
        panel.add(ipLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(ipField);
        panel.add(Box.createVerticalStrut(18));
        panel.add(loginButton);
        panel.add(Box.createVerticalStrut(8));
        panel.add(statusLabel);

        add(panel);
    }

    private void doLogin() {
        String username = nameField.getText().trim();
        String ip       = ipField.getText().trim();

        if (username.isEmpty()) {
            statusLabel.setText("Digite um nome de contato!");
            return;
        }
        if (ip.isEmpty()) {
            statusLabel.setText("Digite o IP do servidor!");
            return;
        }

        loginButton.setEnabled(false);
        statusLabel.setForeground(new Color(148, 163, 184));
        statusLabel.setText("Conectando...");

        new Thread(() -> {
            try {
                ChatApp app = new ChatApp(username, ip);

                SwingUtilities.invokeLater(() -> {
                    dispose();      
                    app.start();    
                });

            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setForeground(DANGER);
                    statusLabel.setText("Erro: " + ex.getMessage());
                    loginButton.setEnabled(true);
                });
            }
        }).start();
    }

    private JTextField styledField() {
        JTextField f = new JTextField();
        f.setMaximumSize(new Dimension(320, 36));
        f.setAlignmentX(Component.CENTER_ALIGNMENT);
        f.setBackground(INPUT_BG);
        f.setForeground(TEXT_PRI);
        f.setCaretColor(Color.WHITE);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return f;
    }

    private String getLocalIp() {
        try {
            java.net.InetAddress addr = java.net.InetAddress.getLocalHost();
            return addr.getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
