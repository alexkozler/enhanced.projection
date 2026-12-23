package com.nemesis.epp;

import java.util.ArrayList;
import java.util.List;

/** A switch with one of several values. A tap saves it and goes back. */
final class ChoicePane extends Pane {
    /** Long enough to see the mark move. */
    private static final int BACK_MS = 180;
    private final Epp.Switch w;
    private Rows rows;

    ChoicePane(MainActivity a, Epp.Switch w) {
        super(a);
        this.w = w;
    }

    CharSequence title() {
        return w.name;
    }

    void bind() {
        rows = rows();
    }

    @Override
    boolean gone() {
        Epp.Switch now = a.settings.find(w.key);
        return now == null || now.choices == null || now.choices.length != w.choices.length;
    }

    @Override
    void changed() {
        List<Row> out = new ArrayList<Row>();
        if (w.summary.length() > 0) out.add(Row.note(w.summary));
        String now = w.label(a.settings.get(w.key));
        for (int i = 0; i < w.choices.length; i++) {
            final String value = String.valueOf(i);
            out.add(Row.of(w.choices[i], "").radio(w.choices[i].equals(now)).tap(new Runnable() {
                public void run() {
                    a.settings.set(w.key, value);
                    MainActivity.HANDLER.postDelayed(new Runnable() {
                        public void run() {
                            a.back(ChoicePane.this);
                        }
                    }, BACK_MS);
                }
            }));
        }
        rows.show(out);
    }
}
