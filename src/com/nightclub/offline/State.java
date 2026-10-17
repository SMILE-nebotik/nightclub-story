package com.nightclub.offline;

import android.util.Log;

import com.storm8.dolphin.AppBase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Everything that must survive between launches, held in memory and mirrored
 * to a JSON file in the app's private storage. There is exactly one of these
 * per process; GameState reads/mutates it and calls save() after each
 * mutation (not just on exit -- MIUI kills the process without warning).
 */
public class State {

    private static final String FILE_NAME = "nightclub_offline_state.json";
    private static State instance;

    public long cash = 100000;
    public int favorAmount = 500;
    public int experience = 0;
    public int energy = 100;
    public static final int MAX_METER = 100;
    public int meterLeft = MAX_METER;
    public int meterLastCheckpoint;
    public int energyLastCheckpoint;
    public int musicGenre = 0;
    public int tutorialState = 0;

    /** itemId by "x,z" -- board placement, the thing saves exist to protect. */
    public final Map<String, Integer> cells = new LinkedHashMap<String, Integer>();
    /** Ground-layer tile overrides by "x,z" -- dance floor lives here. */
    public final Map<String, Integer> groundOverrides = new LinkedHashMap<String, Integer>();
    /** itemIds the player owns/has unlocked in the market. */
    public final java.util.LinkedHashSet<Integer> unlockedItemIds = new java.util.LinkedHashSet<Integer>();

    public static synchronized State get() {
        if (instance == null) {
            instance = load();
            if (instance == null) {
                instance = defaultState();
                instance.save();
            }
        }
        return instance;
    }

    private static State defaultState() {
        State s = new State();
        int now = (int) (System.currentTimeMillis() / 1000L);
        s.meterLastCheckpoint = now;
        s.energyLastCheckpoint = now;
        s.cells.putAll(Layout.starting(
            GameState.BOARD_CELLS,
            GameState.DJ_SET_ID,
            GameState.STARTER_TABLE_ID,
            GameState.STARTER_CHAIR_ID,
            GameState.STARTER_BAR_ID,
            GameState.STARTER_DECOR_ID));
        s.groundOverrides.putAll(Layout.startingGround(
            GameState.BOARD_CELLS, GameState.DANCE_TILE_BASE_ID));
        return s;
    }

    /**
     * AppBase is the game's Application, so it is alive before any activity
     * exists and is safe to touch from the API thread -- unlike
     * CallCenter.getGameActivity(), which is null early in startup.
     */
    private static File file() {
        AppBase app = AppBase.instance();
        if (app == null) {
            return null;
        }
        return new File(app.getFilesDir(), FILE_NAME);
    }

    private static State load() {
        File f = file();
        if (f == null || !f.exists()) {
            return null;
        }
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) >= 0) {
                buf.write(chunk, 0, n);
            }
            in.close();
            JSONObject root = new JSONObject(buf.toString("UTF-8"));

            State s = new State();
            s.cash = root.optLong("cash", s.cash);
            s.favorAmount = root.optInt("favorAmount", s.favorAmount);
            s.experience = root.optInt("experience", s.experience);
            s.energy = root.optInt("energy", s.energy);
            s.meterLeft = root.optInt("meterLeft", s.meterLeft);
            s.meterLastCheckpoint = root.optInt("meterLastCheckpoint", s.meterLastCheckpoint);
            s.energyLastCheckpoint = root.optInt("energyLastCheckpoint", s.energyLastCheckpoint);
            s.musicGenre = root.optInt("musicGenre", s.musicGenre);
            s.tutorialState = root.optInt("tutorialState", s.tutorialState);

            JSONArray cellArr = root.optJSONArray("cells");
            if (cellArr != null) {
                for (int i = 0; i < cellArr.length(); i++) {
                    JSONObject c = cellArr.getJSONObject(i);
                    s.cells.put(c.getInt("x") + "," + c.getInt("z"), c.getInt("itemId"));
                }
            }
            JSONArray groundArr = root.optJSONArray("groundOverrides");
            if (groundArr != null) {
                for (int i = 0; i < groundArr.length(); i++) {
                    JSONObject c = groundArr.getJSONObject(i);
                    s.groundOverrides.put(c.getInt("x") + "," + c.getInt("z"), c.getInt("itemId"));
                }
            }
            JSONArray unlockedArr = root.optJSONArray("unlockedItemIds");
            if (unlockedArr != null) {
                for (int i = 0; i < unlockedArr.length(); i++) {
                    s.unlockedItemIds.add(unlockedArr.getInt(i));
                }
            }
            return s;
        } catch (Throwable t) {
            Log.e(OfflineServer.TAG, "State.load failed, starting fresh", t);
            return null;
        }
    }

    public synchronized void save() {
        File f = file();
        if (f == null) {
            return;
        }
        try {
            JSONObject root = new JSONObject();
            root.put("cash", cash);
            root.put("favorAmount", favorAmount);
            root.put("experience", experience);
            root.put("energy", energy);
            root.put("meterLeft", meterLeft);
            root.put("meterLastCheckpoint", meterLastCheckpoint);
            root.put("energyLastCheckpoint", energyLastCheckpoint);
            root.put("musicGenre", musicGenre);
            root.put("tutorialState", tutorialState);

            JSONArray cellArr = new JSONArray();
            for (Map.Entry<String, Integer> e : cells.entrySet()) {
                String[] xz = e.getKey().split(",");
                JSONObject c = new JSONObject();
                c.put("x", Integer.parseInt(xz[0]));
                c.put("z", Integer.parseInt(xz[1]));
                c.put("itemId", e.getValue().intValue());
                cellArr.put(c);
            }
            root.put("cells", cellArr);

            JSONArray groundArr = new JSONArray();
            for (Map.Entry<String, Integer> e : groundOverrides.entrySet()) {
                String[] xz = e.getKey().split(",");
                JSONObject c = new JSONObject();
                c.put("x", Integer.parseInt(xz[0]));
                c.put("z", Integer.parseInt(xz[1]));
                c.put("itemId", e.getValue().intValue());
                groundArr.put(c);
            }
            root.put("groundOverrides", groundArr);

            JSONArray unlockedArr = new JSONArray();
            for (Integer id : unlockedItemIds) {
                unlockedArr.put(id.intValue());
            }
            root.put("unlockedItemIds", unlockedArr);

            FileOutputStream out = new FileOutputStream(f);
            out.write(root.toString().getBytes("UTF-8"));
            out.close();
        } catch (Throwable t) {
            Log.e(OfflineServer.TAG, "State.save failed", t);
        }
    }
}
