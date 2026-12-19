package com.yermek.vikings.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.GridMap;
import com.yermek.vikings.world.TileType;
import com.yermek.vikings.world.TmxGridLoader;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Проходит первый уровень «ботом»: проверяет, что уровень проходим
 * и что каждый герой действительно нужен. Если поменяешь карту в Tiled
 * так, что её станет не пройти, этот тест упадёт.
 */
class Level1WalkthroughTest {

    private static final float DT = 1f / 60f;
    private static final float TS = 32f;

    private GridMap map;
    private GameWorld world;
    private Erik erik;
    private Baleog baleog;
    private Olaf olaf;

    private void loadLevel() throws Exception {
        // Тесты запускаются из папки core, уровень лежит в ../assets.
        map = TmxGridLoader.load(Path.of("..", "assets", "maps", "level1.tmx"));
        world = new GameWorld(map);
        float y = 3 * TS; // верх земли
        erik = world.addHero(new Erik(world, 2 * TS, y));
        baleog = world.addHero(new Baleog(world, 4 * TS, y));
        olaf = world.addHero(new Olaf(world, 6 * TS, y));
    }

    private void tick(HeroInput input) {
        world.update(DT, input);
    }

    private void select(Hero hero) {
        world.switchToHero(world.getHeroes().indexOf(hero));
    }

    /** Идти к точке по X и остановиться (с точностью до полуклетки: герой тормозит не сразу). */
    private void walkTo(Hero hero, float centerX) {
        select(hero);
        for (int i = 0; i < 1200; i++) {
            float dx = centerX - hero.getCenterX();
            if (Math.abs(dx) < 8f) break; // дальше доедет по инерции
            tick(new HeroInput(dx < 0, dx > 0, false, false));
        }
        for (int i = 0; i < 30; i++) tick(HeroInput.NONE);
        assertEquals(centerX, hero.getCenterX(), 12f, hero.getName() + " не дошёл до точки");
    }

    /** Бежать вправо и прыгать при каждой возможности, пока не окажемся правее x. */
    private void runAndJumpRightUntil(Hero hero, float x, float seconds) {
        select(hero);
        for (float t = 0; t < seconds; t += DT) {
            if (hero.getX() > x && hero.isOnGround()) return;
            tick(new HeroInput(false, true, hero.isOnGround(), true));
        }
        fail(hero.getName() + " не добрался до x=" + x + ", стоит на x=" + hero.getX() + ", y=" + hero.getY());
    }

    /** Разбежаться вправо и прыгнуть у самого края пропасти ({@code edgeX} — где кончается земля). */
    private void jumpPitRight(Hero hero, float edgeX, float landX, float seconds) {
        select(hero);
        for (float t = 0; t < seconds; t += DT) {
            if (hero.getX() > landX && hero.isOnGround()) return;
            boolean atEdge = hero.getX() + hero.getWidth() >= edgeX - 2f;
            tick(new HeroInput(false, true, atEdge && hero.isOnGround(), true));
        }
        fail(hero.getName() + " не перепрыгнул пропасть, x=" + hero.getX() + ", y=" + hero.getY());
    }

    @Test
    void levelCanBeCompletedOnlyWithAllThreeHeroes() throws Exception {
        loadLevel();

        // 1. Эрик пробивает треснувшую стену тараном.
        walkTo(erik, 10.5f * TS);
        select(erik);
        tick(new HeroInput(false, true, false, false, true, false));
        for (int i = 0; i < 40; i++) tick(new HeroInput(false, true, false, false));
        assertEquals(TileType.EMPTY, map.getTile(12, 3), "Эрик пробил стену");
        assertEquals(TileType.EMPTY, map.getTile(12, 4));

        // 2. Все перепрыгивают маленькую пропасть.
        for (Hero hero : world.getHeroes()) {
            walkTo(hero, 14f * TS);
            jumpPitRight(hero, 17f * TS, 20f * TS, 3f);
            walkTo(hero, 20.5f * TS);
        }

        // 3. Ворота закрыты, пока Балеог не попадёт стрелой в рычаг (надо подпрыгнуть).
        assertEquals(TileType.GATE, map.getTile(25, 3));
        walkTo(baleog, 21.4f * TS);
        select(baleog);
        tick(new HeroInput(false, false, true, true));
        boolean shot = false;
        for (int i = 0; i < 90; i++) {
            boolean fire = !shot && baleog.getY() > 3 * TS + 45f;
            shot |= fire;
            tick(new HeroInput(false, false, false, true, false, fire));
        }
        assertTrue(shot);
        assertEquals(TileType.LEVER_ON, map.getTile(22, 5), "стрела попала в рычаг");
        assertEquals(TileType.EMPTY, map.getTile(25, 3), "ворота открылись");

        // 4. Эрик сам запрыгивает на уступ (3 клетки), проходит по мосту и спрыгивает.
        walkTo(erik, 28.5f * TS);
        runAndJumpRightUntil(erik, 44f * TS, 8f);

        // 5. Балеогу уступ не по силам...
        walkTo(baleog, 28.5f * TS);
        select(baleog);
        for (int i = 0; i < 90; i++) tick(new HeroInput(false, true, baleog.isOnGround(), true));
        assertTrue(baleog.getY() < 5 * TS, "без щита Олафа Балеог не запрыгивает на уступ");

        // ...а со щита Олафа — может.
        walkTo(baleog, 26f * TS);
        walkTo(olaf, 29.2f * TS);
        select(olaf);
        tick(new HeroInput(false, false, false, false, true, false)); // щит вверх
        assertTrue(olaf.isShieldUp());
        runAndJumpRightUntil(baleog, 44f * TS, 8f);

        // 6. Олаф перелетает широкую пропасть под мостом, планируя на щите.
        jumpPitRight(olaf, 35f * TS, 41f * TS, 6f);
        assertTrue(olaf.getY() >= 3 * TS - 0.01f, "Олаф стоит на земле за пропастью");

        // Все трое за мостом.
        for (Hero hero : world.getHeroes()) {
            assertTrue(hero.getX() > 41 * TS, hero.getName() + " не прошёл уровень");
        }
    }

    @Test
    void olafCannotCrossWidePitWithoutShield() throws Exception {
        loadLevel();
        map.setTile(25, 3, TileType.EMPTY); // откроем ворота сразу
        map.setTile(25, 4, TileType.EMPTY);
        map.setTile(25, 5, TileType.EMPTY);
        olaf.setPosition(33 * TS, 3 * TS);
        select(olaf);
        for (int i = 0; i < 200; i++) {
            boolean atEdge = olaf.getX() + olaf.getWidth() >= 35 * TS - 2f;
            tick(new HeroInput(false, true, atEdge && olaf.isOnGround(), true));
        }
        assertTrue(olaf.getY() < 0, "без щита Олаф падает в пропасть");
    }
}
