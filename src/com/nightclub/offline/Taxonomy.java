package com.nightclub.offline;

/**
 * Pure classification rules, mirroring the predicates the game checks in
 * Item.java (decompiled):
 *
 *   isGroundTile() -> (category 4 && subcategory 2) || category 5
 *   isWallTile()   -> category 4
 *   isTable()      -> category 1 && subcategory 1
 *   isChair()      -> category 1 && subcategory 2
 *   isDoor()       -> category 3 && subcategory 2
 *
 * Getting subcategory wrong is not a cosmetic bug: a category-4 item with
 * subcategory 0 is a wall tile but NOT a ground tile, so the floor renders
 * with whatever invalid item it was handed.
 */
public class Taxonomy {

    public static final int CAT_SEATING = 1;
    public static final int CAT_GROUND_DECOR = 2;
    public static final int CAT_WALL_DECOR = 3;
    public static final int CAT_TILE = 4;
    public static final int CAT_DANCE_TILE = 5;
    public static final int CAT_DJ_SET = 6;
    public static final int CAT_BAR = 7;
    public static final int CAT_COUNTER = 8;

    public static final int SUB_NONE = 0;
    public static final int SUB_TABLE = 1;
    public static final int SUB_CHAIR = 2;
    public static final int SUB_WALL_TILE = 1;
    public static final int SUB_GROUND_TILE = 2;

    /** The thousands digit of an item id encodes its market category. */
    public static int categoryOf(int id) {
        switch (id / 1000) {
            case 1: return CAT_SEATING;
            case 2: return CAT_GROUND_DECOR;
            case 3: return CAT_WALL_DECOR;
            case 4: return CAT_TILE;
            case 5: return CAT_DANCE_TILE;
            case 6: return CAT_DJ_SET;
            case 7: return CAT_BAR;
            case 8: return CAT_COUNTER;
            default: return CAT_GROUND_DECOR;
        }
    }

    /**
     * Category 4 holds two visually distinct sets, split by id range rather
     * than interleaved: 4001-4099 are tall wall panels, 4500+ are square
     * floor tiles. Decoding the sprites to PNG (tools/s8i_decode.py) is what
     * settled this -- guessing by parity put street panels on the floor.
     */
    public static final int FLOOR_TILE_MIN_ID = 4500;

    public static int subcategoryOf(int id, int category) {
        if (category == CAT_SEATING) {
            return (id % 2 == 0) ? SUB_TABLE : SUB_CHAIR;
        }
        if (category == CAT_TILE) {
            return (id >= FLOOR_TILE_MIN_ID) ? SUB_GROUND_TILE : SUB_WALL_TILE;
        }
        return SUB_NONE;
    }

    public static boolean isGroundTile(int category, int subcategory) {
        return (category == CAT_TILE && subcategory == SUB_GROUND_TILE)
            || category == CAT_DANCE_TILE;
    }

    public static boolean isWallTile(int category) {
        return category == CAT_TILE;
    }

    public static boolean isTable(int category, int subcategory) {
        return category == CAT_SEATING && subcategory == SUB_TABLE;
    }

    public static boolean isChair(int category, int subcategory) {
        return category == CAT_SEATING && subcategory == SUB_CHAIR;
    }

    /** Only these pay out over time. */
    public static boolean isEarning(int category) {
        return category == CAT_DJ_SET || category == CAT_BAR || category == CAT_COUNTER;
    }
}
