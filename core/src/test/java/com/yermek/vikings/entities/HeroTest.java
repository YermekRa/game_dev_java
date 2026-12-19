package com.yermek.vikings.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.GridMap;
import org.junit.jupiter.api.Test;

/**
 * Тесты общей физики героя на маленьких картах из строк. Графика не нужна:
 * герой знает о мире только через карту клеток.
 */
class HeroTest {

    static final float DT = 1f / 60f;
    static final HeroInput RIGHT = new HeroInput(false, true, false, false);
    static final HeroInput LEFT = new HeroInput(true, false, false, false);
    static final HeroInput JUMP = new HeroInput(false, false, true, true);
    static final HeroInput HOLD_JUMP = new HeroInput(false, false, false, true);

    /** Мир с одним «обычным» героем (у Балеога стандартные бег и прыжок). */
    private static Hero hero(float x, float y, String... rows) {
        GameWorld world = new GameWorld(new GridMap(rows));
        return world.addHero(new Baleog(world, x, y));
    }

    static void run(Hero hero, HeroInput input, float seconds) {
        for (float t = 0; t < seconds; t += DT) hero.update(DT, input);
    }

    @Test
    void fallsAndLandsOnFloor() {
        Hero hero = hero(40, 90,
                "......",
                "......",
                "......",
                "######");
        run(hero, HeroInput.NONE, 1f);
        assertTrue(hero.isOnGround());
        assertEquals(32f, hero.getY(), 0.001f);
        assertEquals(0f, hero.getVelocityY(), 0.001f);
    }

    @Test
    void stopsAtWall() {
        Hero hero = hero(32, 32,
                "......#",
                "......#",
                "#######");
        run(hero, RIGHT, 3f);
        assertEquals(6 * 32f - hero.getWidth(), hero.getX(), 0.001f);
        assertTrue(hero.isOnGround());
    }

    @Test
    void cannotLeaveMapToTheLeft() {
        Hero hero = hero(40, 32, "....", "####");
        run(hero, LEFT, 2f);
        assertEquals(0f, hero.getX(), 0.001f);
    }

    @Test
    void jumpReachesAboutThreeTilesAndLandsAgain() {
        Hero hero = hero(40, 32, "....", "....", "....", "....", "....", "####");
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
        Hero hero = hero(40, 32, "....", "....", "....", "....", "####");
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
        Hero hero = hero(40, 32,
                "####",
                "....",
                "....",
                "####");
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
        Hero hero = hero(40, 32, "....", "....", "....", "....", "####");
        run(hero, HeroInput.NONE, 0.2f);
        hero.update(DT, JUMP);
        run(hero, HOLD_JUMP, 0.15f);
        float vyBefore = hero.getVelocityY();
        hero.update(DT, JUMP);
        assertTrue(hero.getVelocityY() < vyBefore, "второй прыжок в воздухе не должен срабатывать");
        assertFalse(hero.isOnGround());
    }
}
