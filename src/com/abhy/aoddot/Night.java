package com.abhy.aoddot;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import java.util.List;

/** Black screen with only the blinking dot. Double tap closes it. */
public class Night extends Activity {
    static Night self;
    private final Handler h = new Handler();
    private View dot;
    private long start;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        self = this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams w = getWindow().getAttributes();
        w.screenBrightness = 0.08f;
        try { w.getClass().getField("layoutInDisplayCutoutMode").setInt(w, 1); } catch (Exception e) { }
        getWindow().setAttributes(w);

        SharedPreferences p = getSharedPreferences("cfg", 0);
        float d = getResources().getDisplayMetrics().density;
        int size = (int) ((p.getInt("size", 8) + 4) * d), pos = p.getInt("pos", 1);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        dot = new View(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size,
                Gravity.TOP | (pos == 0 ? Gravity.LEFT : pos == 1 ? Gravity.CENTER_HORIZONTAL : Gravity.RIGHT));
        lp.topMargin = (int) (40 * d);
        if (pos != 1) lp.leftMargin = lp.rightMargin = (int) (24 * d);
        root.addView(dot, lp);
        final GestureDetector taps = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { finish(); return true; }
        });
        root.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) { return taps.onTouchEvent(e); } });
        setContentView(root);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        start = SystemClock.uptimeMillis();
        h.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            List<Integer> colors = Overlay.pending(Night.this);
            if (colors.isEmpty()) { close(); return; }
            long t = SystemClock.uptimeMillis() - start, cycle = t / 2500;
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(colors.get((int) (cycle % colors.size())));
            dot.setBackground(g);
            float phase = (t % 2500) / 2500f;
            boolean pulse = getSharedPreferences("cfg", 0).getBoolean("pulse", true);
            dot.setAlpha(!pulse ? 1f : phase < 0.6f ? (float) Math.sin(Math.PI * phase / 0.6f) : 0f);
            dot.setTranslationX(cycle / 24 % 5);
            dot.setTranslationY(cycle / 24 % 7);
            h.postDelayed(this, 60);
        }
    };

    /** Nothing left to show: close and put the phone back to sleep. */
    private void close() {
        self = null;
        finish();
        if (Overlay.self != null && Build.VERSION.SDK_INT >= 28) Overlay.self.performGlobalAction(8 /* lock screen */);
    }

    @Override protected void onDestroy() {
        h.removeCallbacks(tick);
        if (self == this) self = null;
        super.onDestroy();
    }
}
