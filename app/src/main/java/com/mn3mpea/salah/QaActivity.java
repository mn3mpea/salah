package com.mn3mpea.salah;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * السؤال في الدين: إجابة من خدمة التطبيق مع مصادرها كاملة تحتها.
 * السؤال محتاج إنترنت، ومفيش أي حاجة بتتبعت غير معرّف عشوائي للتليفون.
 */
public class QaActivity extends Activity {

    private static final String ENDPOINT = "https://salah-ai.mn3m.workers.dev/chat";

    private LinearLayout chat;
    private ScrollView scroll;
    private View empty;
    private TextView thinking, btnSend;
    private EditText input;
    private boolean busy;
    private final List<String[]> history = new ArrayList<>();
    private JSONArray convs;
    private LinearLayout streamBlock;
    private TextView streamBody;
    private int convIndex = -1;
    private TextView tvConvTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qa);

        chat = findViewById(R.id.chatContainer);
        scroll = findViewById(R.id.chatScroll);
        empty = findViewById(R.id.emptyState);
        thinking = findViewById(R.id.tvThinking);
        btnSend = findViewById(R.id.btnSend);
        input = findViewById(R.id.etMessage);
        addTopFade();

        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ask(input.getText().toString());
            }
        });
        String presetExtra = getIntent().getStringExtra("ask");
        final String preset = presetExtra == null ? null : presetExtra.replace('_', ' ');
        if (!TextUtils.isEmpty(preset)) {
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    ask(preset);
                }
            }, 600);
        }
        // لقطة شاشة بس: بطاقة مصدر بفيها رابط، عشان سطر «افتح المصدر» يبان من غير ما نستنى الفتاوى
        if (getIntent().getBooleanExtra("demo_cit", false)) {
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    addAnswer(demoAnswer(), "مثال");
                }
            }, 600);
        }
        if (getIntent().getBooleanExtra("teach", false)) {
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    showLessons();
                }
            }, 500);
        }
        findViewById(R.id.tvTeach).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLessons();
            }
        });

        tvConvTitle = findViewById(R.id.tvConvTitle);
        convs = QaStore.load(this);
        findViewById(R.id.tvHistory).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHistory();
            }
        });
        findViewById(R.id.tvNew).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startNew();
            }
        });
        if (TextUtils.isEmpty(preset) && !getIntent().getBooleanExtra("teach", false)
                && convs.length() > 0) {
            openConv(convs.length() - 1);
        }
        if (getIntent().getBooleanExtra("showHistory", false)) {
            input.postDelayed(new Runnable() {
                @Override
                public void run() {
                    showHistory();
                }
            }, 500);
        }
    }

    /** حافة فوق: السطر اللي بيتقطع عند الهيدر بيذوب في الخلفية بدل ما يبان مقصوص. */
    private void addTopFade() {
        View fade = new View(this);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Ui.col(this, R.attr.appBg), Ui.col(this, R.attr.appBg) & 0x00FFFFFF});
        fade.setBackground(g);
        android.widget.FrameLayout parent = (android.widget.FrameLayout) scroll.getParent();
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT, dp(22));
        lp.gravity = Gravity.TOP;
        parent.addView(fade, lp);
    }

    /** نفتح محادثة قديمة زي ما كانت: أسئلته وردودها. */
    private void openConv(int i) {
        if (i < 0 || i >= convs.length()) return;
        convIndex = i;
        chat.removeAllViews();
        history.clear();
        JSONObject conv = convs.optJSONObject(i);
        if (conv == null) return;
        tvConvTitle.setText(conv.optString("title", "محادثة جديدة"));
        JSONArray turns = conv.optJSONArray("turns");
        if (turns == null || turns.length() == 0) {
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);
        for (int k = 0; k < turns.length(); k++) {
            JSONObject t = turns.optJSONObject(k);
            if (t == null) continue;
            String q = t.optString("q", "");
            String raw = t.optString("a", "");
            if (!TextUtils.isEmpty(q)) addQuestion(q);
            if (!TextUtils.isEmpty(raw)) {
                try {
                    addAnswer(new JSONObject(raw), q);
                } catch (Throwable ignored) {
                }
            }
        }
        scrollDown();
    }

    private void startNew() {
        convIndex = -1;
        chat.removeAllViews();
        history.clear();
        empty.setVisibility(View.VISIBLE);
        if (tvConvTitle != null) tvConvTitle.setText("محادثة جديدة");
    }

    /** نحفظ السؤال والرد كامل على التليفون. */
    private void persistTurn(String question, String raw) {
        try {
            JSONObject conv;
            if (convIndex >= 0 && convIndex < convs.length()) {
                conv = convs.getJSONObject(convIndex);
            } else {
                conv = QaStore.create(question, System.currentTimeMillis());
                convs.put(conv);
                convIndex = convs.length() - 1;
            }
            QaStore.addTurn(conv, question, raw);
            QaStore.trim(convs);
            if (convIndex >= convs.length()) convIndex = convs.length() - 1;
            QaStore.save(this, convs);
            tvConvTitle.setText(conv.optString("title", "محادثة جديدة"));
        } catch (Throwable ignored) {
        }
    }

    /** السجل: محادثاته اللي فاتت، يتنقل بينها ويكمّل. */
    private void showHistory() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Ui.col(this, R.attr.appCard));
        panel.setPadding(dp(24), dp(22), dp(24), dp(12));

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        TextView title = new TextView(this);
        title.setText("السجل");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Type.display(this));
        title.setTextColor(Ui.col(this, R.attr.appGold));
        title.setPadding(0, 0, 0, dp(10));
        panel.addView(title);

        if (convs.length() == 0) {
            TextView none = new TextView(this);
            none.setText("لسه مفيش محادثات. أول سؤال يبدأ واحدة.");
            none.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            none.setTypeface(Type.ui(this));
            none.setTextColor(Ui.col(this, R.attr.appDim));
            none.setPadding(0, dp(8), 0, dp(16));
            panel.addView(none);
        }

        for (int i = convs.length() - 1; i >= 0; i--) {
            final int index = i;
            final JSONObject conv = convs.optJSONObject(i);
            if (conv == null) continue;

            TextView row = new TextView(this);
            int turns = QaStore.turnCount(conv);
            String when = "";
            try {
                when = new SimpleDateFormat("d MMM · h:mm a", new Locale("ar"))
                        .format(new java.util.Date(conv.optLong("at", 0)));
            } catch (Throwable ignored) {
            }
            row.setText(conv.optString("title", "محادثة") + "\n"
                    + when + " · " + Quran.arabicNum(turns) + " سؤال");
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            row.setTypeface(Type.ui(this));
            row.setTextColor(i == convIndex ? Ui.col(this, R.attr.appGold) : Ui.col(this, R.attr.appFg));
            row.setLineSpacing(dp(4), 1f);
            row.setPadding(0, dp(13), 0, dp(13));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    openConv(index);
                }
            });
            panel.addView(row);

            View line = new View(this);
            line.setBackgroundColor(Ui.col(this, R.attr.appLine));
            panel.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        }

        TextView fresh = new TextView(this);
        fresh.setText("+  محادثة جديدة");
        fresh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        fresh.setTypeface(Type.ui(this));
        fresh.setTextColor(Ui.col(this, R.attr.appGold));
        fresh.setPadding(0, dp(16), 0, dp(10));
        fresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                startNew();
            }
        });
        panel.addView(fresh);

        ScrollView sv = new ScrollView(this);
        sv.addView(panel);
        dialog.setContentView(sv);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Ui.col(this, R.attr.appCard)));
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    /** تعلّم من الأول: شيت بنفس لغة التطبيق، مش نافذة رمادية. */
    private void showLessons() {
        final String[] names = {"الوضوء", "الصلاة", "الغسل", "الصيام", "الزكاة", "الوسواس"};

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Ui.col(this, R.attr.appCard));
        panel.setPadding(dp(24), dp(22), dp(24), dp(10));

        TextView title = new TextView(this);
        title.setText("تعلّم من الأول");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Type.display(this));
        title.setTextColor(Ui.col(this, R.attr.appGold));
        title.setPadding(0, 0, 0, dp(10));
        panel.addView(title);

        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        for (int i = 0; i < names.length; i++) {
            final String name = names[i];
            TextView row = new TextView(this);
            row.setText(name);
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            row.setTypeface(Type.ui(this));
            row.setTextColor(Ui.col(this, R.attr.appFg));
            row.setPadding(0, dp(15), 0, dp(15));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    ask(name);
                }
            });
            panel.addView(row);
            View line = new View(this);
            line.setBackgroundColor(Ui.col(this, R.attr.appLine));
            panel.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
        }

        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Ui.col(this, R.attr.appCard)));
        }
        dialog.show();
    }

    private void ask(String text) {
        final String message = text == null ? "" : text.trim();
        if (message.isEmpty() || busy) return;
        input.setText("");
        empty.setVisibility(View.GONE);
        hideKeyboard();
        addQuestion(message);
        busy = true;
        btnSend.setEnabled(false);
        btnSend.setTextColor(0xFF6E6E6E);
        thinking.setVisibility(View.VISIBLE);
        scrollDown();

        new Thread(new Runnable() {
            @Override
            public void run() {
                String body = null;
                String failure = null;
                for (int attempt = 0; attempt < 2 && body == null && failure == null; attempt++) {
                    try {
                        body = postStream(message);
                        if (body == null) body = post(message);
                    } catch (ServerError se) {
                        // 5xx: جرّب مرة كمان، وبعدها قول له بهدوء
                        if (attempt == 1) failure = "server";
                    } catch (Throwable t) {
                        // الستريم مش متاح؟ الرد العادي زي الأول
                        try {
                            body = post(message);
                        } catch (ServerError se2) {
                            if (attempt == 1) failure = "server";
                        } catch (Throwable t2) {
                            failure = "network";
                        }
                    }
                }
                final String b = body;
                final String f = failure;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        btnSend.setEnabled(true);
                        btnSend.setTextColor(Ui.col(QaActivity.this, R.attr.appOnFg));
                        thinking.setVisibility(View.GONE);
                        streamClear();
                        boolean answered = false;
                        if (b != null) {
                            try {
                                addAnswer(new JSONObject(b), message);
                                persistTurn(message, b);
                                answered = true;
                            } catch (Throwable t) {
                                addNote("مش قادر أقرا الرد دلوقتي. جرب تاني بعد شوية.");
                            }
                        } else if ("server".equals(f)) {
                            addNote("الخدمة مش رادة دلوقتي. جرب تاني بعد شوية.");
                        } else {
                            addNote("مش قادر أوصل للنت. اتأكد من الاتصال وجرب تاني.");
                        }
                        if (!answered) scrollDown();
                    }
                });
            }
        }).start();
    }

    private static class ServerError extends Exception {
        ServerError(String m) {
            super(m);
        }
    }

    /** جسم الطلب: سؤاله وآخر ٤ أسئلة وردودها عشان المتابعة تفضل في السياق. */
    private String bodyFor(String message) throws Exception {
        JSONObject body = new JSONObject();
        body.put("device_id", deviceId());
        body.put("message", message);
        JSONArray hist = new JSONArray();
        for (String[] h : history) {
            JSONObject o = new JSONObject();
            o.put("role", h[0]);
            o.put("content", h[1]);
            if (h.length > 2 && !TextUtils.isEmpty(h[2])) {
                try {
                    o.put("citations", new JSONArray(h[2]));
                } catch (Throwable ignored) {
                }
            }
            hist.put(o);
        }
        body.put("history", hist);
        return body.toString();
    }

    private String post(String message) throws Exception {
        URL url = new URL(ENDPOINT);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(45000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setRequestProperty("Accept", "application/json");

        byte[] out = bodyFor(message).getBytes("UTF-8");
        c.setFixedLengthStreamingMode(out.length);
        OutputStream os = c.getOutputStream();
        os.write(out);
        os.close();

        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = read(is);
        c.disconnect();
        if (code >= 500) throw new ServerError("5xx " + code);
        if (code >= 400) throw new Exception("4xx " + code);
        return text;
    }

    /** نفس الطلب على /chat/stream: الإجابة بتتكتب وهي بتوصل. */
    private String postStream(String message) throws Exception {
        URL url = new URL(ENDPOINT + "/stream");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(45000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setRequestProperty("Accept", "text/event-stream");

        byte[] out = bodyFor(message).getBytes("UTF-8");
        c.setFixedLengthStreamingMode(out.length);
        OutputStream os = c.getOutputStream();
        os.write(out);
        os.close();

        int code = c.getResponseCode();
        if (code >= 500) {
            c.disconnect();
            throw new ServerError("5xx " + code);
        }
        if (code >= 400) {
            c.disconnect();
            throw new Exception("4xx " + code);
        }

        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        String event = null;
        String doneJson = null;
        String line;
        while ((line = r.readLine()) != null) {
            if (line.isEmpty()) {
                event = null;
                continue;
            }
            if (line.startsWith("event:")) {
                event = line.substring(6).trim();
                continue;
            }
            if (!line.startsWith("data:")) continue;
            String data = line.substring(5).trim();
            if ("delta".equals(event)) {
                try {
                    final String t = new JSONObject(data).optString("t", "");
                    if (!t.isEmpty()) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                streamAppend(t);
                            }
                        });
                    }
                } catch (Throwable ignored) {
                }
            } else if ("done".equals(event)) {
                doneJson = data;
                break;
            }
        }
        try {
            r.close();
        } catch (Throwable ignored) {
        }
        c.disconnect();
        return doneJson;
    }

    /** الإجابة اللي بتتكتب دلوقتي، بتتشال وتحل محلها النسخة النهائية. */
    private void streamStart() {
        if (streamBlock != null) return;
        streamBlock = new LinearLayout(this);
        streamBlock.setOrientation(LinearLayout.VERTICAL);
        streamBody = new TextView(this);
        streamBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        streamBody.setTypeface(Type.ui(this));
        streamBody.setTextColor(Ui.col(this, R.attr.appFg));
        streamBody.setLineSpacing(dp(9), 1f);
        streamBody.setGravity(Gravity.RIGHT);
        streamBlock.addView(streamBody);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(18);
        chat.addView(streamBlock, bp);
        thinking.setVisibility(View.GONE);
    }

    private void streamAppend(String t) {
        streamStart();
        streamBody.append(t);
        scrollDown();
    }

    private void streamClear() {
        if (streamBlock != null) {
            chat.removeView(streamBlock);
            streamBlock = null;
            streamBody = null;
        }
    }

    private static String read(InputStream is) throws Exception {
        if (is == null) return "";
        BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line).append('\n');
        r.close();
        return sb.toString();
    }

    /** معرّف عشوائي للتليفون، بيتخزن جوّه التطبيق، ومفيش أي حاجة تانية بتتبعت. */
    private String deviceId() {
        String id = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getString("qa_device", "");
        if (TextUtils.isEmpty(id)) {
            id = UUID.randomUUID().toString();
            getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putString("qa_device", id).apply();
        }
        return id;
    }

    private void remember(String role, String text, JSONArray citations) {
        history.add(new String[]{role, text, citations == null ? "" : citations.toString()});
        while (history.size() > 8) history.remove(0);
    }

    // ——— الرسم ———

    private void addQuestion(String text) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        wrap.setPadding(dp(56), 0, 0, 0);

        TextView q = new TextView(this);
        q.setText(text);
        q.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        q.setTypeface(Type.ui(this));
        q.setTextColor(Ui.col(this, R.attr.appFg));
        q.setLineSpacing(dp(5), 1f);
        q.setBackgroundResource(R.drawable.bg_card);
        q.setPadding(dp(16), dp(12), dp(16), dp(12));
        q.setGravity(Gravity.RIGHT);
        wrap.addView(q, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wp.topMargin = dp(10);
        chat.addView(wrap, wp);
        remember("user", text, null);
    }

    /** عرض تجريبي للقطة الشاشة: نص محايد وبطاقة فيها رابط. مفيش أي كلام ديني ثابت جوه التطبيق. */
    private static JSONObject demoAnswer() {
        JSONObject o = new JSONObject();
        try {
            o.put("answer", "ده مثال عشان نشوف شكل البطاقة اللي فيها رابط. الكلام الحقيقي بييجي من الخدمة.");
            JSONArray c = new JSONArray();
            JSONObject one = new JSONObject();
            one.put("n", 1);
            one.put("kind", "f");
            one.put("ref", "صفحة تجريبية");
            one.put("ar", "نص تجريبي جوه البطاقة، والرابط تحته.");
            one.put("url", "https://www.dar-alifta.org");
            c.put(one);
            o.put("citations", c);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private void addAnswer(JSONObject o, String question) {
        String answer = o.optString("answer", "").trim();
        if (answer.isEmpty()) {
            addNote("مفيش رد واضح. جرب تسأل بطريقة تانية.");
            return;
        }
        remember("assistant", answer, o.optJSONArray("citations"));

        final boolean refused = o.optBoolean("refused", false);
        final JSONArray cits = refused ? null : o.optJSONArray("citations");

        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(18);

        String lesson = o.optString("lesson", "");
        if (!TextUtils.isEmpty(lesson)) {
            TextView tag = new TextView(this);
            tag.setText("درس · " + lessonName(lesson));
            tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tag.setTypeface(Type.ui(this));
            tag.setTextColor(Ui.col(this, R.attr.appDim));
            tag.setPadding(0, 0, 0, dp(6));
            block.addView(tag);
        }

        // الكلام هو الرسالة: خط عادي، مساحة تتنفس
        final TextView body = new TextView(this);
        body.setText(answer);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        body.setTypeface(Type.ui(this));
        body.setTextColor(Ui.col(this, R.attr.appFg));
        body.setLineSpacing(dp(9), 1f);
        body.setGravity(Gravity.RIGHT);
        block.addView(body);

        final StringBuilder copy = new StringBuilder(answer);
        final boolean hasCits = cits != null && cits.length() > 0;

        if (hasCits) {
            // المصادر: سطر رمادي صغير، والقصة كلها وراه
            final LinearLayout passages = new LinearLayout(this);
            passages.setOrientation(LinearLayout.VERTICAL);
            passages.setVisibility(View.GONE);
            for (int i = 0; i < cits.length(); i++) {
                JSONObject c = cits.optJSONObject(i);
                if (c == null) continue;
                String ref = arabicDigits(arabicOnly(c.optString("ref", "")));
                if (!TextUtils.isEmpty(ref)) copy.append("\n").append("المصدر: ").append(ref);
                // بطاقة فاضية مش بتتعرض: في استشهادات بتبقى اسم الباب بس من غير نص
                if (!hasContent(c)) continue;
                passages.addView(citation(c));
            }

            // سطر واحد صغير: المصدر الأول بس، والباقي وراه في التفصيل
            final boolean canOpen = passages.getChildCount() > 0;
            final String srcBase = sourceLabel(cits);
            final boolean openNow = canOpen && getIntent().getBooleanExtra("openSources", false);
            passages.setVisibility(openNow ? View.VISIBLE : View.GONE);
            final TextView src = new TextView(this);
            src.setText(srcBase + (canOpen ? (openNow ? "  \u25b4" : "  \u25be") : ""));
            src.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            src.setTypeface(Type.ui(this));
            src.setTextColor(Ui.col(this, openNow ? R.attr.appFg : R.attr.appDim));
            src.setPadding(0, dp(10), 0, 0);
            src.setGravity(Gravity.RIGHT);
            if (canOpen) {
                src.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean open = passages.getVisibility() == View.VISIBLE;
                        passages.setVisibility(open ? View.GONE : View.VISIBLE);
                        src.setText(srcBase + (open ? "  \u25be" : "  \u25b4"));
                        src.setTextColor(Ui.col(QaActivity.this,
                                open ? R.attr.appDim : R.attr.appFg));
                    }
                });
            }
            block.addView(src);
            if (canOpen) block.addView(passages);
        }

        if (!refused) {
            TextView copyBtn = new TextView(this);
            // «مع المراجع» بس لما يكون فيه مراجع فعلاً
            copyBtn.setText(hasCits ? "نسخ مع المراجع" : "نسخ");
            copyBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            copyBtn.setTypeface(Type.ui(this));
            copyBtn.setTextColor(Ui.col(this, R.attr.appDim));
            copyBtn.setPadding(0, dp(10), dp(2), 0);
            copyBtn.setGravity(Gravity.END);
            copyBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    copyToClipboard(copy.toString());
                }
            });
            block.addView(copyBtn);
        }

        body.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                copyToClipboard(copy.toString());
                return true;
            }
        });

        View line = new View(this);
        line.setBackgroundColor(Ui.col(this, R.attr.appLine));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(18);
        chat.addView(block, bp);
        chat.addView(line, lp);

        // الشاشة تروح على أول الإجابة، مش على آخر المراجع
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.smoothScrollTo(0, Math.max(0, block.getTop() - dp(12)));
            }
        });
    }

    /** «المصدر: صحيح البخاري ١٩٨٥» أو «المصادر: … · …» */
    private String sourceLabel(JSONArray cits) {
        String first = "";
        int n = 0;
        for (int i = 0; i < cits.length(); i++) {
            JSONObject c = cits.optJSONObject(i);
            if (c == null) continue;
            String ref = arabicDigits(arabicOnly(c.optString("ref", ""))).trim();
            if (TextUtils.isEmpty(ref)) ref = arabicOnly(c.optString("title", "")).trim();
            if (TextUtils.isEmpty(ref)) continue;
            if (n == 0) first = ref;
            n++;
        }
        if (n == 0) return "";
        return "\u0627\u0644\u0645\u0635\u062f\u0631: " + first
                + (n > 1 ? "  +" + arabicDigits(String.valueOf(n - 1)) : "");
    }

    /** المصدر تحت الإجابة: سطر واحد بيجاوب، وتحته اسم الكتاب والصفحة، وزر للتفصيل. */
    private View citation(JSONObject c) {
        final String kind = c.optString("kind");
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wp.topMargin = dp(14);
        wrap.setLayoutParams(wp);

        View bar = new View(this);
        bar.setBackgroundColor(Ui.col(this, R.attr.appGoldDim));
        wrap.addView(bar, new LinearLayout.LayoutParams(dp(2), LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, 0, 0);
        wrap.addView(col, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView head = new TextView(this);
        head.setText(kindName(kind) + " · " + arabicDigits(arabicOnly(c.optString("ref", ""))));
        head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        head.setTypeface(Type.ui(this));
        head.setTextColor(Ui.col(this, R.attr.appGoldDim));
        col.addView(head);

        final String full = c.optString("ar", "").trim();
        final String matn = matnOf(full);
        final String quote;
        final String attribution;
        if ("f".equals(kind)) {
            String[] qa = fiqhQuote(full);
            quote = qa[0];
            attribution = qa[1];
        } else {
            quote = trimmed(matn);
            attribution = "";
        }

        final TextView ar = new TextView(this);
        ar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        ar.setTypeface(Type.display(this));
        ar.setTextColor(Ui.col(this, R.attr.appFg));
        ar.setLineSpacing(dp(7), 1f);
        ar.setGravity(Gravity.RIGHT);
        ar.setPadding(0, dp(6), 0, 0);
        ar.setText(quote);
        col.addView(ar);

        if (!TextUtils.isEmpty(attribution)) {
            TextView at = new TextView(this);
            at.setText(arabicDigits(attribution));
            at.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            at.setTypeface(Type.ui(this));
            at.setTextColor(Ui.col(this, R.attr.appDim));
            at.setPadding(0, dp(5), 0, 0);
            col.addView(at);
        }

        final boolean hasMore = full.length() > quote.length() + 10;
        if (hasMore) {
            final TextView more = new TextView(this);
            more.setText("f".equals(kind) ? "التفصيل" : "النص كامل");
            more.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            more.setTypeface(Type.ui(this));
            more.setTextColor(Ui.col(this, R.attr.appGoldDim));
            more.setPadding(0, dp(6), 0, 0);
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ar.setText("f".equals(kind) ? full : matn);
                    more.setVisibility(View.GONE);
                }
            });
            col.addView(more);
        }

        // لو للمصدر صفحة منشورة: سطر واحد يفتحها في المتصفح. من غير رابط، مفيش أي سطر زيادة.
        String link = linkOf(c);
        if (!link.isEmpty()) {
            final String target = link;
            String host = hostOf(target);
            TextView open = new TextView(this);
            open.setText(TextUtils.isEmpty(host) ? "افتح المصدر" : "افتح المصدر \u00b7 " + host);
            open.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            open.setTypeface(Type.ui(this));
            open.setTextColor(Ui.col(this, R.attr.appGoldDim));
            open.setPadding(0, dp(8), 0, 0);
            open.setGravity(Gravity.RIGHT);
            open.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        android.content.Intent i = new android.content.Intent(
                                android.content.Intent.ACTION_VIEW, android.net.Uri.parse(target));
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } catch (Throwable ignored) {
                    }
                }
            });
            col.addView(open);
        }

        String grade = arabicGrade(c.optString("grade", ""));
        if (!TextUtils.isEmpty(grade)) {
            TextView g = new TextView(this);
            g.setText(grade);
            g.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            g.setTypeface(Type.ui(this));
            g.setTextColor(Ui.col(this, R.attr.appDim));
            g.setPadding(0, dp(5), 0, 0);
            col.addView(g);
        }
        return wrap;
    }

    /** من مدخل الفقه الطويل: جملة واحدة تخدم الإجابة، واسم الكتاب والصفحة. */
    private static String[] fiqhQuote(String text) {
        String first = text.split("\\|")[0].trim();
        String attribution = "";
        Matcher m = Pattern.compile("\\(([^)]+)\\)").matcher(first);
        if (m.find()) attribution = m.group(1).trim();
        String quote = first.replaceAll("\\([^)]*\\)", " ").trim();
        quote = quote.replaceAll("\\s{2,}", " ");
        if (quote.length() > 150) {
            int cut = quote.lastIndexOf(' ', 150);
            if (cut < 80) cut = 150;
            quote = quote.substring(0, cut).trim() + " …";
        }
        return new String[]{quote, attribution};
    }

    /** أرقام عربية في المراجع والصفحات. */
    private static String arabicDigits(String text) {
        if (TextUtils.isEmpty(text)) return "";
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append(Quran.arabicNum(ch - '0'));
            else sb.append(ch);
        }
        return sb.toString();
    }

    /** متن الحديث بدون سند: بنبدأ من أول علامة متن معروفة. */
    private static String matnOf(String text) {
        String[] marks = {"قال رسول الله", "أن رسول الله", "عن النبي", "قال النبي", "أن النبي",
                "رسول الله صلى الله عليه وسلم يقول", "قالت", "أن النبي صلى الله عليه وسلم"};
        int best = -1;
        for (String m : marks) {
            int i = text.indexOf(m);
            if (i > 0 && i < 520 && (best < 0 || i < best)) best = i;
        }
        return best > 0 ? text.substring(best) : text;
    }

    /** أول جزء من النص عند حد كلمة، عشان الكارت ما يبقاش أطول من الإجابة. */
    private static String trimmed(String text) {
        if (text.length() <= 220) return text;
        int cut = text.lastIndexOf(' ', 220);
        if (cut < 120) cut = 220;
        return text.substring(0, cut).trim() + " …";
    }

    /** أسماء المحدّثين والحكام بالعربي، ومفيش حرف لاتيني في حاجة بيقراها. */
    private static String arabicGrade(String grade) {
        if (TextUtils.isEmpty(grade)) return "";
        String g = grade;
        g = g.replace("Ahmad Muhammad Shakir", "أحمد محمد شاكر");
        g = g.replace("Zubair Ali Zai", "زبير علي زئي");
        g = g.replace("Al-Albani", "الألباني").replace("Albani", "الألباني");
        g = g.replace("Darussalam", "دار السلام");
        g = g.replace("Muhammad Muhsin Khan", "محمد محسن خان");
        g = g.replace("Sahih", "صحيح").replace("Sahih", "صحيح");
        g = g.replace("Hasan", "حسن");
        g = g.replace("Da'if", "ضعيف").replace("Daif", "ضعيف");
        g = g.replace("Mauquf", "موقوف").replace("Marfu", "مرفوع");
        return arabicOnly(g);
    }

    /** بيسيب العربي والأرقام والعلامات، وبيشيل أي لاتيني. */
    private static String arabicOnly(String text) {
        if (TextUtils.isEmpty(text)) return "";
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean latin = (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z');
            if (!latin) sb.append(ch);
        }
        String out = sb.toString().replaceAll("\\s{2,}", " ").trim();
        out = out.replaceAll("^[\\s\\-–—·,،]+", "").replaceAll("[\\s\\-–—·,،]+$", "");
        return out;
    }

    private void addNote(String text) {
        TextView n = new TextView(this);
        n.setText(text);
        n.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        n.setTypeface(Type.ui(this));
        n.setTextColor(Ui.col(this, R.attr.appDim));
        n.setLineSpacing(dp(5), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        n.setLayoutParams(lp);
        chat.addView(n);
    }

    private void copyToClipboard(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("سؤال في الدين", text));
            Toast.makeText(this, "اتنسخ مع المراجع", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void scrollDown() {
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void hideKeyboard() {
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(input.getWindowToken(), 0);
        } catch (Throwable ignored) {
        }
    }

    /** رابط الصفحة المنشورة لو الاستشهاد فيه واحد، وإلا فاضي. */
    private static String linkOf(JSONObject c) {
        String link = c.optString("url", "").trim();
        if (TextUtils.isEmpty(link)) link = c.optString("link", "").trim();
        if (TextUtils.isEmpty(link)) link = c.optString("source_url", "").trim();
        if (link.startsWith("http://") || link.startsWith("https://")) return link;
        return "";
    }

    /** هل في البطاقة حاجة تتعرض؟ نص أو رابط. */
    private static boolean hasContent(JSONObject c) {
        return !c.optString("ar", "").trim().isEmpty() || !linkOf(c).isEmpty();
    }

    /** اسم الموقع من الرابط، عشان السطر يبان مفهوم من غير ما يتقرأ الرابط كله. */
    private static String hostOf(String url) {
        try {
            String host = android.net.Uri.parse(url).getHost();
            if (host == null) return "";
            if (host.startsWith("www.")) host = host.substring(4);
            return host;
        } catch (Throwable t) {
            return "";
        }
    }

    private static String kindName(String kind) {
        if ("q".equals(kind)) return "قرآن";
        if ("h".equals(kind)) return "حديث";
        if ("f".equals(kind)) return "فقه";
        if ("d".equals(kind)) return "دعاء";
        return "مصدر";
    }

    private static String lessonName(String id) {
        if ("wudu".equals(id)) return "الوضوء";
        if ("prayer".equals(id)) return "الصلاة";
        if ("ghusl".equals(id)) return "الغسل";
        if ("fasting".equals(id)) return "الصيام";
        if ("zakat".equals(id)) return "الزكاة";
        if ("waswas".equals(id)) return "الوسواس";
        return id;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
