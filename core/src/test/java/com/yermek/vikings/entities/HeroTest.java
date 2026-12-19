package com.yermek.vikings.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yermek.vikings.world.CollisionMap;
import org.junit.jupiter.api.Test;

/**
 * Тесты физики героя на маленьких картах из строк. Графика не нужна:
 * герой знает о мире только через {@link CollisionMap}.
 */
class HeroTest {

    private static final float DT = 1f / 60f;
    private static final HeroInput RIGHT = new HeroInput(false, true, false, false);
    private static final HeroInput LEFT = new HeroInput(true, false, false, false);
    private static final HeroInput JUMP = new HeroInput(false, false, true, true);
    private static final HeroInput HOLD_JUMP = new HeroInput(false, false, false, true);

    /** Карта из строк: '#' — стена, верхняя строка — верх карты. Клетка 32 px. */
    private static CollisionMap grid(String... rows) {
        return new CollisionMap() {
            public float getTileSize() { return 32f; }
            public int getWidthInTiles() { return rows[0].length(); }
            public int getHeightInTiles() { return rows.length; }
            public boolean isSolid(int x, int y) {
                if (x < 0 || x >= rows[0].length()) return true;
                if (y < 0 || y >= rows.length) return false;
                return rows[rows.length - 1 - y].charAt(x) == '#';
            }
        };
    }

    private static void run(Hero hero, HeroInput input, float seconds) {
        for (float t = 0; t < seconds; t += DT) hero.update(DT, input);
    }

    @Test
    void fallsAndLandsOnFloor() {
        Hero hero = new Hero(grid(
                "......",
                "......",
                "......",
                "######"), 40, 90);
        run(hero, HeroInput.NONE, 1f);
        assertTrue(hero.isOnGround());
        assertEquals(32f, hero.getY(), 0.001f);
        assertEquals(0f, hero.getVelocityY(), 0.001f);
    }

    @Test
    void stopsAtWall() {
        Hero hero = new Hero(grid(
                "......#",
                "......#",
                "#######"), 32, 32);
        run(hero, RIGHT, 3f);
        assertEquals(6 * 32f - Hero.WIDTH, hero.getX(), 0.001f);
        assertTrue(hero.isOnGround());
    }

    @Test
    void cannotLeaveMapToTheLeft() {
        Hero hero = new Hero(grid("....", "####"), 40, 32);
        run(hero, LEFT, 2f);
        assertEquals(0f, hero.getX(), 0.001f);
    }

    @Test
    void jumpReachesAboutThreeTilesAndLandsAgain() {
        Hero hero = new Hero(grid(
                "....",
                "....",
                "....",
                "....",
                "....",
                "####"), 40, 32);
        run(hero, HeroInput.NONE, 0.2f);
        hero.update(DT, JUMP);
        float maxY = hero.getY();
        for (int i = 0; i < 120; i++) {
            hero.update(DT, HOLD_JUMP);
            maxY = Math.max(maxY, hero.getY());
        }
        float jumpHeight = maxY - 32f;
        assertTrue(jumpHeight > 80f && jumpHeight < 96f, "высота прыжка " + jumpHeight);
        assertTrue(hero.isOnGround());
    }

    @Test
    void releasingJumpEarlyGivesLowerJump() {
        Hero hero = new Hero(grid("....", "....", "....", "....", "####"), 40, 32);
        run(hero, HeroInput.NONE, 0.2f);
        hero.update(DT, JUMP);
        float maxY = hero.getY();
        for (int i = 0; i < 120; i++) {
            hero.update(DT, HeroInput.NONE);
            maxY = Math.max(maxY, hero.getY());
        }
        assertTrue(maxY - 32f < 30f, "короткий прыжок " + (maxY - 32f));
    }

    @Test
    void headBumpsCeiling() {
        Hero hero = new Hero(grid(
                "####",
                "....",
                "....",
                "####"), 40, 32);
        run(hero, HeroInput.NONE, 0.2f);
        hero.update(DT, JUMP);
        float maxTop = 0;
        for (int i = 0; i < 60; i++) {
            hero.update(DT, HOLD_JUMP);
            maxTop = Math.max(maxTop, hero.getY() + Hero.HEIGHT);
        }
        assertEquals(3 * 32f, maxTop, 0.001f);
        assertTrue(hero.isOnGround());
    }

    @Test
    void cannotDoubleJumpInAir() {
        Hero hero = new Hero(grid("....", "....", "....", "....", "####"), 40, 32);
        run(hero, HeroInput.NONE, 0.2f);
        hero.update(DT, JUMP);
        run(hero, HOLD_JUMP, 0.15f);
        float vyBefore = hero.getVelocityY();
        hero.update(DT, JUMP);
        assertTrue(hero.getVelocityY() < vyBefore, "второй прыжок в воздухе не должен срабатывать");
        assertFalse(hero.isOnGround());
    }
}
