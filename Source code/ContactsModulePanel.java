package teams.team3_contacts;

import java.awt.*;
import javax.swing.*;
import shared.AnimationUtils;
import shared.Cleanupable;
import shared.DebugLogger;
import shared.EventBus;
import shared.UIUtils;

/**
 * Main panel for Team 3: Contact Management Module. Manages navigation between
 * MyContactsScreen, SearchScreen, RequestsScreen, and BlockedScreen.
 *
 * Integration Notes: - Uses GlobalSidebar (shared component) for global
 * navigation - All icons sourced from shared.Icons with contact-specific
 * aliases - Theme changes propagated via EventBus "THEME_CHANGED" event -
 * ThemeControl provides centralized theme management (light/dark modes) -
 * Button colors: Remove (YELLOW), Block/Cancel (RED), Default actions (PRIMARY)
 *
 * @see shared.GlobalSidebar
 * @see shared.ThemeControl
 * @see shared.Icons
 */
public class ContactsModulePanel extends JPanel implements Cleanupable {

    private final CardLayout cardLayout;
    private final JPanel container;
    private final ContactsService contactsService;

    private final MyContactsScreen contactsScreen;
    private final SearchScreen searchScreen;
    private final RequestsScreen requestsScreen;
    private final BlockedScreen blockedScreen;

    private boolean soundEnabled = true;

    public ContactsModulePanel() {
        this.contactsService = new ContactsService();
        setLayout(new BorderLayout());
        UIUtils.stylePanel(this);

        cardLayout = new CardLayout();
        container = new JPanel(cardLayout);
        UIUtils.stylePanel(container);

        // Initialize screens
        contactsScreen = new MyContactsScreen(contactsService);
        searchScreen = new SearchScreen(contactsService);
        requestsScreen = new RequestsScreen(contactsService);
        blockedScreen = new BlockedScreen(contactsService);

        // Add screens to container
        container.add(contactsScreen, "CONTACTS");
        container.add(searchScreen, "SEARCH");
        container.add(requestsScreen, "REQUESTS");
        container.add(blockedScreen, "BLOCKED");

        // UI Setup
        setupTopNavigation();
        add(container, BorderLayout.CENTER);

        // Event handling
        setupEventSubscriptions();

        // Theme support
        EventBus.getInstance().subscribe("THEME_CHANGED", data -> {
            SwingUtilities.invokeLater(() -> updateTheme());
        });

        // Sound settings
        EventBus.getInstance().subscribe("SOUND_SETTING_CHANGED", data -> {
            if (data instanceof Boolean) {
                soundEnabled = (Boolean) data;
            }
        });

        // Initial data load
        refreshAllData();
    }

    private void setupTopNavigation() {
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        nav.setBackground(Color.WHITE);
        nav.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UIUtils.BORDER_COLOR));

        String[] labels = {"My Contacts", "Search", "Requests", "Blocked"};
        String[] cards = {"CONTACTS", "SEARCH", "REQUESTS", "BLOCKED"};

        for (int i = 0; i < labels.length; i++) {
            final String card = cards[i];
            JButton btn = UIUtils.createRoundedButton(labels[i], UIUtils.PRIMARY_COLOR, Color.WHITE);
            btn.setPreferredSize(new Dimension(140, 40));
            btn.setFont(new Font(UIUtils.FONT_FAMILY, Font.BOLD, 14));
            btn.addActionListener(e -> {
                cardLayout.show(container, card);
                // Apply slide-in animation
                for (Component comp : container.getComponents()) {
                    if (comp.isVisible()) {
                        AnimationUtils.slideIn(comp, 100, 0, 300);
                        break;
                    }
                }
                // Play sound
                if (soundEnabled) {
                    // SoundManager.play("navigation");
                }
            });
            nav.add(btn);
        }
        add(nav, BorderLayout.NORTH);
    }

    private void setupEventSubscriptions() {
        EventBus.getInstance().subscribe("CONTACT_LIST_UPDATED", data -> {
            contactsScreen.refreshContacts();
            searchScreen.refresh();
        });
        EventBus.getInstance().subscribe("CONTACT_REQUEST_UPDATED", data -> {
            requestsScreen.refreshRequests();
            searchScreen.refresh();
        });
        EventBus.getInstance().subscribe("BLOCKED_LIST_UPDATED", data -> {
            blockedScreen.refreshBlocked();
            searchScreen.refresh();
        });
    }

    private void refreshAllData() {
        contactsScreen.refreshContacts();
        requestsScreen.refreshRequests();
        blockedScreen.refreshBlocked();
        searchScreen.refresh();
    }

    private void updateTheme() {
        Color bg = UIUtils.getBackgroundColor();
        Color fg = UIUtils.getTextColor();

        setBackground(bg);
        container.setBackground(bg);

        SwingUtilities.updateComponentTreeUI(this);
    }

    @Override
    public void cleanup() {
        DebugLogger.info("CONTACTS ? Cleaning up ContactsModulePanel before panel removal - cleanup() - ContactsModulePanel.java");
        // No explicit timer cleanup required at the container level. Individual child panels
        // manage their own worker and timer lifecycles.
    }
}
