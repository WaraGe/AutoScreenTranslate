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
        String src; String ko;
        ReadingMode target; boolean fav; long time;
        Entry(String src, String ko, boolean fav, long time, ReadingMode target) {
            this.target = target;
            this.src = src; this.ko = ko; this.fav = fav; this.time = time;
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
        java.util.Map<String, Entry> known = new java.util.HashMap<>();
        ReadingMode target = Prefs.target(c);
        for (Entry e : list) if (e.target == target) known.put(e.src, e);
        boolean changed = false;
        for (java.util.Map.Entry<String, String> e : entries.entrySet()) {
            String src = e.getKey(), ko = e.getValue();
            if (src == null || ko == null || ko.trim().isEmpty() || src.equals(ko)) continue;
            Entry previous = known.get(src);
            if (previous != null) {
                // A changed exchange rate, glossary or newly available model
                // can improve a result. Never replace it with a timeout fallback.
                if (previous.ko.equals(ko) || partial.contains(src)) continue;
                list.remove(previous);
            }
            list.add(0, new Entry(src, ko, previous != null && previous.fav, System.currentTimeMillis(), target));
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

    static synchronized List<Entry> load(Context c) {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Entry(o.optString("s"), o.optString("k"),
                        o.optBoolean("f"), o.optLong("t"), ReadingMode.from(o.optString("to", "ko"))));
            }
        } catch (Exception ignored) { }
        return out;
    }

    static synchronized void toggleFav(Context c, String src, ReadingMode target) {
        List<Entry> list = load(c);
        for (Entry e : list) if (e.target == target && e.src.equals(src)) e.fav = !e.fav;
        save(c, list);
    }

    static synchronized void remove(Context c, String src, ReadingMode target) {
        List<Entry> list = load(c);
        if (list.removeIf(e -> e.target == target && e.src.equals(src))) save(c, list);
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

    // Re-read at confirmation time, even while recording is off. load() can
    // return a partial list on malformed input, so never rewrite from it here.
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
                JSONObject o = new JSONObject();
                o.put("to", e.target.code);
                o.put("s", e.src); o.put("k", e.ko);
                o.put("f", e.fav); o.put("t", e.time);
                arr.put(o);
            }
            prefs(c).edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) { }
    }
}
