package teams.team3_contacts;

import core.User;
import integration.RouterController;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import shared.AnimationUtils;
import shared.DebugLogger;
import shared.EventBus;
import shared.UIUtils;
import teams.team4_chat.ChatModule;

public class MyContactsScreen extends JPanel {

    private final ContactsService contactsService;
    private final JPanel contactsListPanel;
    private boolean soundEnabled = true;
    private JLabel title;

    public MyContactsScreen(ContactsService contactsService) {
        this.contactsService = contactsService;

        setLayout(new BorderLayout());
        UIUtils.stylePanel(this);

        // =========================
        // TITLE
        // =========================
        title = new JLabel("  My Contacts");
        title.setFont(new Font(UIUtils.FONT_FAMILY, Font.BOLD, UIUtils.HEADING_M));
        title.setPreferredSize(new Dimension(0, 50));
        title.setOpaque(true);
        title.setBackground(UIUtils.getPanelColor());
        title.setForeground(UIUtils.getTextColor());
        add(title, BorderLayout.NORTH);

        // =========================
        // CONTACT LIST
        // =========================
        contactsListPanel = new JPanel();
        contactsListPanel.setLayout(new BoxLayout(contactsListPanel, BoxLayout.Y_AXIS));
        UIUtils.stylePanel(contactsListPanel);

        JScrollPane scroll = new JScrollPane(contactsListPanel);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);

        // =========================
        // INIT AFTER LOGIN
        // =========================
        EventBus.getInstance().subscribe("INIT_MODULES_AFTER_LOGIN", data -> {
            if (data instanceof User) {
                refreshContacts();
            }
        });

        // =========================
        // THEME UPDATE
        // =========================
        EventBus.getInstance().subscribe("THEME_CHANGED", data ->
                SwingUtilities.invokeLater(this::updateTheme)
        );

        // =========================
        // CONTACT UPDATE
        // =========================
        EventBus.getInstance().subscribe("CONTACT_LIST_UPDATED", data ->
                SwingUtilities.invokeLater(() -> {
                    refreshContacts();
                    UIUtils.showToast("Contacts updated", this);
                })
        );

        // =========================
        // SOUND SETTINGS
        // =========================
        EventBus.getInstance().subscribe("SOUND_SETTING_CHANGED", data -> {
            if (data instanceof Boolean) {
                soundEnabled = (Boolean) data;
            }
        });
    }

    // =========================================================
    // LOAD CONTACTS
    // =========================================================
    public void refreshContacts() {
        SwingWorker<Void, User> worker = new SwingWorker<>() {

            List<User> contacts;

            @Override
            protected Void doInBackground() {
                contacts = contactsService.getContacts();
                return null;
            }

            @Override
            protected void done() {
                contactsListPanel.removeAll();

                if (contacts == null || contacts.isEmpty()) {
                    contactsListPanel.add(createEmptyLabel("No contacts yet. Use search to find friends!"));
                } else {
                    for (User u : contacts) {
                        contactsListPanel.add(createContactCard(u));
                    }
                }

                contactsListPanel.revalidate();
                contactsListPanel.repaint();
                AnimationUtils.fadeIn(contactsListPanel, 300);
            }
        };

        worker.execute();
    }

    // =========================================================
    // CONTACT CARD
    // =========================================================
    private JPanel createContactCard(User u) {

        JPanel card = ContactCardFactory.createBaseCard(u);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        // =========================
        // CHAT BUTTON (FIXED FLOW)
        // =========================
        JButton chatBtn = UIUtils.createRoundedButton("Chat", UIUtils.PRIMARY_COLOR, Color.WHITE);
        chatBtn.setPreferredSize(new Dimension(100, 40));

        chatBtn.addActionListener(e -> {

            DebugLogger.info("Opening chat with: " + u.getFullName());

            // 1. Open chat context
            ChatModule.getInstance().openChatWithUser(u);

            // 2. Navigate via Router ONLY
            RouterController.getInstance().navigateTo("CHAT");

            // 3. Notify system (Sidebar auto updates via ROUTE_CHANGED)
            EventBus.getInstance().publish("CHAT_OPENED", u);
        });

        // =========================
        // REMOVE BUTTON
        // =========================
        JButton removeBtn = UIUtils.createRoundedButton("Remove", Color.WHITE, Color.YELLOW);
        removeBtn.setPreferredSize(new Dimension(100, 40));

        removeBtn.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this,
                    "Remove " + u.getFullName() + "?",
                    "Confirm",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {

                if (contactsService.deleteContact(u.getId())) {
                    UIUtils.showToast("Contact removed", this);
                    refreshContacts();
                }
            }
        });

        // =========================
        // BLOCK BUTTON
        // =========================
        JButton blockBtn = UIUtils.createRoundedButton("Block", Color.WHITE, Color.RED);
        blockBtn.setPreferredSize(new Dimension(100, 40));

        blockBtn.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this,
                    "Block " + u.getFullName() + "?",
                    "Confirm Block",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {

                if (contactsService.blockUser(u.getId())) {
                    UIUtils.showToast("User blocked", this);
                    refreshContacts();
                }
            }
        });

        actions.add(chatBtn);
        actions.add(removeBtn);
        actions.add(blockBtn);

        card.add(actions, BorderLayout.EAST);
        return card;
    }

    // =========================================================
    // EMPTY STATE
    // =========================================================
    private JLabel createEmptyLabel(String text) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(new Font(UIUtils.FONT_FAMILY, Font.ITALIC, 16));
        label.setForeground(Color.GRAY);
        label.setPreferredSize(new Dimension(0, 100));
        return label;
    }

    // =========================================================
    // THEME UPDATE
    // =========================================================
    private void updateTheme() {
        if (!isVisible()) return;

        UIUtils.applyThemeToComponent(this);

        title.setBackground(UIUtils.getBackgroundColor());
        title.setForeground(UIUtils.getTextColor());

        for (Component comp : contactsListPanel.getComponents()) {
            UIUtils.applyThemeToComponent(comp);
        }

        revalidate();
        repaint();
    }
}