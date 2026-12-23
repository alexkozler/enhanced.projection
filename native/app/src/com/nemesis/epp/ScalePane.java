package com.nemesis.epp;

import android.view.View;
import android.widget.TextView;

/** Custom Scaling: how large CarPlay and Android Auto draw, one size for both or one for each. */
final class ScalePane extends Pane {
    /** scale_mode=0: scale_global is for both phones. */
    private static final String MODE = "scale_mode", BOTH = "scale_global";

    ScalePane(MainActivity a) {
        super(a);
    }

    CharSequence title() {
        return a.getString(R.string.scale_title);
    }

    @Override
    int body() {
        return R.layout.scale_body;
    }

    @Override
    int bar() {
        return R.layout.scale_tools;
    }

    @Override
    boolean gone() {
        return a.settings.scale() == null;
    }

    /** One size for both, once there is one. */
    private static boolean one(Settings s) {
        return "0".equals(s.get(MODE)) && s.get(BOTH) != null;
    }

    /** For its row in Settings. */
    static String text(MainActivity a, Epp.Switch[] w) {
        return one(a.settings) ? a.getString(R.string.scale_text_one, size(a.settings, w[0], BOTH))
                : a.getString(R.string.scale_text_each, size(a.settings, w[0], w[0].key), size(a.settings, w[1], w[1].key));
    }

    private static String size(Settings s, Epp.Switch w, String key) {
        return w.choices[w.step(s.get(key))];
    }

    void bind() {
        Btn one = (Btn) tools.findViewById(R.id.scale_one), each = (Btn) tools.findViewById(R.id.scale_each);
        one.ends(true, false);
        each.ends(false, true);
        one.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // The first time both get the size CarPlay has.
                String both = a.settings.get(BOTH);
                a.settings.set(MODE, "0", BOTH, both != null ? both : a.settings.get(a.settings.scale()[0].key));
            }
        });
        each.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                a.settings.set(MODE, "1");
            }
        });
    }

    @Override
    void changed() {
        Epp.Switch[] w = a.settings.scale();
        boolean one = one(a.settings);
        ((Btn) tools.findViewById(R.id.scale_one)).on(one);
        ((Btn) tools.findViewById(R.id.scale_each)).on(!one);
        fill(R.id.scale_a, one ? R.string.scale_both : R.string.carplay, w[0], one ? BOTH : w[0].key);
        fill(R.id.scale_b, R.string.android_auto, w[1], w[1].key);
        view.findViewById(R.id.scale_b).setVisibility(one ? View.GONE : View.VISIBLE);
    }

    /** One size: whose, what it is, and the ways to change it. */
    private void fill(int id, int name, final Epp.Switch w, final String key) {
        final View row = view.findViewById(id);
        ScaleBar bar = (ScaleBar) row.findViewById(R.id.scale_bar);
        // It shows where the finger is.
        if (bar.held()) return;
        ((TextView) row.findViewById(R.id.scale_name)).setText(name);
        int now = w.step(a.settings.get(key));
        bar.show(w.choices, w.step(null), now, new ScaleBar.Pick() {
            public void at(int i, boolean done) {
                value(row, w, i);
                if (done) a.settings.set(key, String.valueOf(i));
            }
        });
        step(row, R.id.scale_less, Glyph.MINUS, bar, -1);
        step(row, R.id.scale_more, Glyph.PLUS, bar, 1);
        value(row, w, now);
    }

    private static void value(View row, Epp.Switch w, int i) {
        ((TextView) row.findViewById(R.id.scale_value)).setText(w.choices[i]);
        ((Btn) row.findViewById(R.id.scale_less)).usable(i > 0);
        ((Btn) row.findViewById(R.id.scale_more)).usable(i < w.choices.length - 1);
    }

    private void step(View row, int id, String sign, final ScaleBar bar, final int by) {
        Btn b = (Btn) row.findViewById(id);
        b.setText(Glyph.text(a, sign, 24, ""));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                bar.step(by);
            }
        });
    }
}
