package com.yermek.vikings.entities;

import static com.yermek.vikings.entities.HeroTest.DT;
import static com.yermek.vikings.entities.HeroTest.HOLD_JUMP;
import static com.yermek.vikings.entities.HeroTest.JUMP;
import static com.yermek.vikings.entities.HeroTest.RIGHT;
import static com.yermek.vikings.entities.HeroTest.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.GridMap;
import com.yermek.vikings.world.TileType;
import org.junit.jupiter.api.Test;

/** Способности трёх героев и переключение между ними. */
class AbilitiesTest {

    private static final HeroInput ACTION = new HeroInput(false, false, false, false, true, false);
    private static final HeroInput ACTION2 = new HeroInput(false, false, false, false, false, true);
    private static final HeroInput DASH_RIGHT = new HeroInput(false, true, false, false, true, false);

    private static void runWorld(GameWorld world, HeroInput input, float seconds) {
        for (float t = 0; t < seconds; t += DT) world.update(DT, input);
    }

    // ---------- Эрик ----------

    @Test
    void erikJumpsHigherThanOthers() {
        GameWorld world = new GameWorld(new GridMap(
                "....", "....", "....", "....", "....", "....", "####"));
        Erik erik = world.addHero(new Erik(world, 40, 32));
        run(erik, HeroInput.NONE, 0.2f);
        erik.update(DT, JUMP);
        float maxY = 0;
        for (int i = 0; i < 120; i++) {
            erik.update(DT, HOLD_JUMP);
            maxY = Math.max(maxY, erik.getY());
        }
        assertTrue(maxY - 32f > 96f, "Эрик должен запрыгивать на 3 клетки, а прыгнул на " + (maxY - 32f));
    }

    @Test
    void erikDashBreaksCrackedWall() {
        GridMap map = new GridMap(
                "....#...",
                "....C...",
                "....C...",
                "########");
        GameWorld world = new GameWorld(map);
        Erik erik = world.addHero(new Erik(world, 40, 32));
        run(erik, HeroInput.NONE, 0.1f);

        erik.update(DT, DASH_RIGHT);
        run(erik, RIGHT, 1f);

        assertEquals(TileType.EMPTY, map.getTile(4, 1));
        assertEquals(TileType.EMPTY, map.getTile(4, 2));
        assertEquals(TileType.SOLID, map.getTile(4, 3), "обычная стена над проломом цела");
        assertTrue(erik.getX() > 5 * 32f, "Эрик прошёл через пролом");
    }

    @Test
    void walkingIntoCrackedWallDoesNotBreakIt() {
        GridMap map = new GridMap("....C...", "....C...", "########");
        GameWorld world = new GameWorld(map);
        Erik erik = world.addHero(new Erik(world, 40, 32));
        run(erik, RIGHT, 2f);
        assertEquals(TileType.CRACKED, map.getTile(4, 1));
        assertEquals(4 * 32f - Erik.WIDTH, erik.getX(), 0.001f);
    }

    @Test
    void dashDoesNotBreakNormalWall() {
        GridMap map = new GridMap("....#...", "....#...", "########");
        GameWorld world = new GameWorld(map);
        Erik erik = world.addHero(new Erik(world, 40, 32));
        erik.update(DT, DASH_RIGHT);
        run(erik, RIGHT, 1f);
        assertEquals(TileType.SOLID, map.getTile(4, 1));
        assertFalse(erik.isDashing());
    }

    // ---------- Балеог ----------

    @Test
    void arrowHitsLeverAndOpensGates() {
        GridMap map = new GridMap(
                "..G......",
                "..G.....L",
                "#########");
        GameWorld world = new GameWorld(map);
        // Рычаг справа от Балеога, ворота слева. Стрела летит на высоте груди.
        world.addHero(new Baleog(world, 4 * 32f, 32));
        world.update(DT, ACTION2);
        runWorld(world, HeroInput.NONE, 1f);

        assertEquals(TileType.LEVER_ON, map.getTile(8, 1));
        assertEquals(TileType.EMPTY, map.getTile(2, 1));
        assertEquals(TileType.EMPTY, map.getTile(2, 2));
        assertTrue(world.getArrows().isEmpty(), "стрела исчезла после попадания");
    }

