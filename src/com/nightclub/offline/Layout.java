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

    public static final int DANCE_PAD = 4;

    /** Furniture, keyed "x,z" -> itemId, for BoardFormat.cells(). */
    public static Map<String, Integer> starting(int boardCells,
                                                int djSetId,
                                                int tableId,
                                                int chairId,
                                                int barId,
                                                int decorId) {
        Map<String, Integer> cells = new LinkedHashMap<String, Integer>();
        int mid = boardCells / 2;

        // dj booth, centred against the back of the room
        putCell(cells, boardCells, mid, 2, djSetId);

        // seating down the left side: table with a chair beside it
        for (int i = 0; i < 3; i++) {
            int z = 5 + i * 3;
            putCell(cells, boardCells, 2, z, tableId);
            putCell(cells, boardCells, 3, z, chairId);
        }

        // bar along the right side
        for (int i = 0; i < 3; i++) {
            putCell(cells, boardCells, boardCells - 3, 5 + i, barId);
        }

        // a little decoration flanking the booth
        putCell(cells, boardCells, mid - 4, 2, decorId);
        putCell(cells, boardCells, mid + 3, 2, decorId);

        return cells;
    }

    /**
     * The dance floor, as ground-layer overrides rather than cells -- the
     * engine derives its own cells from these. Ground tiles are addressed
     * by plain grid index (BoardFormat.ground() walks 0..boardCells-1), a
     * different coordinate system from furniture cells below.
     */
    public static Map<String, Integer> startingGround(int boardCells, int danceTileId) {
        Map<String, Integer> ground = new LinkedHashMap<String, Integer>();
        int mid = boardCells / 2;
        for (int dx = -2; dx < 2; dx++) {
            for (int dz = 0; dz < DANCE_PAD; dz++) {
                putGrid(ground, boardCells, mid + dx, 4 + dz, danceTileId);
            }
        }
        return ground;
    }

    /**
     * Cell.x/z turn out to share Board's pixel scale, not plain cell
     * indices: a captured real placement arrived as "a,240,180,1001", i.e.
     * column 2 (240/120) at a half-cell row (180/120=1.5). Furniture placed
     * with small raw indices like "10,2" would land crushed into the first
     * few pixels of a 2400px room instead of spread across it.
     */
    private static void putCell(Map<String, Integer> cells, int boardCells,
                                int x, int z, int itemId) {
        if (x < 0 || z < 0 || x >= boardCells || z >= boardCells) {
            return;
        }
        int px = x * BoardFormat.TILE_PIXELS;
        int pz = z * BoardFormat.TILE_PIXELS;
        cells.put(px + "," + pz, Integer.valueOf(itemId));
    }

    /** Ground overrides are plain grid indices -- see BoardFormat.ground(). */
    private static void putGrid(Map<String, Integer> ground, int boardCells,
                                int x, int z, int itemId) {
        if (x < 0 || z < 0 || x >= boardCells || z >= boardCells) {
            return;
        }
        ground.put(x + "," + z, Integer.valueOf(itemId));
    }
}
