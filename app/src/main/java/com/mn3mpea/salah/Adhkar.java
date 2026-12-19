package com.mn3mpea.salah;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * أذكار الصباح والمساء: النص والتكرار والمصدر زي ما هم من مجموعة منشورة
 * (open-azkar بترخيص CC0، ومبنيّة على حصن المسلم)، مش مكتوبين بإيد.
 */
public final class Adhkar {

    public static final class Item {
        public final String section, text, source;
        public final int count;

        Item(String section, String text, int count, String source) {
            this.section = section;
            this.text = text;
            this.count = count;
            this.source = source;
        }
    }

    private static List<Item> items;

    public static synchronized List<Item> all(Context c) {
        if (items != null) return items;
        List<Item> out = new ArrayList<>();
        try {
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    c.getAssets().open("adhkar.json"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("s"), o.optString("t"),
                        Math.max(1, o.optInt("c", 1)), o.optString("r")));
            }
        } catch (Exception ignored) {
        }
        items = out;
        return out;
    }
}
