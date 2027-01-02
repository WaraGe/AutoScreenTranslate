// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Translation history / favorites (v0.1.1). Opt-in only: nothing is stored
 * unless the user turns the history toggle on. Local SharedPreferences
 * only, never sent anywhere, capped at 100 entries, clearable in settings.
 */
final class HistoryStore {
    private static final String KEY = "history_json";
    private static final int MAX = 100;

    static final class Entry {
        final String src, translated;
        // Versions through 0.3.1 never saved the source language.
        final ReadingMode source, target;
        boolean fav;
        final long time;
        final JSONObject original;

        Entry(String src, String translated, boolean fav, long time,
              ReadingMode source, ReadingMode target, JSONObject original) {
            this.src = src;
            this.translated = translated;
            this.fav = fav;
            this.time = time;
            this.source = source;
            this.target = target;
            this.original = original;
        }

        boolean matches(Entry other) {
            return source == other.source && target == other.target && src.equals(other.src);
        }

        String displayText() {
            return translated + "\n" + src + "\n"
                    + (source == null ? "이전 기록 · " : source.title + " → ") + target.title;
        }
    }

    private HistoryStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("history", Context.MODE_PRIVATE);
    }

    static synchronized void addBatch(Context c, java.util.Map<String, String> entries,
                                      java.util.Set<String> partial) {
        if (entries.isEmpty() || !Prefs.history(c)) return;
        List<Entry> list = load(c);
        if (list == null) return;
        ReadingMode source = Prefs.source(c);
        java.util.Map<String, Entry> known = new java.util.HashMap<>();
        ReadingMode target = Prefs.target(c);
        for (Entry e : list) if (e.source == source && e.target == target) known.put(e.src, e);
        boolean changed = false;
        for (java.util.Map.Entry<String, String> e : entries.entrySet()) {
            String src = e.getKey(), translated = e.getValue();
            if (src == null || translated == null || translated.trim().isEmpty() || src.equals(translated)) continue;
            Entry previous = known.get(src);
            if (previous != null) {
                // A changed exchange rate, glossary or newly available model
                // can improve a result. Never replace it with a timeout fallback.
                if (previous.translated.equals(translated) || partial.contains(src)) continue;
                list.remove(previous);
            }
            list.add(0, new Entry(src, translated, previous != null && previous.fav, System.currentTimeMillis(),
                    source, target, previous == null ? new JSONObject() : previous.original));
            changed = true;
        }
        while (list.size() > MAX) {
            int index = list.size() - 1;
            while (index >= 0 && list.get(index).fav) index--;
            if (index < 0) break;
            list.remove(index);
        }
        if (changed) save(c, list);
    }

    private static ReadingMode language(String code) {
        for (ReadingMode mode : ReadingMode.values()) if (mode.code.equals(code)) return mode;
        return null;
    }

    // A partial result must never become the next saved history.
    static synchronized List<Entry> load(Context c) {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                ReadingMode source = language(o.optString("from"));
                ReadingMode target = language(o.optString("to", "ko"));
                if (!(o.opt("s") instanceof String) || !(o.opt("k") instanceof String)
                        || !(o.opt("f") instanceof Boolean) || target == null
                        || (o.has("from") && source == null) || source == target) return null;
                out.add(new Entry(o.getString("s"), o.getString("k"), o.getBoolean("f"),
                        o.optLong("t"), source, target, o));
            }
            return out;
        } catch (org.json.JSONException | ClassCastException invalid) {
            return null;
        }
    }

    static synchronized void toggleFav(Context c, Entry selected) {
        List<Entry> list = load(c);
        if (list == null) return;
        for (Entry e : list) {
            if (e.matches(selected)) {
                e.fav = !e.fav;
                save(c, list);
                return;
            }
        }
    }

    static synchronized void remove(Context c, Entry selected) {
        List<Entry> list = load(c);
        if (list != null && list.removeIf(e -> e.matches(selected))) save(c, list);
    }

    static synchronized boolean hasSavedData(Context c) {
        // Allow removal even if an old entry cannot be parsed.
        SharedPreferences data = prefs(c);
        try {
            return !"[]".equals(data.getString(KEY, "[]"));
        } catch (ClassCastException invalidType) {
            return data.contains(KEY);
        }
    }

    // Re-read at confirmation time, even while recording is off. Keep unknown fields intact.
    static synchronized boolean clearNonFavorites(Context c) {
        SharedPreferences data = prefs(c);
        try {
            JSONArray rows = new JSONArray(data.getString(KEY, "[]"));
            JSONArray kept = new JSONArray();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (!(row.opt("f") instanceof Boolean)) return false;
                if (row.getBoolean("f")) kept.put(row);
            }
            if (kept.length() == rows.length()) return true;
            if (kept.length() == 0) clear(c);
            else data.edit().putString(KEY, kept.toString()).apply();
            return true;
        } catch (org.json.JSONException | ClassCastException malformed) {
            return false;
        }
    }

    static synchronized void clear(Context c) {
        prefs(c).edit().remove(KEY).apply();
    }

    private static void save(Context c, List<Entry> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Entry e : list) {
                JSONObject o = e.original;
                if (e.source != null) o.put("from", e.source.code);
                o.put("to", e.target.code);
                o.put("s", e.src); o.put("k", e.translated);
                o.put("f", e.fav); o.put("t", e.time);
                arr.put(o);
            }
            prefs(c).edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) { }
    }
}
