package com.keytrace.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int CREATE_FILE = 41;
    private static final String PREFS = "keytrace_local";
    private static final String HISTORY = "history";
    private SharedPreferences prefs;
    private EditText editor, search;
    private LinearLayout historyBox;
    private TextView status;
    private boolean recording = true;
    private JSONArray entries;
    private long lastSavedAt = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        entries = loadEntries();
        buildUi();
        renderHistory("");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(12));
        root.setBackgroundColor(0xFFF5F7FB);

        TextView title = new TextView(this);
        title.setText("KeyTrace"); title.setTextSize(28); title.setTypeface(null, Typeface.BOLD); title.setTextColor(0xFF14233B);
        root.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("Private typing history · Stored on this device"); subtitle.setTextSize(13); subtitle.setTextColor(0xFF667085);
        root.addView(subtitle);

        status = new TextView(this); status.setTextColor(0xFF16734A); status.setTextSize(13); status.setPadding(0, dp(12), 0, dp(8));
        root.addView(status); updateStatus();

        TextView label = new TextView(this); label.setText("TYPE HERE"); label.setTextSize(12); label.setTypeface(null, Typeface.BOLD); label.setTextColor(0xFF475467); label.setPadding(0, dp(8), 0, dp(6)); root.addView(label);
        editor = new EditText(this);
        editor.setHint("Text entered in this box is recorded while recording is on…");
        editor.setGravity(Gravity.TOP | Gravity.START); editor.setMinLines(4); editor.setTextSize(16);
        editor.setPadding(dp(12), dp(12), dp(12), dp(12)); editor.setBackgroundColor(0xFFFFFFFF);
        root.addView(editor, new LinearLayout.LayoutParams(-1, dp(142)));
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { if (recording && s.length() > 0) saveSnapshot(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        LinearLayout actions = new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL); actions.setPadding(0, dp(10), 0, dp(12));
        Button toggle = button("Pause recording");
        toggle.setOnClickListener(v -> { recording = !recording; toggle.setText(recording ? "Pause recording" : "Resume recording"); updateStatus(); });
        actions.addView(toggle, weightParams());
        Button clearEditor = button("Clear editor"); clearEditor.setOnClickListener(v -> editor.setText("")); actions.addView(clearEditor, weightParams());
        root.addView(actions);

        TextView h = new TextView(this); h.setText("HISTORY"); h.setTextSize(12); h.setTypeface(null, Typeface.BOLD); h.setTextColor(0xFF475467); h.setPadding(0, dp(4), 0, dp(6)); root.addView(h);
        search = new EditText(this); search.setSingleLine(true); search.setTextSize(14); search.setHint("Search your recorded entries"); search.setPadding(dp(10), 0, dp(10), 0); search.setBackgroundColor(0xFFFFFFFF); root.addView(search, new LinearLayout.LayoutParams(-1, dp(46)));
        search.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){renderHistory(s.toString());} public void afterTextChanged(Editable e){} });

        ScrollView scroll = new ScrollView(this); historyBox = new LinearLayout(this); historyBox.setOrientation(LinearLayout.VERTICAL); historyBox.setPadding(0, dp(8), 0, dp(8)); scroll.addView(historyBox);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this); bottom.setOrientation(LinearLayout.HORIZONTAL);
        Button export = button("Export TXT"); export.setOnClickListener(v -> exportHistory()); bottom.addView(export, weightParams());
        Button delete = button("Delete history"); delete.setOnClickListener(v -> confirmDelete()); bottom.addView(delete, weightParams());
        root.addView(bottom);
        setContentView(root);
    }

    private void saveSnapshot(String value) {
        long now = System.currentTimeMillis();
        if (now - lastSavedAt < 700) return;
        lastSavedAt = now;
        try {
            if (entries.length() > 0 && value.equals(entries.getJSONObject(0).optString("text"))) return;
            JSONObject item = new JSONObject(); item.put("time", now); item.put("text", value);
            JSONArray next = new JSONArray(); next.put(item);
            for (int i = 0; i < entries.length() && i < 499; i++) next.put(entries.get(i));
            entries = next; persist(); renderHistory(search == null ? "" : search.getText().toString());
        } catch (JSONException ignored) {}
    }

    private JSONArray loadEntries() {
        try { return new JSONArray(prefs.getString(HISTORY, "[]")); } catch (JSONException e) { return new JSONArray(); }
    }
    private void persist() { prefs.edit().putString(HISTORY, entries.toString()).apply(); }

    private void renderHistory(String query) {
        if (historyBox == null) return;
        historyBox.removeAllViews(); int shown = 0;
        for (int i = 0; i < entries.length(); i++) {
            JSONObject item = entries.optJSONObject(i); if (item == null) continue;
            String text = item.optString("text", "");
            if (!text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) continue;
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(12), dp(10), dp(12), dp(10)); card.setBackgroundColor(0xFFFFFFFF);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2); cp.bottomMargin = dp(8); historyBox.addView(card, cp);
            TextView time = new TextView(this); time.setText(formatTime(item.optLong("time"))); time.setTextSize(11); time.setTextColor(0xFF667085); card.addView(time);
            TextView body = new TextView(this); body.setText(text); body.setTextSize(14); body.setTextColor(0xFF182230); body.setMaxLines(5); card.addView(body);
            shown++;
        }
        if (shown == 0) { TextView empty = new TextView(this); empty.setText("No matching entries yet. Type in the box above."); empty.setTextColor(0xFF667085); empty.setPadding(dp(4), dp(12), 0, dp(12)); historyBox.addView(empty); }
    }

    private void exportHistory() { Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT); intent.addCategory(Intent.CATEGORY_OPENABLE); intent.setType("text/plain"); intent.putExtra(Intent.EXTRA_TITLE, "KeyTrace-history.txt"); startActivityForResult(intent, CREATE_FILE); }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CREATE_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                StringBuilder b = new StringBuilder("KeyTrace typing history\n\n");
                for (int i = entries.length()-1; i >= 0; i--) { JSONObject o = entries.getJSONObject(i); b.append(formatTime(o.optLong("time"))).append("\n").append(o.optString("text")).append("\n\n---\n\n"); }
                out.write(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)); Toast.makeText(this, "Export complete", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
        }
    }
    private void confirmDelete() { new AlertDialog.Builder(this).setTitle("Delete all history?").setMessage("This permanently deletes KeyTrace's locally stored entries.").setNegativeButton("Cancel", null).setPositiveButton("Delete", (d,w) -> { entries = new JSONArray(); persist(); renderHistory(""); Toast.makeText(this,"History deleted",Toast.LENGTH_SHORT).show(); }).show(); }
    private void updateStatus() { if (status != null) { status.setText(recording ? "● Recording in this app" : "Ⅱ Recording paused"); status.setTextColor(recording ? 0xFF16734A : 0xFFB54708); } }
    private String formatTime(long t) { return new SimpleDateFormat("MMM d, yyyy · h:mm:ss a", Locale.getDefault()).format(new Date(t)); }
    private Button button(String text) { Button b = new Button(this); b.setText(text); b.setTextSize(12); return b; }
    private LinearLayout.LayoutParams weightParams() { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1); p.setMargins(dp(2),0,dp(2),0); return p; }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
