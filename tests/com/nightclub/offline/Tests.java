package com.nightclub.offline;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Desktop test runner for the pure logic (no Android, no org.json).
 * Run with ./test.sh -- it compiles only the classes that have no Android
 * dependencies, so it stays fast and needs no emulator.
 */
public class Tests {

    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        taxonomyMatchesDecompiledPredicates();
        everyCategoryHasBothTileHalves();
        groundStringShapeMatchesDeserializer();
        wallStringShapeMatchesDeserializer();
        cellsStringShapeMatchesDeserializer();
        changeRowParsesEachKnownTag();
        changeRowParsesMeterAndMusicGenreTags();
        changeRowRejectsGarbage();
        namesAreStableAndNonEmpty();
        startingLayoutIsFurnishedAndInBounds();
        driveStarDataCoversEveryRendererKey();
        boardDimensionsArePixels();
        changeEventsReportsWhetherAnythingChanged();

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // --- the bug that made every wall red and the floor garbage ---

    static void taxonomyMatchesDecompiledPredicates() {
        // isGroundTile() = (cat 4 && sub 2) || cat 5
        check("ground tile needs subcategory 2",
            Taxonomy.isGroundTile(Taxonomy.CAT_TILE, Taxonomy.SUB_GROUND_TILE));
        check("subcategory 0 is NOT a ground tile",
            !Taxonomy.isGroundTile(Taxonomy.CAT_TILE, Taxonomy.SUB_NONE));
        check("dance tile counts as ground tile regardless of subcategory",
            Taxonomy.isGroundTile(Taxonomy.CAT_DANCE_TILE, Taxonomy.SUB_NONE));
        // isWallTile() = cat 4, any subcategory
        check("any category 4 item is a wall tile",
            Taxonomy.isWallTile(Taxonomy.CAT_TILE));
        check("category 5 is not a wall tile",
            !Taxonomy.isWallTile(Taxonomy.CAT_DANCE_TILE));
        check("tables and chairs are distinguished by subcategory",
            Taxonomy.isTable(Taxonomy.CAT_SEATING, Taxonomy.SUB_TABLE)
            && Taxonomy.isChair(Taxonomy.CAT_SEATING, Taxonomy.SUB_CHAIR)
            && !Taxonomy.isTable(Taxonomy.CAT_SEATING, Taxonomy.SUB_CHAIR));
        check("only dj set, bar and counter earn",
            Taxonomy.isEarning(Taxonomy.CAT_DJ_SET)
            && Taxonomy.isEarning(Taxonomy.CAT_BAR)
            && Taxonomy.isEarning(Taxonomy.CAT_COUNTER)
            && !Taxonomy.isEarning(Taxonomy.CAT_TILE));
        check("id thousands digit picks the category",
            Taxonomy.categoryOf(1001) == Taxonomy.CAT_SEATING
            && Taxonomy.categoryOf(4521) == Taxonomy.CAT_TILE
            && Taxonomy.categoryOf(6005) == Taxonomy.CAT_DJ_SET);
    }

    /** A floor needs ground tiles to exist at all; regression guard. */
    static void everyCategoryHasBothTileHalves() {
        boolean sawGround = false;
        boolean sawWall = false;
        for (int id = 4001; id <= 4521; id++) {
            int sub = Taxonomy.subcategoryOf(id, Taxonomy.CAT_TILE);
            if (Taxonomy.isGroundTile(Taxonomy.CAT_TILE, sub)) {
                sawGround = true;
            }
            if (sub == Taxonomy.SUB_WALL_TILE) {
                sawWall = true;
            }
        }
        check("tile range yields at least one usable ground tile", sawGround);
        check("tile range yields at least one usable wall tile", sawWall);
        check("seating range yields both tables and chairs",
            Taxonomy.subcategoryOf(1002, Taxonomy.CAT_SEATING) == Taxonomy.SUB_TABLE
            && Taxonomy.subcategoryOf(1003, Taxonomy.CAT_SEATING) == Taxonomy.SUB_CHAIR);
        // the sprites say 4001-4099 are wall panels and 4500+ are floors;
        // putting a wall panel on the floor is what made it look like a street
        check("low category-4 ids are wall panels, not floor",
            Taxonomy.subcategoryOf(4002, Taxonomy.CAT_TILE) == Taxonomy.SUB_WALL_TILE
            && !Taxonomy.isGroundTile(Taxonomy.CAT_TILE,
                   Taxonomy.subcategoryOf(4002, Taxonomy.CAT_TILE)));
        check("4500+ ids are real floor tiles",
            Taxonomy.isGroundTile(Taxonomy.CAT_TILE,
                Taxonomy.subcategoryOf(4511, Taxonomy.CAT_TILE)));
    }

    // --- serialization shapes the engine parses back ---

    static void groundStringShapeMatchesDeserializer() {
        String g = BoardFormat.ground(20, 4002);
        String[] parts = g.split(";");
        check("ground declares pixel width first",
            Integer.parseInt(parts[0]) == 20 * BoardFormat.TILE_PIXELS);
        check("ground declares pixel height second",
            Integer.parseInt(parts[1]) == 20 * BoardFormat.TILE_PIXELS);
        // deserializer requires length >= rows*cols + 2
        check("ground carries one entry per tile after the two headers",
            parts.length == 20 * 20 + 2);
        check("each ground entry is itemId,flags",
            parts[2].split(",").length == 2
            && Integer.parseInt(parts[2].split(",")[0]) == 4002);
    }

