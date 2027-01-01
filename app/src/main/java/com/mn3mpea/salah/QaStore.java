package com.mn3mpea.salah;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * سجل المحادثات مع «اسأل». كله على التليفون في ملف جوّه التطبيق،
 * ومش بيتشال لما التطبيق يتحدّث (نفس الباكدج)، ومش بيطلع منه حاجة.
 */
public class QaStore {

    private static final String FILE = "qa_chats.json";
    private static final int MAX_CONVS = 40;
    private static final int MAX_TURNS = 60;

    public static synchronized JSONArray load(Context c) {
        File f = new File(c.getFilesDir(), FILE);
        if (!f.exists()) return new JSONArray();
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            String json = new String(bos.toByteArray(), StandardCharsets.UTF_8);
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("conversations");
            return arr == null ? new JSONArray() : arr;
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    public static synchronized void save(Context c, JSONArray convs) {
        try {
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("conversations", convs);
            File f = new File(c.getFilesDir(), FILE);
            File tmp = new File(c.getFilesDir(), FILE + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(root.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.getFD().sync();
            out.close();
            if (f.exists() && !f.delete()) {
                // مش مشكلة: الـrename هيستبدلها
            }
            if (!tmp.renameTo(f)) {
                FileOutputStream out2 = new FileOutputStream(f);
                out2.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out2.close();
                tmp.delete();
            }
        } catch (Throwable ignored) {
        }
    }

    /** محادثة جديدة، بترجع المصفوفة بعد ما اتضاف فيها. */
    public static JSONObject create(String firstQuestion, long now) throws Exception {
        JSONObject conv = new JSONObject();
        conv.put("id", "c" + now);
        conv.put("at", now);
        conv.put("title", title(firstQuestion));
        conv.put("turns", new JSONArray());
        return conv;
    }

    public static void addTurn(JSONObject conv, String question, String answerJson) throws Exception {
        JSONArray turns = conv.optJSONArray("turns");
        if (turns == null) {
            turns = new JSONArray();
            conv.put("turns", turns);
        }
        JSONObject t = new JSONObject();
        t.put("q", question);
        t.put("a", answerJson == null ? "" : answerJson);
        turns.put(t);
        while (turns.length() > MAX_TURNS) turns.remove(0);
        conv.put("at", System.currentTimeMillis());
        if ("محادثة جديدة".equals(conv.optString("title"))) {
            conv.put("title", title(question));
        }
    }

    public static void trim(JSONArray convs) {
        while (convs.length() > MAX_CONVS) convs.remove(0);
    }

    public static String title(String q) {
        String s = q == null ? "" : q.trim().replace('\n', ' ');
        if (s.isEmpty()) return "محادثة جديدة";
        return s.length() <= 40 ? s : s.substring(0, 40) + "…";
    }

    public static int turnCount(JSONObject conv) {
        JSONArray t = conv.optJSONArray("turns");
        return t == null ? 0 : t.length();
    }
}
