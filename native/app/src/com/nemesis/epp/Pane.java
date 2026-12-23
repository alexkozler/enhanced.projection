package com.nemesis.epp;

import android.view.View;
import android.widget.ListView;

/** What a section shows, or a page opened from it: its layout under the title bar, and what stands beside its title. */
abstract class Pane {
    final MainActivity a;
    /** From its layouts when it is first shown, and new ones for day or night. */
    View view, tools;
    /** Its list, when it has one. */
    ListView list;

    Pane(MainActivity a) {
        this.a = a;
    }

    abstract CharSequence title();

    /** Its layout. */
    int body() {
        return R.layout.list;
    }

    /** The layout beside the title, 0 for none. */
    int bar() {
        return 0;
    }

    /** view and tools are new. */
    abstract void bind();

    /** A setting or the recorded logs changed. */
    void changed() {
    }

    /** It is on screen from now on, or not any more. */
    void front(boolean on) {
    }

    /** What the page is about is not there any more. */
    boolean gone() {
        return false;
    }

    /** The adapter of its list, for the page's own bind. */
    Rows rows() {
        Rows r = new Rows(a);
        list = (ListView) view.findViewById(R.id.list);
        ((RowList) list).fill(r);
        list.setEmptyView(view.findViewById(R.id.empty));
        return r;
    }
}