    static void wallStringShapeMatchesDeserializer() {
        String w = BoardFormat.wall(20, 4003);
        String[] segs = w.split(";");
        check("wall has one segment per cell", segs.length == 20);
        check("each wall segment is a pair", segs[0].split(",").length == 2);
        check("wall has no trailing separator", !w.endsWith(";"));
    }

    static void cellsStringShapeMatchesDeserializer() {
        Map<String, Integer> placements = new LinkedHashMap<String, Integer>();
        placements.put("10,10", Integer.valueOf(6005));
        placements.put("11,12", Integer.valueOf(1001));
        String c = BoardFormat.cells(placements);

        String[] groups = c.split(";");
        check("one group per placement", groups.length == 2);
        // deserializer reads at least 4 ints per cell
        check("each cell group has x,z,itemId,flags",
            groups[0].split(",").length == 4);
        check("placement coordinates survive",
            groups[0].startsWith("10,10,6005"));
        check("empty board serializes to empty string",
            BoardFormat.cells(new LinkedHashMap<String, Integer>()).length() == 0);
    }

    // --- the client's change feed ---

    static void changeRowParsesEachKnownTag() {
        ChangeRow place = ChangeRow.parse("1,1700000000,a,5,7,4002");
        check("AddCell parsed", place.op == ChangeRow.OP_PLACE
            && place.x == 5 && place.z == 7 && place.itemId == 4002);

        ChangeRow sell = ChangeRow.parse("1,1700000000,s,5,7,4002");
        check("SellCell parsed as removal", sell.op == ChangeRow.OP_REMOVE && sell.x == 5);

        ChangeRow clear = ChangeRow.parse("1,1700000000,ccce,5,7,4002");
        check("ClearCell parsed as removal", clear.op == ChangeRow.OP_REMOVE);

        ChangeRow move = ChangeRow.parse("1,1700000000,m,1,2,4002,8,9,4003");
        check("MoveCell keeps both ends", move.op == ChangeRow.OP_MOVE
            && move.x == 1 && move.z == 2
            && move.newX == 8 && move.newZ == 9 && move.newItemId == 4003);

        ChangeRow buy = ChangeRow.parse("1,1700000000,bi,7003,1");
        check("BuyItem parsed", buy.op == ChangeRow.OP_BUY && buy.itemId == 7003);

        ChangeRow user = ChangeRow.parse("1,1700000000,user,cash,54321");
        check("UserInfo parsed", user.op == ChangeRow.OP_USER_SETTING
            && "cash".equals(user.setting) && "54321".equals(user.value));
    }

    static void changeRowRejectsGarbage() {
        check("empty row ignored", ChangeRow.parse("").op == ChangeRow.OP_UNKNOWN);
        check("null row ignored", ChangeRow.parse(null).op == ChangeRow.OP_UNKNOWN);
        check("truncated row ignored",
            ChangeRow.parse("1,1700000000").op == ChangeRow.OP_UNKNOWN);
        check("unknown tag ignored",
            ChangeRow.parse("1,1700000000,zzz,1,2,3").op == ChangeRow.OP_UNKNOWN);
        check("non-numeric coords ignored",
            ChangeRow.parse("1,1700000000,a,x,y,z").op == ChangeRow.OP_UNKNOWN);
    }

    static void changeRowParsesMeterAndMusicGenreTags() {
        ChangeRow refill = ChangeRow.parse("1,1700000000,rm,25");
        check("RefillMeter parsed", refill.op == ChangeRow.OP_REFILL_METER
            && refill.delta == 25);

        ChangeRow genre = ChangeRow.parse("1,1700000000,bmg,3");
        check("BoardMusicGenre parsed", genre.op == ChangeRow.OP_MUSIC_GENRE
            && genre.musicGenre == 3);
    }

    // --- catalogue presentation ---

    static void namesAreStableAndNonEmpty() {
        String first = Names.of(4002, Taxonomy.CAT_TILE);
        check("name is not empty", first != null && first.length() > 0);
        check("name is stable across calls", first.equals(Names.of(4002, Taxonomy.CAT_TILE)));
        check("no leftover placeholder names", !first.startsWith("Item "));

        boolean allNamed = true;
        for (int id = 1001; id <= 8130; id++) {
            String n = Names.of(id, Taxonomy.categoryOf(id));
            if (n == null || n.length() == 0 || n.startsWith("Item ")) {
                allNamed = false;
                break;
            }
        }
        check("every catalogue id gets a themed name", allNamed);
    }

    // --- starting venue ---

