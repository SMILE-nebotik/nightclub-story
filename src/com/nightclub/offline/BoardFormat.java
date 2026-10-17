package com.nightclub.offline;

import java.util.Map;

/**
 * The three serialized strings Board.prepare() rebuilds the venue from.
 * Formats were read off the decompiled deserializers:
 *
 *   ground: "<width_px>;<height_px>;" then one "<itemId>,<flags>" per tile,
 *           walking x-major; px values are cells * 120.
 *   wall:   ";"-separated "<id>,<id>" segments.
 *   cells:  ";"-separated "<x>,<z>,<itemId>,<flags>" groups.
 *
 * Kept free of Android and org.json so it can be unit-tested on a desktop JVM.
 */
public class BoardFormat {

    public static final int TILE_PIXELS = 120;

    public static String ground(int cells, int groundItemId) {
        StringBuilder out = new StringBuilder();
        out.append(cells * TILE_PIXELS).append(';');
        out.append(cells * TILE_PIXELS).append(';');
        for (int i = 0; i < cells * cells; i++) {
            out.append(groundItemId).append(",0;");
        }
        return out.toString();
    }

    public static String wall(int segments, int wallItemId) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < segments; i++) {
            if (i > 0) {
                out.append(';');
            }
            out.append(wallItemId).append(',').append(wallItemId);
        }
        return out.toString();
    }

    /** Keys are "x,z"; values are item ids. */
    public static String cells(Map<String, Integer> placements) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> e : placements.entrySet()) {
            if (out.length() > 0) {
                out.append(';');
            }
            out.append(e.getKey()).append(',').append(e.getValue().intValue()).append(",0");
        }
        return out.toString();
    }
}
