package com.nemesis.epp;

import android.os.Process;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Logs. Live: the head unit's log buffer now (logcat through root, so it works with logging off). Recorded: what the
 * logger wrote to /data/nemesis/epp/logs. A filter keeps the lines of one area by tag (or errors by level). At its end the
 * page goes along with what is added; scrolled away from it, it stays where it is. The lines come from LogReader, off the
 * UI thread, and only the rows on screen are laid out.
 */
final class LogPane extends Pane {
    private static final long REFRESH_MS = 3000;
    /** Rows, some ten screens of them: a longer log has the handle. */
    private static final int MANY = 150;
    private static final LogReader.Filter[] FILTERS = {LogReader.Filter.ALL, LogReader.Filter.EPP, LogReader.Filter.CARPLAY,
            LogReader.Filter.AA, LogReader.Filter.ERRORS};
    private static final int[] FILTER_NAMES = {R.string.f_all, R.string.f_epp, R.string.f_carplay, R.string.f_aa,
            R.string.f_errors};
    private LogReader reader; // the loads' own, one at a time
    private List<String> lines = new ArrayList<String>();
    /** In place of the lines, as long as there are none; null while they are read. */
    private String why;
    private Handle handle;
    private boolean live = !Epp.preview(), front;
    private int filter;
    /** a load is running; and something was asked for meanwhile, so its answer is out of date */
    private boolean loading, again;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (handle.still() && atEnd()) load();
            else MainActivity.HANDLER.postDelayed(this, REFRESH_MS);
        }
    };

    LogPane(MainActivity a) {
        super(a);
    }

    CharSequence title() {
        return a.getString(R.string.tab_logs);
    }

    @Override
    int body() {
        return R.layout.log_body;
    }

    @Override
    int bar() {
        return R.layout.log_tools;
    }

    void bind() {
        list = (ListView) view.findViewById(R.id.log_lines);
        list.setEmptyView(view.findViewById(R.id.log_wait));
        list.setAdapter(rows);
        handle = (Handle) view.findViewById(R.id.log_handle);
        handle.fill(list);
        ((Wait) view.findViewById(R.id.log_wait)).say(why);
        handle.show(lines.size() > MANY);
        boolean small = Ui.narrow(a);
        tools.findViewById(R.id.btn_copy).setVisibility(small ? View.GONE : View.VISIBLE);
        tools.findViewById(R.id.btn_delete).setVisibility(small ? View.GONE : View.VISIBLE);
        Btn menu = (Btn) tools.findViewById(R.id.btn_menu);
        menu.setVisibility(small ? View.VISIBLE : View.GONE);
        menu.setText(Glyph.text(a, Glyph.MENU, 24, ""));
        View.OnClickListener tap = new View.OnClickListener() {
            public void onClick(View v) {
                if (v.getId() == R.id.btn_source) sources(v);
                else if (v.getId() == R.id.btn_filter) filters(v);
                else if (v.getId() == R.id.btn_copy) a.recorded.copy();
                else if (v.getId() == R.id.btn_delete) askDelete();
                else menu(v);
            }
        };
        for (int id : new int[]{R.id.btn_source, R.id.btn_filter, R.id.btn_copy, R.id.btn_delete, R.id.btn_menu})
            tools.findViewById(id).setOnClickListener(tap);
        names();
    }

    private void menu(View v) {
        a.menu(v, new int[]{R.string.copy_usb, R.string.delete}, -1, new Ui.Pick() {
            public void at(int i) {
                if (i == 0) a.recorded.copy();
                else askDelete();
            }
        });
    }

    private void sources(View v) {
        a.menu(v, new int[]{R.string.src_live, R.string.src_recorded}, live ? 0 : 1, new Ui.Pick() {
            public void at(int i) {
                source(i == 0);
            }
        });
    }

    private void filters(View v) {
        a.menu(v, FILTER_NAMES, filter, new Ui.Pick() {
            public void at(int i) {
                filter = i;
                reload();
            }
        });
    }

    private void askDelete() {
        a.ask(new Popup(a, a.getString(R.string.delete_ask), a.getString(R.string.delete_detail), a.getString(R.string.delete),
                Btn.RISK, new Runnable() {
            public void run() {
                a.recorded.delete();
            }
        }));
    }

    void source(boolean live) {
        this.live = live;
        reload();
    }

    private void names() {
        name(R.id.btn_source, live ? R.string.src_live : R.string.src_recorded);
        name(R.id.btn_filter, FILTER_NAMES[filter]);
    }

    private void name(int id, int text) {
        ((Btn) tools.findViewById(id)).setText(Glyph.after(a, a.getString(text), Glyph.DOWN, 22));
    }

    /** The copy and the delete, and whether there is anything for them. */
    @Override
    void changed() {
        Btn copy = (Btn) tools.findViewById(R.id.btn_copy), delete = (Btn) tools.findViewById(R.id.btn_delete);
        copy.setText(Glyph.text(a, Glyph.USB, 22, a.getString(a.recorded.copying() ? R.string.copying : R.string.copy_usb)));
        delete.setText(a.recorded.deleting() ? R.string.deleting : R.string.delete);
        boolean usable = a.recorded.usable();
        copy.usable(usable);
        delete.usable(usable);
        ((Btn) tools.findViewById(R.id.btn_menu)).usable(usable);
        // Deleted, while this page was away from their end
        if (front && !live && !a.recorded.any() && !lines.isEmpty()) load();
    }

    @Override
    void front(boolean on) {
        front = on;
        MainActivity.HANDLER.removeCallbacks(tick);
        if (on && (lines.isEmpty() || atEnd())) load();
        else if (on) MainActivity.HANDLER.postDelayed(tick, REFRESH_MS);
    }

    private boolean atEnd() {
        return list.getChildCount() == 0 || list.getLastVisiblePosition() >= rows.getCount() - 1;
    }

    /** From another source or filter: nothing of what is there now stays. */
    private void reload() {
        if (view == null) return;
        names();
        put(new ArrayList<String>(), null);
        if (front) load();
    }

    private void put(List<String> l, String why) {
        this.why = why;
        ((Wait) view.findViewById(R.id.log_wait)).say(why);
        if (l.equals(lines)) return;
        lines = l;
        rows.notifyDataSetChanged();
        handle.show(lines.size() > MANY);
        list.setSelection(rows.getCount() - 1);
    }

    private void load() {
        MainActivity.HANDLER.removeCallbacks(tick);
        if (loading) {
            again = true;
            return;
        }
        loading = true;
        final boolean l = live;
        final LogReader.Filter f = FILTERS[filter];
        new Thread(new Runnable() {
            public void run() {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                if (reader == null) reader = new LogReader(Epp.switches(a));
                List<String> got = null;
                boolean failed = false;
                try {
                    if (!l) got = reader.recorded(Epp.logsDir(a), f);
                    else if (!Epp.preview()) failed = (got = reader.live(f)) == null;
                } catch (IOException e) { // a segment gzipped or deleted just now: the next load finds it
                    failed = true;
                }
                final List<String> next = got == null ? new ArrayList<String>() : got;
                final String none = a.getString(failed ? R.string.note_unreadable : got != null ? R.string.note_nothing
                        : l ? R.string.note_preview_live : R.string.note_none_recorded);
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        loading = false;
                        boolean stale = again;
                        again = false;
                        if (!front) return;
                        if (stale) {
                            load();
                            return;
                        }
                        // Somebody scrolled away meanwhile, to read what is there.
                        if (lines.isEmpty() || next.isEmpty() || handle.still() && atEnd()) put(next, none);
                        MainActivity.HANDLER.postDelayed(tick, REFRESH_MS);
                    }
                });
            }
        }).start();
    }

    /** Over the oldest line, when there are more than are read. */
    private boolean cut() {
        return lines.size() >= LogReader.MAX_LINES;
    }

    private final BaseAdapter rows = new BaseAdapter() {
        public int getCount() {
            return lines.size() + (cut() ? 1 : 0);
        }

        public Object getItem(int i) {
            return !cut() ? lines.get(i) : i > 0 ? lines.get(i - 1) : a.getString(R.string.log_cut, LogReader.MAX_LINES);
        }

        public long getItemId(int i) {
            return i;
        }

        @Override
        public boolean isEnabled(int i) {
            return false;
        }

        public View getView(int i, View old, ViewGroup parent) {
            TextView v = (TextView) (old != null ? old : a.getLayoutInflater().inflate(R.layout.log_line, parent, false));
            String l = (String) getItem(i);
            char lv = cut() && i == 0 ? 'D' : LogReader.level(l);
            v.setText(l);
            v.setTextColor(a.getResources().getColor(lv == 'E' || lv == 'F' ? R.color.risk : lv == 'W' ? R.color.warn
                    : lv == 'D' || lv == 'V' ? R.color.sub : R.color.log_ink));
            return v;
        }
    };
}
