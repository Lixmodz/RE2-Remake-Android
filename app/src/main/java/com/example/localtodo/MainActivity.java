package com.example.localtodo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A small to-do app whose tasks persist on-device in SharedPreferences as JSON. */
public final class MainActivity extends Activity {
    private static final String PREFS = "todo_local_store";
    private static final String TASKS_KEY = "tasks_json";
    private static final int INK = Color.rgb(32, 38, 50);
    private static final int MUTED = Color.rgb(112, 121, 139);
    private static final int BLUE = Color.rgb(56, 103, 214);
    private final List<Task> tasks = new ArrayList<>();
    private SharedPreferences preferences;
    private LinearLayout taskList;
    private EditText input;
    private TextView count;
    private String filter = "all";

    private static final class Task {
        final String id;
        final String title;
        boolean done;

        Task(String id, String title, boolean done) {
            this.id = id;
            this.title = title;
            this.done = done;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        loadTasks();
        render();
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(245, 247, 251));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(28));
        scroll.addView(page);

        TextView eyebrow = text("YOUR DAY, IN FOCUS", 12, BLUE);
        eyebrow.setLetterSpacing(0.08f);
        page.addView(eyebrow);
        TextView heading = text("To-do list", 32, INK);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setPadding(0, dp(5), 0, dp(2));
        page.addView(heading);
        count = text("", 14, MUTED);
        page.addView(count);

        LinearLayout composer = new LinearLayout(this);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(12), dp(4), dp(6), dp(4));
        composer.setBackground(roundRect(Color.WHITE, dp(14)));
        LinearLayout.LayoutParams composerParams = new LinearLayout.LayoutParams(-1, dp(58));
        composerParams.topMargin = dp(22);
        page.addView(composer, composerParams);

        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Add a task…");
        input.setTextSize(15);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setPadding(dp(8), 0, dp(4), 0);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        composer.addView(input, new LinearLayout.LayoutParams(0, -1, 1));
        Button add = button("＋", BLUE, Color.WHITE);
        composer.addView(add, new LinearLayout.LayoutParams(dp(46), dp(46)));
        add.setOnClickListener(v -> addTask());
        input.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) { addTask(); return true; }
            return false;
        });

        LinearLayout filters = new LinearLayout(this);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams filterParams = new LinearLayout.LayoutParams(-1, dp(48));
        filterParams.topMargin = dp(18);
        page.addView(filters, filterParams);
        addFilter(filters, "All", "all");
        addFilter(filters, "Active", "active");
        addFilter(filters, "Done", "done");

        taskList = new LinearLayout(this);
        taskList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, -2);
        listParams.topMargin = dp(8);
        page.addView(taskList, listParams);

        Button clear = button("Clear completed", Color.TRANSPARENT, MUTED);
        clear.setAllCaps(false);
        clear.setTextSize(14);
        clear.setOnClickListener(v -> clearCompleted());
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(-2, dp(48));
        clearParams.topMargin = dp(12);
        page.addView(clear, clearParams);

        setContentView(scroll);
        refreshTasks();
    }

    private void addFilter(LinearLayout parent, String label, String key) {
        Button b = button(label, Color.TRANSPARENT, filter.equals(key) ? BLUE : MUTED);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setOnClickListener(v -> { filter = key; render(); });
        parent.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void addTask() {
        String title = input.getText().toString().trim();
        if (title.isEmpty()) { input.setError("Enter a task"); return; }
        tasks.add(0, new Task(UUID.randomUUID().toString(), title, false));
        saveTasks();
        input.setText("");
        refreshTasks();
    }

    private void refreshTasks() {
        if (taskList == null) return;
        taskList.removeAllViews();
        int remaining = 0;
        for (Task task : tasks) if (!task.done) remaining++;
        count.setText(remaining + (remaining == 1 ? " task left" : " tasks left"));

        int shown = 0;
        for (Task task : tasks) {
            if (filter.equals("active") && task.done) continue;
            if (filter.equals("done") && !task.done) continue;
            taskList.addView(taskRow(task));
            shown++;
        }
        if (shown == 0) {
            TextView empty = text(tasks.isEmpty() ? "Nothing here yet. Add your first task above." : "No tasks in this view.", 14, MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(32), dp(12), dp(32));
            taskList.addView(empty);
        }
    }

    private View taskRow(Task task) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(7), dp(8), dp(7));
        row.setBackground(roundRect(Color.WHITE, dp(14)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        row.setLayoutParams(params);

        CheckBox check = new CheckBox(this);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(task.done ? BLUE : MUTED));
        check.setChecked(task.done);
        row.addView(check, new LinearLayout.LayoutParams(dp(42), dp(46)));

        TextView label = text(task.title, 15, task.done ? MUTED : INK);
        label.setGravity(Gravity.CENTER_VERTICAL);
        if (task.done) label.setPaintFlags(label.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

        Button delete = button("×", Color.TRANSPARENT, MUTED);
        delete.setTextSize(23);
        row.addView(delete, new LinearLayout.LayoutParams(dp(42), dp(46)));
        check.setOnCheckedChangeListener((button, checked) -> {
            task.done = checked;
            saveTasks();
            refreshTasks();
        });
        delete.setOnClickListener(v -> {
            tasks.remove(task);
            saveTasks();
            refreshTasks();
        });
        return row;
    }

    private void clearCompleted() {
        boolean changed = tasks.removeIf(task -> task.done);
        if (changed) saveTasks();
        refreshTasks();
    }

    private void loadTasks() {
        String json = preferences.getString(TASKS_KEY, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String title = item.optString("title", "").trim();
                if (!title.isEmpty()) tasks.add(new Task(item.optString("id", UUID.randomUUID().toString()), title, item.optBoolean("done", false)));
            }
        } catch (JSONException ignored) {
            preferences.edit().remove(TASKS_KEY).apply();
        }
    }

    private void saveTasks() {
        JSONArray array = new JSONArray();
        for (Task task : tasks) {
            JSONObject item = new JSONObject();
            try {
                item.put("id", task.id);
                item.put("title", task.title);
                item.put("done", task.done);
                array.put(item);
            } catch (JSONException ignored) { /* keys and values above are JSON-safe */ }
        }
        preferences.edit().putString(TASKS_KEY, array.toString()).apply();
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(foreground);
        button.setBackground(roundRect(background, dp(12)));
        return button;
    }

    private android.graphics.drawable.GradientDrawable roundRect(int color, int radius) {
        android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
