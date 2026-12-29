package io.github.xiahongze.daydeck;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.Objects;

public class Bulletins extends NotificationListenerService {
    static final String PACKAGE = "au.gov.bom.metview";
    static volatile String title;

    @Override public void onListenerConnected() { update(); }
    @Override public void onListenerDisconnected() { display(null); }
    @Override public void onNotificationPosted(StatusBarNotification item) {
        if (PACKAGE.equals(item.getPackageName())) update();
    }
    @Override public void onNotificationRemoved(StatusBarNotification item) {
        if (PACKAGE.equals(item.getPackageName())) update();
    }

    private void update() {
        String headline = null;
        long latest = 0;
        int count = 0;
        StatusBarNotification[] items = getActiveNotifications();
        if (items != null) for (StatusBarNotification item : items) {
            if (!PACKAGE.equals(item.getPackageName())) continue;
            Notification notice = item.getNotification();
            if ((notice.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
            count++;
            if (item.getPostTime() >= latest) {
                latest = item.getPostTime();
                headline = notice.extras.getCharSequence(Notification.EXTRA_TITLE, "Weather update").toString();
            }
        }
        display(count > 1 ? "(" + count + ") " + headline : headline);
    }

    private void display(String value) {
        if (!Objects.equals(title, value) || value == null) {
            title = value;
            Deck.render(this);
        }
    }
}
