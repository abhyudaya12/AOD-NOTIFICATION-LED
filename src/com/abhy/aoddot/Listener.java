package com.abhy.aoddot;
import android.app.Notification;
import android.content.SharedPreferences;
import android.service.notification.*;
import java.util.*;

public class Listener extends NotificationListenerService {
    static Listener self;
    @Override public void onListenerConnected() { self = this; Overlay.refresh(); }
    public void onListenerDisconnected() { self = null; Overlay.refresh(); }
    @Override public void onNotificationPosted(StatusBarNotification n) {
        int f = n.getNotification().flags;
        if ((f & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_GROUP_SUMMARY)) == 0
                && getSharedPreferences("cfg", 0).contains("app:" + n.getPackageName())) Overlay.dismissed = false;
        Overlay.refresh();
    }
    @Override public void onNotificationRemoved(StatusBarNotification n) { Overlay.refresh(); }

    /** Colors of all selected apps that have a pending notification. */
    static List<Integer> colors(SharedPreferences p) {
        List<Integer> out = new ArrayList<Integer>();
        if (self == null) return out;
        try {
            for (StatusBarNotification s : self.getActiveNotifications()) {
                int f = s.getNotification().flags;
                if ((f & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_GROUP_SUMMARY)) != 0) continue;
                String key = "app:" + s.getPackageName();
                if (p.contains(key) && !out.contains(p.getInt(key, 0))) out.add(p.getInt(key, 0));
            }
        } catch (SecurityException e) { }
        return out;
    }
}