    @Test
    void arrowStopsAtWallWithoutOpeningGates() {
        GridMap map = new GridMap("G.......#", "#########");
        GameWorld world = new GameWorld(map);
        world.addHero(new Baleog(world, 64, 32));
        world.update(DT, ACTION2);
        assertEquals(1, world.getArrows().size());
        runWorld(world, HeroInput.NONE, 1f);
        assertTrue(world.getArrows().isEmpty());
        assertEquals(TileType.GATE, map.getTile(0, 1));
    }

    @Test
    void swordHitsAdjacentLever() {
        GridMap map = new GridMap("G...L", "#####");
        GameWorld world = new GameWorld(map);
        Baleog baleog = world.addHero(new Baleog(world, 4 * 32f - Baleog.WIDTH - 4, 32));
        world.update(DT, ACTION);
        assertTrue(baleog.isSwinging());
        assertEquals(TileType.LEVER_ON, map.getTile(4, 1));
        assertEquals(TileType.EMPTY, map.getTile(0, 1));
    }

    // ---------- Олаф ----------

    @Test
    void olafGlidesWithShieldUp() {
        GameWorld world = new GameWorld(new GridMap(".", ".", ".", ".", ".", ".", ".", ".", ".", "."));
        Olaf olaf = world.addHero(new Olaf(world, 0, 300));
        olaf.update(DT, ACTION);
        assertTrue(olaf.isShieldUp());
        run(olaf, HeroInput.NONE, 1f);
        assertEquals(-Olaf.GLIDE_FALL_SPEED, olaf.getVelocityY(), 0.001f);

        olaf.update(DT, ACTION);
        assertFalse(olaf.isShieldUp());
        run(olaf, HeroInput.NONE, 0.3f);
        assertTrue(olaf.getVelocityY() < -Olaf.GLIDE_FALL_SPEED * 2, "без щита падает быстро");
    }

    @Test
    void heroCanStandOnOlafsShield() {
        GameWorld world = new GameWorld(new GridMap("....", "....", "....", "....", "####"));
        Olaf olaf = world.addHero(new Olaf(world, 32, 32));
        Baleog baleog = world.addHero(new Baleog(world, 34, 32 + 100));
        olaf.setShieldUp(true);

        runWorld(world, HeroInput.NONE, 1f);

        float shieldTop = 32 + Hero.HEIGHT + Olaf.SHIELD_THICKNESS;
        assertEquals(shieldTop, baleog.getY(), 0.001f);
        assertTrue(baleog.isOnGround());
        assertNotNull(olaf.getPlatform());
    }

    @Test
    void shieldIsNotAPlatformWhenForward() {
        GameWorld world = new GameWorld(new GridMap("....", "....", "....", "....", "####"));
        Olaf olaf = world.addHero(new Olaf(world, 32, 32));
        Baleog baleog = world.addHero(new Baleog(world, 34, 32 + 100));
        assertNull(olaf.getPlatform());
        runWorld(world, HeroInput.NONE, 1f);
        assertEquals(32f, baleog.getY(), 0.001f, "Балеог проходит сквозь Олафа и стоит на полу");
    }

    // ---------- Переключение ----------

    @Test
    void onlyActiveHeroReceivesInput() {
        GameWorld world = new GameWorld(new GridMap("..........", "##########"));
        Erik erik = world.addHero(new Erik(world, 32, 32));
        Baleog baleog = world.addHero(new Baleog(world, 96, 32));
        Olaf olaf = world.addHero(new Olaf(world, 160, 32));

        assertSame(erik, world.getActiveHero());
        runWorld(world, RIGHT, 0.3f);
        assertTrue(erik.getX() > 32f);
        assertEquals(96f, baleog.getX(), 0.001f);

        world.switchToNextHero();
        assertSame(baleog, world.getActiveHero());
        world.switchToNextHero();
        world.switchToNextHero();
        assertSame(erik, world.getActiveHero(), "переключение идёт по кругу");

        world.switchToHero(2);
        assertSame(olaf, world.getActiveHero());
    }
}
