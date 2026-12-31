package com.abhy.aoddot;
import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
    static final String[] NAMES = {"Green", "Red", "Blue", "Yellow", "Cyan", "Magenta", "Orange", "White"};
    static final int[] COLORS = {0xFF00FF00, 0xFFFF0000, 0xFF2979FF, 0xFFFFEB00, 0xFF00E5FF, 0xFFFF00FF, 0xFFFF8000, 0xFFFFFFFF};
    private SharedPreferences p;
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("cfg", 0);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        list.setPadding(pad, pad, pad, pad);
        ScrollView s = new ScrollView(this);
        s.addView(list);
        setContentView(s);

        button("1. Allow notification access", new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } });
        button("2. Allow overlay (Accessibility)", new View.OnClickListener() { public void onClick(View v) {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } });
        button("3. Let it run in background (keeps blinking)", new View.OnClickListener() { public void onClick(View v) {
            if (((android.os.PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()))
                Toast.makeText(Main.this, "Already allowed", Toast.LENGTH_SHORT).show();
            else startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    android.net.Uri.parse("package:" + getPackageName()))); } });
        button("Test: tap, then lock the phone (30 s)", new View.OnClickListener() { public void onClick(View v) {
            Overlay.testUntil = System.currentTimeMillis() + 30000;
            Toast.makeText(Main.this, Overlay.self == null ? "Do step 2 first" : "Lock the phone now", Toast.LENGTH_LONG).show(); } });

        final CheckBox pulse = new CheckBox(this);
        pulse.setText("Pulse");
        pulse.setChecked(p.getBoolean("pulse", true));
        pulse.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            p.edit().putBoolean("pulse", pulse.isChecked()).apply(); } });
        list.addView(pulse);
        final CheckBox full = new CheckBox(this);
        full.setText("Black screen mode (continuous blink, more battery). Double tap to exit");
        full.setChecked(p.getBoolean("full", true));
        full.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            p.edit().putBoolean("full", full.isChecked()).apply(); } });
        list.addView(full);
        choice("Position", "pos", new String[]{"Top left", "Top center", "Top right"}, 1);
        choice("Size", "size", new String[]{"4","5","6","7","8","9","10","11","12","13","14","15","16"}, 8);

        TextView t = new TextView(this);
        t.setText("\nApps that light the dot (tick, then pick a color)");
        list.addView(t);
        apps();
    }

    private void button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        list.addView(b);
    }

    /** size is stored as an index; shown value = index + 4 dp. */
    private void choice(final String label, final String key, final String[] items, final int def) {
        final Button b = new Button(this);
        b.setText(label + ": " + items[p.getInt(key, def)]);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            new AlertDialog.Builder(Main.this).setTitle(label).setItems(items, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int i) {
                    p.edit().putInt(key, i).apply();
                    b.setText(label + ": " + items[i]);
                } }).show(); } });
        list.addView(b);
    }

    private void apps() {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = getPackageManager().queryIntentActivities(main, 0);
        Collections.sort(found, new ResolveInfo.DisplayNameComparator(getPackageManager()));
        for (ResolveInfo r : found) {
            final String key = "app:" + r.activityInfo.packageName;
            final CheckBox c = new CheckBox(this);
            c.setText(r.loadLabel(getPackageManager()));
            paint(c, key);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (!c.isChecked()) { p.edit().remove(key).apply(); paint(c, key); Overlay.refresh(); return; }
                new AlertDialog.Builder(Main.this).setTitle(c.getText()).setCancelable(false)
                    .setItems(NAMES, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int i) {
                            p.edit().putInt(key, COLORS[i]).apply();
                            paint(c, key);
                            Overlay.refresh();
                        } }).show(); } });
            list.addView(c);
        }
    }

    private void paint(CheckBox c, String key) {
        c.setChecked(p.contains(key));
        c.setTextColor(p.getInt(key, 0xFFAAAAAA));
    }
}
