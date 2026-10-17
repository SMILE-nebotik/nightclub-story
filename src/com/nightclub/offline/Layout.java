package com.nightclub.offline;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The venue a new player starts with.
 *
 * The original starting club came from the server, so this rebuilds a
 * plausible one: a dj booth with a dance floor in front of it, seating along
 * one side, a bar counter, and some wall decoration -- enough that the club
 * reads as furnished instead of an empty grid.
 *
 * Pure logic (no Android), so the layout is covered by the unit tests.
 */
public class Layout {

    /** Placements keyed "x,z" -> itemId, for BoardFormat.cells(). */
    public static Map<String, Integer> starting(int boardCells,
                                                int djSetId,
                                                int danceTileId,
                                                int tableId,
                                                int chairId,
                                                int barId,
                                                int decorId) {
        Map<String, Integer> cells = new LinkedHashMap<String, Integer>();
        int mid = boardCells / 2;

        // dj booth, centred against the back of the room
        put(cells, boardCells, mid, 2, djSetId);

        // dance floor: a 4x4 pad in front of the booth
        for (int dx = -2; dx < 2; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                put(cells, boardCells, mid + dx, 4 + dz, danceTileId);
            }
        }

        // seating down the left side: table with a chair beside it
        for (int i = 0; i < 3; i++) {
            int z = 5 + i * 3;
            put(cells, boardCells, 2, z, tableId);
            put(cells, boardCells, 3, z, chairId);
        }

        // bar along the right side
        for (int i = 0; i < 3; i++) {
            put(cells, boardCells, boardCells - 3, 5 + i, barId);
        }

        // a little decoration flanking the booth
        put(cells, boardCells, mid - 4, 2, decorId);
        put(cells, boardCells, mid + 3, 2, decorId);

        return cells;
    }

    private static void put(Map<String, Integer> cells, int boardCells,
                            int x, int z, int itemId) {
        if (x < 0 || z < 0 || x >= boardCells || z >= boardCells) {
            return;
        }
        cells.put(x + "," + z, Integer.valueOf(itemId));
    }
}
