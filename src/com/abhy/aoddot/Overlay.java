package com.abhy.aoddot;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import java.util.*;

public class Overlay extends AccessibilityService {
    static Overlay self;
    static long testUntil;
    static boolean dismissed; // user pressed power on the black screen
    private final Handler h = new Handler(Looper.getMainLooper());
    private View dot;
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private PowerManager.WakeLock cpu, draw;
    private List<Integer> colors = new ArrayList<Integer>();
    private long start;
    private int baseX, baseY;

    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_ON.equals(i.getAction())) dismissed = false;
            else if (Night.self != null) { dismissed = true; Night.self.finish(); Night.self = null; }
            refresh();
        }
    };

    @Override protected void onServiceConnected() {
        self = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        cpu = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "aoddot:cpu");
        try { draw = pm.newWakeLock(0x80 /* DRAW_WAKE_LOCK, lets us redraw in doze */, "aoddot:draw"); }
        catch (Exception e) { draw = null; }
        cpu.setReferenceCounted(false);
        if (draw != null) draw.setReferenceCounted(false);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screen, f);
        refresh();
    }

    @Override public boolean onUnbind(Intent i) {
        hide();
        unregisterReceiver(screen);
        self = null;
        return false;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    static void refresh() {
        final Overlay o = self;
        if (o != null) o.h.post(new Runnable() { public void run() { o.update(); } });
    }

    static List<Integer> pending(Context c) {
        List<Integer> l = Listener.colors(c.getSharedPreferences("cfg", 0));
        if (l.isEmpty() && System.currentTimeMillis() < testUntil) l.add(0xFF00FF00);
        return l;
    }

    private final Runnable openNight = new Runnable() {
        @Override public void run() {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm.isInteractive() || dismissed || Night.self != null || pending(Overlay.this).isEmpty()) return;
            startActivity(new Intent(Overlay.this, Night.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            // wakes the display; the window keeps it on afterwards
            pm.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "aoddot:wake").acquire(3000);
        }
    };

    private void update() {
        if (self == null) return;
        SharedPreferences p = getSharedPreferences("cfg", 0);
        colors = pending(this);
        boolean off = !((PowerManager) getSystemService(POWER_SERVICE)).isInteractive();
        boolean full = p.getBoolean("full", true);
        h.removeCallbacks(openNight);
        if (off && !colors.isEmpty() && !full) show(p); else hide();
        if (off && full) h.postDelayed(openNight, 1500);
    }

    private void show(SharedPreferences p) {
        if (dot != null) return;
        float d = getResources().getDisplayMetrics().density;
        int size = (int) ((p.getInt("size", 8) + 4) * d);
        int pos = p.getInt("pos", 1);
        lp = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | (pos == 0 ? Gravity.LEFT : pos == 1 ? Gravity.CENTER_HORIZONTAL : Gravity.RIGHT);
        baseX = pos == 1 ? 0 : (int) (24 * d);
        baseY = (int) (40 * d);
        lp.x = baseX; lp.y = baseY;
        dot = new View(this);
        try { wm.addView(dot, lp); } catch (Exception e) { dot = null; return; }
        // hold for as long as the dot is shown; released in hide()
        cpu.acquire();
        if (draw != null) try { draw.acquire(); } catch (Exception e) { draw = null; }
        start = SystemClock.uptimeMillis();
        h.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (dot == null) return;
            SharedPreferences p = getSharedPreferences("cfg", 0);
            boolean pulse = p.getBoolean("pulse", true);
            long t = SystemClock.uptimeMillis() - start;
            long cycle = t / 2500;
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(colors.get((int) (cycle % colors.size())));
            dot.setBackground(g);
            float phase = (t % 2500) / 2500f;
            dot.setAlpha(!pulse ? 1f : phase < 0.6f ? (float) Math.sin(Math.PI * phase / 0.6f) : 0f);
            // tiny drift against burn-in
            lp.x = baseX + (int) (cycle / 24 % 5); lp.y = baseY + (int) (cycle / 24 % 7);
            wm.updateViewLayout(dot, lp);
            h.postDelayed(this, pulse ? 80 : 2500);
        }
    };

    private void hide() {
        h.removeCallbacks(tick);
        if (dot != null) { wm.removeView(dot); dot = null; }
        if (cpu.isHeld()) cpu.release();
        if (draw != null && draw.isHeld()) draw.release();
    }
}
