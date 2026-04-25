package teams.team3_contacts;

import core.User;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import shared.DebugLogger;
import shared.EventBus;
import shared.UIUtils;

/**
 * GUI screen for displaying blocked users. Refactored to use
 * ContactCardFactory.
 */
public class BlockedScreen extends JPanel {

    private final ContactsService contactsService;
    private final JPanel blockedUsersPanel;
    private boolean soundEnabled = true;
    private JLabel title;

    public BlockedScreen(ContactsService contactsService) {
        this.contactsService = contactsService;
        setLayout(new BorderLayout());
        UIUtils.stylePanel(this);

        title = new JLabel("  Blocked Users");
        title.setFont(new Font(UIUtils.FONT_FAMILY, Font.BOLD, UIUtils.HEADING_M));
        title.setPreferredSize(new Dimension(0, 50));
        title.setOpaque(true);
        title.setBackground(Color.WHITE);
        add(title, BorderLayout.NORTH);

        blockedUsersPanel = new JPanel();
        blockedUsersPanel.setLayout(new BoxLayout(blockedUsersPanel, BoxLayout.Y_AXIS));
        UIUtils.stylePanel(blockedUsersPanel);

        JScrollPane scroll = new JScrollPane(blockedUsersPanel);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);

        EventBus.getInstance().subscribe("INIT_MODULES_AFTER_LOGIN", (data) -> {
            if (data instanceof User) {
                User user = (User) data;
                System.out.println("[DEBUG] Initializing BlockedScreen after login for user: " + user.getId());
                refreshBlocked();
            }
        });

        // Theme support
        EventBus.getInstance().subscribe("THEME_CHANGED", data -> {
            SwingUtilities.invokeLater(() -> updateTheme());
        });

        // Sound settings
        EventBus.getInstance().subscribe("SOUND_SETTING_CHANGED", data -> {
            if (data instanceof Boolean) {
                soundEnabled = (Boolean) data;
                DebugLogger.info("BLOCKED → Sound setting updated: " + soundEnabled);
            }
        });
    }

    public void refreshBlocked() {
        SwingWorker<List<User>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<User> doInBackground() {
                DebugLogger.info("BLOCKED → Fetching blocked users...");
                return contactsService.getBlockedUsers();
            }

            @Override
            protected void done() {
                try {
                    List<User> blocked = get();
                    DebugLogger.info("BLOCKED → Found " + blocked.size() + " blocked users.");
                    blockedUsersPanel.removeAll();
                    if (blocked.isEmpty()) {
                        blockedUsersPanel.add(createEmptyLabel("You haven't blocked anyone"));
                    } else {
                        for (User u : blocked) {
                            blockedUsersPanel.add(createBlockedCard(u));
                        }
                    }
                    blockedUsersPanel.revalidate();
                    blockedUsersPanel.repaint();
                } catch (Exception e) {
                    DebugLogger.error("BLOCKED → Error refreshing blocked list: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }

    private JPanel createBlockedCard(User u) {
        JPanel card = ContactCardFactory.createBaseCard(u);
        JButton unblockBtn = UIUtils.createRoundedButton("Unblock", UIUtils.PRIMARY_COLOR, Color.WHITE);
        unblockBtn.setPreferredSize(new Dimension(120, 40));
        unblockBtn.addActionListener(e -> {
            // if (soundEnabled) SoundManager.play("button_click");
            DebugLogger.info("BLOCKED → Unblock clicked for User ID: " + u.getId());
            if (contactsService.unblockUser(u.getId())) {
                UIUtils.showToast("User unblocked", this);
                refreshBlocked();
            }
        });
        card.add(unblockBtn, BorderLayout.EAST);
        return card;
    }

    private JLabel createEmptyLabel(String text) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(new Font(UIUtils.FONT_FAMILY, Font.ITALIC, 16));
        label.setForeground(Color.GRAY);
        label.setPreferredSize(new Dimension(0, 100));
        return label;
    }

    private void updateTheme() {
        if (!isVisible()) {
            return;
        }
        DebugLogger.info("BLOCKED → Updating theme for BlockedScreen");
        // Neumorphic style placeholder
        UIUtils.stylePanel(this);
        UIUtils.stylePanel(blockedUsersPanel);
        title.setBackground(UIUtils.getBackgroundColor());
        title.setForeground(UIUtils.getTextColor());
        // Recursively update all blocked cards
        for (Component comp : blockedUsersPanel.getComponents()) {
            if (comp instanceof JPanel) {
                UIUtils.stylePanel((JPanel) comp);
            }
        }
        revalidate();
        repaint();
    }
}
