package com.nightclub.offline;

import android.util.Log;

import org.json.JSONObject;

import java.net.URLDecoder;

/**
 * Applies the client's pending changes to the saved state.
 *
 * The client batches everything the player did into a "changeEvents" string
 * riding along in "piggyBackedInfo" (URL-encoded JSON). Each event is a CSV
 * row "version,time,TAG,..." and rows are joined with ";" -- see
 * ChangeEvent.csv() and its subclasses in the decompiled game.
 */
public class ChangeEvents {

    public static boolean apply(String parameterJson) {
        if (parameterJson == null || parameterJson.length() == 0) {
            return false;
        }
        try {
            JSONObject params = new JSONObject(parameterJson);
            String piggy = params.optString("piggyBackedInfo", "");
            if (piggy.length() == 0) {
                return false;
            }
            JSONObject info = new JSONObject(URLDecoder.decode(piggy, "UTF-8"));
            String events = info.optString("changeEvents", "");
            if (!ChangeRow.anyChanges(events)) {
                return false;
            }

            State state = State.get();
            boolean dirty = false;
            String[] rows = events.split(";");
            for (int i = 0; i < rows.length; i++) {
                if (applyOne(state, rows[i])) {
                    dirty = true;
                }
            }
            if (dirty) {
                state.save();
            }
            return dirty;
        } catch (Throwable t) {
            Log.e(OfflineServer.TAG, "changeEvents parse failed", t);
            return false;
        }
    }

    private static boolean applyOne(State state, String row) {
        ChangeRow r = ChangeRow.parse(row);
        switch (r.op) {
            case ChangeRow.OP_PLACE:
                state.cells.put(r.x + "," + r.z, Integer.valueOf(r.itemId));
                return true;
            case ChangeRow.OP_REMOVE:
                state.cells.remove(r.x + "," + r.z);
                return true;
            case ChangeRow.OP_MOVE:
                state.cells.remove(r.x + "," + r.z);
                state.cells.put(r.newX + "," + r.newZ, Integer.valueOf(r.newItemId));
                return true;
            case ChangeRow.OP_BUY:
                state.unlockedItemIds.add(Integer.valueOf(r.itemId));
                return true;
            case ChangeRow.OP_USER_SETTING:
                return applyUserSetting(state, r.setting, r.value);
            case ChangeRow.OP_REFILL_METER:
                // GameActivity fires this every time the dj set tops the
                // meter back up; echoing a frozen meterLeft/checkpoint on
                // every response is what made the countdown look stuck.
                state.meterLeft = Math.min(State.MAX_METER, state.meterLeft + r.delta);
                state.meterLastCheckpoint = (int) (System.currentTimeMillis() / 1000L);
                return true;
            case ChangeRow.OP_MUSIC_GENRE:
                state.musicGenre = r.musicGenre;
                return true;
            default:
                return false;
        }
    }

    private static boolean applyUserSetting(State state, String setting, String value) {
        try {
            if ("cash".equals(setting)) {
                state.cash = Long.parseLong(value);
                return true;
            }
            if ("experience".equals(setting)) {
                state.experience = Integer.parseInt(value);
                return true;
            }
            if ("favorAmount".equals(setting)) {
                state.favorAmount = Integer.parseInt(value);
                return true;
            }
            if ("energy".equals(setting)) {
                state.energy = Integer.parseInt(value);
                return true;
            }
            if ("tutorialState".equals(setting)) {
                state.tutorialState = Integer.parseInt(value);
                return true;
            }
        } catch (NumberFormatException ignored) {
            // the client also sends non-numeric settings (sound toggles, names)
        }
        return false;
    }
}
