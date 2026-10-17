package com.nightclub.offline;

/**
 * The original item names lived on the server and are gone, so they are
 * rebuilt here. Names documented on the Storm8 forums (the "Nightclub Master
 * Box List" thread) are used verbatim where the category matches; everything
 * else gets a themed name derived from its category so the market reads like
 * a nightclub catalogue instead of "Item 4001".
 */
public class Names {

    private static final String[] SEATING = {
        "Mellow Couch", "Velvet Stool", "Chrome Barstool", "Lounge Sofa",
        "Neon Booth", "Leather Armchair", "Corner Banquette", "Club Chair",
        "Cocktail Table", "High Top Table", "Mirror Table", "Glass Table"
    };

    private static final String[] GROUND_DECOR = {
        "Rave Gem", "Flamingo", "Spark Cannon", "Confetti Cannon",
        "Glowstick Dancer", "Rung Sculpture", "Carnation Deco", "Mellow Tree",
        "Velvet Rope", "Fog Machine", "Disco Pillar", "Laser Rig"
    };

    private static final String[] WALL_DECOR = {
        "Glowstick Pillar Light", "Glow Jar Shelf", "Clock Block",
        "Countdown Tower", "Tree Hangar", "Drink Display", "Wood Fireplace",
        "Neon Sign", "Gold Record", "Wall Speaker", "Mirror Ball Mount",
        "Graffiti Panel"
    };

    private static final String[] TILES = {
        "Checker Floor", "Marble Floor", "Hardwood Floor", "Concrete Floor",
        "Glitter Floor", "Carpet Floor", "Tile Floor", "Mosaic Floor",
        "Stone Floor", "Painted Floor", "Metal Floor", "Glass Floor"
    };

    private static final String[] DJ_SETS = {
        "Starter Decks", "Vinyl Rig", "Club Mixer", "Pro Turntables",
        "Laser Deck", "Festival Rig", "Neon Console", "Platinum Decks",
        "Bass Station", "Sound Tower", "Light Deck", "Headline Rig"
    };

    private static final String[] BARS = {
        "Midnight Counter", "Starter Bar", "Steel Bar", "Marble Bar",
        "Neon Bar", "Oak Bar", "Cocktail Station", "Mixer Station",
        "Premium Bar", "Glass Bar", "Copper Bar", "Signature Bar"
    };

    private static final String[] COUNTERS = {
        "Serving Counter", "Drink Shelf", "Garnish Station", "Ice Well",
        "Bottle Rack", "Glass Rack", "Prep Counter", "Service Bar",
        "Pickup Counter", "Tray Stand", "Speed Rail", "Back Bar"
    };

    /** Deterministic so an item keeps its name across rebuilds. */
    public static String of(int id, int category) {
        String[] pool;
        switch (category) {
            case 1:  pool = SEATING;      break;
            case 2:  pool = GROUND_DECOR; break;
            case 3:  pool = WALL_DECOR;   break;
            case 4:  pool = TILES;        break;
            case 6:  pool = DJ_SETS;      break;
            case 7:  pool = BARS;         break;
            case 8:  pool = COUNTERS;     break;
            default: pool = GROUND_DECOR; break;
        }
        int slot = (id / 1000 == 0) ? id : id % 1000;
        String base = pool[Math.abs(slot) % pool.length];
        int variant = Math.abs(slot) / pool.length;
        if (variant == 0) {
            return base;
        }
        return base + " " + romanNumeral(variant + 1);
    }

    private static String romanNumeral(int n) {
        String[] numerals = { "", "I", "II", "III", "IV", "V", "VI", "VII",
                              "VIII", "IX", "X", "XI", "XII" };
        if (n < numerals.length) {
            return numerals[n];
        }
        return String.valueOf(n);
    }
}
