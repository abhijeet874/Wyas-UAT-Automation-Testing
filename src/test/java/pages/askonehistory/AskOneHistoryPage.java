package pages.askonehistory;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.askonechat.AskOneChatPage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Chat History on the Ask One tab (explored 2026-10-16): the unlabeled round icon top right opens a side panel
 * "Chat History" with `✕` (close), chats "<title>, Today", `+ New Chat` and `Archived, ›`. Empty → "No Active Chats".
 * Long-press a chat → `Archive` / `Delete` (no confirmation). `+ New Chat` adds a "New Chat" entry on top and the screen
 * shows "Send a message to start the conversation". `Archived, ›` → "‹, Archived" (back), `✕`, archived chats or
 * "No Archived Chats"; long-press there → `Restore` / `Delete`. Android Back here leaves the Ask One tab, so the
 * panel's own buttons are used.
 */
public class AskOneHistoryPage extends AskOneChatPage {

    private static final By CHAT_HISTORY = text("Chat History");
    private static final By CLOSE = desc("✕");
    private static final By NEW_CHAT = desc("+ New Chat");
    private static final By ARCHIVED_LINK = desc("Archived, ›");
    private static final By ARCHIVED_BACK = desc("‹, Archived");
    private static final By NO_ACTIVE_CHATS = text("No Active Chats");
    private static final By NO_ARCHIVED_CHATS = text("No Archived Chats");
    private static final By CHAT_ROWS = AppiumBy.xpath("//android.view.ViewGroup[@clickable='true' and contains(@content-desc,', ') "
            + "and not(starts-with(@content-desc,'Archived')) and not(starts-with(@content-desc,'‹'))]");

    public void openHistory() {
        for (int attempt = 0; attempt < 3 && !isVisible(CHAT_HISTORY); attempt++) {
            if (isVisible(desc("Chat history"))) {
                driver.findElement(desc("Chat history")).click(); // labelled since app 1.0.8
            } else {
                unlabeledTopRight().click();
            }
            appears(CHAT_HISTORY, 5);
        }
        if (!isHistoryOpen()) {
            throw new IllegalStateException("Chat History did not open. On screen: " + describeScreen());
        }
        pause(1000);
    }

    public boolean isHistoryOpen() {
        return appears(CHAT_HISTORY, 5);
    }

    public boolean historyHasNewChatAndArchived() {
        return isVisible(NEW_CHAT) && isVisible(ARCHIVED_LINK) && isVisible(CLOSE);
    }

    public boolean showsNoActiveChats() {
        return appears(NO_ACTIVE_CHATS, 3);
    }

    /** Titles of the chats listed in the open panel (the part before ", Today"). */
    public List<String> chatTitles() {
        List<String> titles = new ArrayList<>();
        for (WebElement row : driver.findElements(CHAT_ROWS)) {
            String label = row.getAttribute("content-desc");
            titles.add(label.substring(0, label.lastIndexOf(", ")));
        }
        return titles;
    }

    public boolean listsChatStartingWith(String prefix) {
        return appears(chatRow(prefix), 5);
    }

    public void closeHistory() {
        tap(CLOSE);
        disappears(CHAT_HISTORY, 5);
    }

    public void startNewChat() {
        Log.info("Chat History: + New Chat");
        tap(NEW_CHAT);
        disappears(CHAT_HISTORY, 5);
    }

    public void openArchived() {
        tap(ARCHIVED_LINK);
        if (!appears(ARCHIVED_BACK, 5)) {
            throw new IllegalStateException("Archived chats did not open. On screen: " + describeScreen());
        }
        pause(1000);
    }

    public boolean showsNoArchivedChats() {
        return appears(NO_ARCHIVED_CHATS, 3);
    }

    public void backFromArchived() {
        tap(ARCHIVED_BACK);
        appears(NEW_CHAT, 5);
    }

    /** Long-press the chat (first match) → the given menu item (Archive / Delete / Restore). */
    public void chatAction(String titlePrefix, String action) {
        Log.info("Chat '" + titlePrefix + "…': " + action);
        WebElement row = waitForVisible(chatRow(titlePrefix));
        driver.executeScript("mobile: longClickGesture",
                Map.of("elementId", ((org.openqa.selenium.remote.RemoteWebElement) row).getId(), "duration", 2500));
        tap(desc(action));
        pause(1500);
    }

    private static By chatRow(String titlePrefix) {
        // rows are "<title>, Today"; the question bubble behind the panel has no ", " (test questions have no comma)
        return AppiumBy.xpath("(//android.view.ViewGroup[@clickable='true' and starts-with(@content-desc,"
                + xpathLiteral(titlePrefix) + ") and contains(@content-desc,', ')])[1]");
    }
}
