package com.nemesis.epp;

/** One line of a list (Rows): what it shows, and what a tap on it does. */
final class Row {
    /** A row, the name of the rows under it, a paragraph; and Status: a group, its facts, the last of them. */
    static final int ROW = 0, HEAD = 1, NOTE = 2, GROUP = 3, FACT = 4, LAST = 5;

    final int type;
    final CharSequence title, summary;
    /** A checkbox on the right, or the round mark of one choice of many on the left; null for none. */
    Boolean box, radio;
    /** One of StatusPane's levels: a group's dot, or the colour of a fact. */
    int level;
    /** How wide a fact's title is. */
    int column;
    /** The sign of a row that opens a page. */
    boolean more;
    Runnable tap;

    private Row(int type, CharSequence title, CharSequence summary) {
        this.type = type;
        this.title = title;
        this.summary = summary;
    }

    static Row head(CharSequence title) {
        return new Row(HEAD, title, "");
    }

    static Row note(CharSequence text) {
        return new Row(NOTE, text, "");
    }

    static Row group(CharSequence name, int level) {
        Row r = new Row(GROUP, name, "");
        r.level = level;
        return r;
    }

    static Row fact(CharSequence label, CharSequence value, int level, int column, boolean last) {
        Row r = new Row(last ? LAST : FACT, label, value);
        r.level = level;
        r.column = column;
        return r;
    }

    static Row of(CharSequence title, CharSequence summary) {
        return new Row(ROW, title, summary);
    }

    Row box(boolean on) {
        box = on;
        return this;
    }

    Row radio(boolean on) {
        radio = on;
        return this;
    }

    Row tap(Runnable r) {
        tap = r;
        return this;
    }

    /** Opens a page. */
    Row more(Runnable r) {
        more = true;
        return tap(r);
    }

    /** All that shows, to tell whether a list has to be drawn again. */
    String looks() {
        return type + "|" + title + "|" + summary + "|" + box + radio + level + " " + column + more + (tap == null) + "\n";
    }
}