    static void startingLayoutIsFurnishedAndInBounds() {
        int board = 20;
        Map<String, Integer> cells = Layout.starting(board, 6005, 1002, 1003, 7003, 2001);

        check("starting club is not empty", cells.size() > 10);

        // furniture keys are pixels (Cell.x/z share Board's scale), so
        // bounds are board*TILE_PIXELS, not board
        int boardPx = board * BoardFormat.TILE_PIXELS;
        boolean inBounds = true;
        boolean onGrid = true;
        for (String key : cells.keySet()) {
            String[] xz = key.split(",");
            int x = Integer.parseInt(xz[0]);
            int z = Integer.parseInt(xz[1]);
            if (x < 0 || z < 0 || x >= boardPx || z >= boardPx) {
                inBounds = false;
            }
            if (x % BoardFormat.TILE_PIXELS != 0 || z % BoardFormat.TILE_PIXELS != 0) {
                onGrid = false;
            }
        }
        check("every placement is inside the board", inBounds);
        check("furniture lands on whole-tile pixel positions", onGrid);

        boolean hasDj = false;
        boolean hasTable = false;
        boolean hasChair = false;
        boolean hasBar = false;
        for (Integer id : cells.values()) {
            int v = id.intValue();
            if (v == 6005) hasDj = true;
            if (v == 1002) hasTable = true;
            if (v == 1003) hasChair = true;
            if (v == 7003) hasBar = true;
        }
        check("club has a dj booth", hasDj);
        // the dance floor is ground-layer data, not cells
        Map<String, Integer> ground = Layout.startingGround(board, 59000);
        check("dance floor is in the ground layer",
            ground.size() == Layout.DANCE_PAD * 4);
        check("dance floor is not duplicated as cells",
            !cells.values().contains(Integer.valueOf(59000)));
        check("ground overrides land in the serialized ground",
            BoardFormat.ground(board, 4511, ground).contains("59000,0;"));
        check("club has tables and chairs", hasTable && hasChair);
        check("club has a bar", hasBar);
        check("starting layout serializes cleanly",
            BoardFormat.cells(cells).split(";").length == cells.size());

        // a tiny board must not throw or place anything outside it
        Map<String, Integer> tiny = Layout.starting(6, 6005, 1002, 1003, 7003, 2001);
        int tinyPx = 6 * BoardFormat.TILE_PIXELS;
        boolean tinyInBounds = true;
        for (String key : tiny.keySet()) {
            String[] xz = key.split(",");
            if (Integer.parseInt(xz[0]) >= tinyPx || Integer.parseInt(xz[1]) >= tinyPx) {
                tinyInBounds = false;
                break;
            }
        }
        check("layout clips to a small board", tinyInBounds);
    }

    /**
     * Board dimensions are pixels; the engine divides by the tile size to get
     * the cell map. Sending a cell count yields a zero-cell board.
     */
    static void boardDimensionsArePixels() {
        int cells = 20;
        int px = cells * BoardFormat.TILE_PIXELS;
        check("declared board size divides back to the cell count",
            px / BoardFormat.TILE_PIXELS == cells);
        check("a cell count would collapse the board to zero",
            cells / BoardFormat.TILE_PIXELS == 0);
        check("ground header repeats the same pixel size",
            BoardFormat.ground(cells, 4511).startsWith(px + ";" + px + ";"));
    }

    /**
     * GameContext.mergeChanges() does Field.set() directly on each top-level
     * key -- it replaces GameContext.userInfo wholesale rather than merging
     * fields into it. Echoing userInfo on every call, including ones with no
     * real changes at all, replaced the live object with our sparse
     * snapshot and lost whatever the client held that we did not resend.
     * GameState only attaches gameData.userInfo when this reports true.
     */
    static void changeEventsReportsWhetherAnythingChanged() {
        check("empty changeEvents has no changes", !ChangeRow.anyChanges(""));
        check("null changeEvents has no changes", !ChangeRow.anyChanges(null));
        check("an unrecognized tag alone has no changes",
            !ChangeRow.anyChanges("1,1,zzz,1,2,3"));
        check("a real tag among garbage counts as a change",
            ChangeRow.anyChanges("1,1,zzz,1,2,3;1,2,a,1,2,3"));
        check("a single AddCell counts as a change",
            ChangeRow.anyChanges("1,1,a,240,180,1001"));
    }

    // --- renderer lookups ---

    /**
     * Guards the class of crash that killed the draw loop twice: the renderer
     * dereferences these without null checks, so a forgotten entry is fatal.
     */
    static void driveStarDataCoversEveryRendererKey() {
        String[] mustExist = {
            "factoryReady", "contractReady", "contractExpired", "statusHarvest",
            "statusPrepare", "statusIndicator", "ready", "watered",
            "constructableScaffolds", "avatarTextures", "avatarActions",
            "onBoardExpansion"
        };
        String[] provided = DriveStarData.allEntries();

        for (int i = 0; i < mustExist.length; i++) {
            boolean found = false;
            for (int j = 0; j < provided.length; j++) {
                if (mustExist[i].equals(provided[j])) {
                    found = true;
                    break;
                }
            }
            check("driveStarData provides " + mustExist[i], found);
        }
        check("no duplicate driveStarData entries",
            provided.length == mustExist.length);
    }

    // --- tiny harness ---

    static void check(String what, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + what);
        } else {
            failed++;
            System.out.println("  FAIL " + what);
        }
    }
}
