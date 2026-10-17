package com.nightclub.offline;

/**
 * One parsed row of the client's "changeEvents" string.
 *
 * Rows are CSV: "version,time,TAG,...params", joined with ";". Tags and
 * field order come from ChangeEvent's subclasses in the decompiled game,
 * e.g. AddCell is "%d,%d,a,%d,%d,%d" -> version,time,a,x,z,itemId.
 *
 * Pure parsing, no Android dependencies, so it can be unit-tested.
 */
public class ChangeRow {

    public static final int OP_UNKNOWN = 0;
    public static final int OP_PLACE = 1;
    public static final int OP_REMOVE = 2;
    public static final int OP_MOVE = 3;
    public static final int OP_BUY = 4;
    public static final int OP_USER_SETTING = 5;
    public static final int OP_REFILL_METER = 6;
    public static final int OP_MUSIC_GENRE = 7;

    public int op = OP_UNKNOWN;
    public int x;
    public int z;
    public int itemId;
    public int newX;
    public int newZ;
    public int newItemId;
    public String setting;
    public String value;
    public int delta;
    public int musicGenre;

    /** True if any row in a ";"-joined changeEvents string parses to a real op. */
    public static boolean anyChanges(String events) {
        if (events == null || events.length() == 0) {
            return false;
        }
        String[] rows = events.split(";");
        for (int i = 0; i < rows.length; i++) {
            if (parse(rows[i]).op != OP_UNKNOWN) {
                return true;
            }
        }
        return false;
    }

    public static ChangeRow parse(String row) {
        ChangeRow r = new ChangeRow();
        if (row == null) {
            return r;
        }
        String[] f = row.split(",");
        if (f.length < 3) {
            return r;
        }
        String tag = f[2];
        try {
            if ("a".equals(tag) && f.length >= 6) {
                r.op = OP_PLACE;
                r.x = Integer.parseInt(f[3]);
                r.z = Integer.parseInt(f[4]);
                r.itemId = Integer.parseInt(f[5]);
            } else if (("s".equals(tag) || "ccce".equals(tag)) && f.length >= 6) {
                r.op = OP_REMOVE;
                r.x = Integer.parseInt(f[3]);
                r.z = Integer.parseInt(f[4]);
                r.itemId = Integer.parseInt(f[5]);
            } else if ("m".equals(tag) && f.length >= 9) {
                r.op = OP_MOVE;
                r.x = Integer.parseInt(f[3]);
                r.z = Integer.parseInt(f[4]);
                r.itemId = Integer.parseInt(f[5]);
                r.newX = Integer.parseInt(f[6]);
                r.newZ = Integer.parseInt(f[7]);
                r.newItemId = Integer.parseInt(f[8]);
            } else if ("bi".equals(tag) && f.length >= 5) {
                r.op = OP_BUY;
                r.itemId = Integer.parseInt(f[3]);
            } else if ("user".equals(tag) && f.length >= 5) {
                r.op = OP_USER_SETTING;
                r.setting = f[3];
                r.value = f[4];
            } else if ("rm".equals(tag) && f.length >= 4) {
                r.op = OP_REFILL_METER;
                r.delta = Integer.parseInt(f[3]);
            } else if ("bmg".equals(tag) && f.length >= 4) {
                r.op = OP_MUSIC_GENRE;
                r.musicGenre = Integer.parseInt(f[3]);
            }
        } catch (NumberFormatException e) {
            r.op = OP_UNKNOWN;
        }
        return r;
    }
}
