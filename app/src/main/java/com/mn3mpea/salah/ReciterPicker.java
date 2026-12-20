package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** اختيار القارئ: قائمة فيها بحث بالاسم، وزر لتنزيل السورة، والاختيار بيتحفظ. */
public final class ReciterPicker {

    public interface OnPick {
        void onPick(Audio.Reciter r);
    }

    private static String norm(String s) {
        if (s == null) return "";
        String t = s.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ى', 'ي').replace('ة', 'ه').replace('ـ', ' ');
        StringBuilder b = new StringBuilder();
        for (char ch : t.toCharArray()) {
            if (ch >= 0x064B && ch <= 0x0652) continue;
            b.append(ch);
        }
        return b.toString().trim();
    }

    public static void show(final Activity a, final OnPick cb, final Runnable download) {
        final List<Audio.Reciter> all = Audio.reciters(a);
        final List<Audio.Reciter> shown = new ArrayList<>(all);
        final List<String> labels = new ArrayList<>();
        final Audio.Reciter cur = Audio.current(a);
        for (Audio.Reciter r : shown) labels.add(label(r, cur));

        int pad = Math.round(16 * a.getResources().getDisplayMetrics().density);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, 0);

        final EditText search = new EditText(a);
        search.setHint("دوّر على القارئ بالاسم");
        search.setSingleLine(true);
        box.addView(search);

        final ListView list = new ListView(a);
        final ArrayAdapter<String> ad = new ArrayAdapter<>(a, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(ad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.round(300 * a.getResources().getDisplayMetrics().density));
        box.addView(list, lp);

        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("القارئ")
                .setView(box)
                .setNegativeButton("إلغاء", null)
                .create();

        if (download != null) {
            TextView dl = new TextView(a);
            dl.setText("⤓ نزّل السورة دي (تشتغل بدون نت)");
            dl.setTextSize(15);
            dl.setPadding(pad, pad, pad, pad);
            dl.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    download.run();
                }
            });
            box.addView(dl);
        }

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                String q = norm(e.toString());
                shown.clear();
                labels.clear();
                for (Audio.Reciter r : all) {
                    if (q.isEmpty() || norm(r.name).contains(q)) {
                        shown.add(r);
                        labels.add(label(r, cur));
                    }
                }
                ad.notifyDataSetChanged();
            }
        });

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> p, View v, int pos, long id) {
                if (pos < 0 || pos >= shown.size()) return;
                Audio.Reciter r = shown.get(pos);
                Audio.setCurrent(a, r);
                dlg.dismiss();
                if (cb != null) cb.onPick(r);
            }
        });
        dlg.show();
    }

    private static String label(Audio.Reciter r, Audio.Reciter cur) {
        boolean on = cur != null && cur.id.equals(r.id);
        String tail = (r.surahs == null || r.surahs.isEmpty()) ? "" : "  (جزء من المصحف)";
        return (on ? "✓ " : "") + r.name + tail;
    }
}
