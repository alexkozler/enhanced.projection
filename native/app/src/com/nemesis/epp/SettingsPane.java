package com.nemesis.epp;

import java.util.ArrayList;
import java.util.List;

/** Settings: a row for each switch the feature packages and add-ons registered, and logging. */
final class SettingsPane extends Pane {
    private Rows rows;

    SettingsPane(MainActivity a) {
        super(a);
    }

    CharSequence title() {
        return a.getString(R.string.tab_settings);
    }

    void bind() {
        rows = rows();
    }

    @Override
    void changed() {
        List<Row> out = new ArrayList<Row>();
        out.add(Row.head(a.getString(R.string.features)));
        final Epp.Switch[] scale = a.settings.scale();
        for (Epp.Switch w : a.settings.switches)
            if (scale == null || !"scale".equals(w.ui)) out.add(row(w));
        if (scale != null) out.add(Row.of(a.getString(R.string.scale_title), ScalePane.text(a, scale)).more(new Runnable() {
            public void run() {
                a.open(new ScalePane(a));
            }
        }));
        if (a.settings.switches.isEmpty()) out.add(Row.note(a.getString(R.string.no_switches)));
        out.add(Row.head(a.getString(R.string.logging)));
        out.add(box(Epp.LOGGING, a.getString(R.string.logging_switch), a.getString(R.string.logging_sum)));
        Row logs = Row.of(a.getString(R.string.recorded), a.recorded.text());
        if (a.recorded.any()) logs.more(new Runnable() {
            public void run() {
                a.openRecorded();
            }
        });
        out.add(logs);
        rows.show(out);
    }

    /** A checkbox, or for a switch with choices the one it has and a page with all of them. */
    private Row row(final Epp.Switch w) {
        if (w.choices == null) return box(w.key, w.name, w.summary);
        return Row.of(w.name, w.label(a.settings.get(w.key))).more(new Runnable() {
            public void run() {
                a.open(new ChoicePane(a, w));
            }
        });
    }

    private Row box(final String key, String name, String summary) {
        return Row.of(name, summary).box(a.settings.on(key)).tap(new Runnable() {
            public void run() {
                a.settings.set(key, a.settings.on(key) ? "0" : "1");
            }
        });
    }
}
