package com.nemesis.epp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

/** A bar with a stop for each size, filled from the ordinary one to the one chosen. The knob goes from stop to stop. */
public class ScaleBar extends View {
    interface Pick {
        /** done: the finger is up. */
        void at(int i, boolean done);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float dp = getResources().getDisplayMetrics().density;
    /** The ends of the bar, from the view's: half the knob, and half the first and last label. */
    private final float edge = 32 * dp;
    private String[] stops = new String[0];
    private int base, at;
    private boolean held;
    private Pick pick;

    public ScaleBar(Context c, AttributeSet a) {
        super(c, a);
        text.setTypeface(new TextView(c).getTypeface());
        text.setTextSize(17 * getResources().getDisplayMetrics().scaledDensity);
        text.setTextAlign(Paint.Align.CENTER);
    }

    void show(String[] stops, int base, int at, Pick pick) {
        this.stops = stops;
        this.base = base;
        this.at = at;
        this.pick = pick;
        invalidate();
    }

    /** A finger is on it. */
    boolean held() {
        return held;
    }

    void step(int by) {
        int to = Math.max(0, Math.min(stops.length - 1, at + by));
        if (to == at) return;
        at = to;
        invalidate();
        pick.at(at, true);
    }

    private float x(int i) {
        return edge + (getWidth() - 2 * edge) * (stops.length > 1 ? i / (stops.length - 1f) : 0.5f);
    }

    private int color(int id) {
        return getResources().getColor(id);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (stops.length == 0) return;
        float y = 23 * dp, thick = 3 * dp, knob = 14 * dp;
        bar(c, x(0), x(stops.length - 1), y, thick, color(R.color.track));
        bar(c, Math.min(x(base), x(at)), Math.max(x(base), x(at)), y, thick, color(R.color.accent));
        for (int i = 0; i < stops.length; i++) {
            boolean in = i >= Math.min(base, at) && i <= Math.max(base, at);
            p.setColor(color(in ? R.color.accent : R.color.dim));
            c.drawCircle(x(i), y, 5 * dp, p);
            text.setColor(color(i == at ? R.color.ink : R.color.sub));
            c.drawText(stops[i], x(i), 62 * dp, text);
        }
        p.setColor(color(R.color.accent));
        c.drawCircle(x(at), y, knob, p);
        p.setColor(color(held ? R.color.accent : R.color.bg));
        c.drawCircle(x(at), y, knob - 3 * dp, p);
        p.setColor(color(R.color.accent));
        c.drawCircle(x(at), y, 5 * dp, p);
    }

    private void bar(Canvas c, float from, float to, float y, float thick, int color) {
        p.setColor(color);
        r.set(from - thick, y - thick, to + thick, y + thick);
        c.drawRoundRect(r, thick, thick, p);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (stops.length == 0) return false;
        int what = e.getActionMasked();
        if (what == MotionEvent.ACTION_DOWN) {
            held = true;
            // The page does not scroll away under it.
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (!held) return false;
        boolean done = what == MotionEvent.ACTION_UP || what == MotionEvent.ACTION_CANCEL;
        int to = at;
        if (what != MotionEvent.ACTION_CANCEL && stops.length > 1)
            to = Math.max(0, Math.min(stops.length - 1, Math.round((e.getX() - edge) / (x(1) - x(0)))));
        held = !done;
        invalidate();
        if (to == at && !done) return true;
        at = to;
        pick.at(at, done);
        return true;
    }
}
