package com.yermek.vikings.world;

import com.badlogic.gdx.math.Rectangle;
import com.yermek.vikings.entities.Arrow;
import com.yermek.vikings.entities.Hero;
import com.yermek.vikings.entities.HeroInput;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Всё, что происходит на уровне, без отрисовки: карта, герои, стрелы и механизмы.
 *
 * <p>Управляет игрок одним героем за раз ({@link #getActiveHero()}).
 * Остальные стоят на месте, но живут по тем же законам: падают, стоят на щите и т.д.
 */
public class GameWorld {

    private final CollisionMap map;
    private final List<Hero> heroes = new ArrayList<>();
    private final List<Arrow> arrows = new ArrayList<>();
    private final List<Rectangle> platforms = new ArrayList<>();
    private int activeIndex;

    public GameWorld(CollisionMap map) {
        this.map = map;
    }

    /** Добавить героя на уровень. Первый добавленный становится активным. */
    public <T extends Hero> T addHero(T hero) {
        heroes.add(hero);
        return hero;
    }

    /** Один кадр мира. Команды игрока получает только активный герой. */
    public void update(float delta, HeroInput input) {
        for (int i = 0; i < heroes.size(); i++) {
            heroes.get(i).update(delta, i == activeIndex ? input : HeroInput.NONE);
        }
        for (Iterator<Arrow> it = arrows.iterator(); it.hasNext(); ) {
            Arrow arrow = it.next();
            arrow.update(delta, this);
            if (!arrow.isAlive()) it.remove();
        }
    }

    /** Переключиться на следующего героя (по кругу). */
    public void switchToNextHero() {
        if (!heroes.isEmpty()) {
            activeIndex = (activeIndex + 1) % heroes.size();
        }
    }

    /** Переключиться на героя с номером {@code index} (с нуля). */
    public void switchToHero(int index) {
        if (index >= 0 && index < heroes.size()) {
            activeIndex = index;
        }
    }

    public Hero getActiveHero() {
        return heroes.get(activeIndex);
    }

    public List<Hero> getHeroes() {
        return Collections.unmodifiableList(heroes);
    }

    public List<Arrow> getArrows() {
        return Collections.unmodifiableList(arrows);
    }

    public CollisionMap getMap() {
        return map;
    }

    public void spawnArrow(float x, float y, boolean flyingRight) {
        arrows.add(new Arrow(x, y, flyingRight));
    }

    /**
     * Удар по клетке. Возвращает true, если клетка что-то сделала в ответ.
     * <ul>
     *   <li>таран ломает треснувшую стену;</li>
     *   <li>меч и стрела дёргают рычаг, и все ворота на уровне открываются.</li>
     * </ul>
     */
    public boolean hitTile(int tileX, int tileY, HitKind kind) {
        TileType type = map.getTile(tileX, tileY);
        if (type == TileType.CRACKED && kind == HitKind.DASH) {
            map.setTile(tileX, tileY, TileType.EMPTY);
            return true;
        }
        if (type == TileType.LEVER && kind != HitKind.DASH) {
            map.setTile(tileX, tileY, TileType.LEVER_ON);
            openAllGates();
            return true;
        }
        return false;
    }

    private void openAllGates() {
        for (int x = 0; x < map.getWidthInTiles(); x++) {
            for (int y = 0; y < map.getHeightInTiles(); y++) {
                if (map.getTile(x, y) == TileType.GATE) {
                    map.setTile(x, y, TileType.EMPTY);
                }
            }
        }
    }

    /**
     * Площадки, на которые может встать герой {@code self}, кроме клеток карты.
     * Сейчас это поднятые щиты других героев. Встать можно только сверху.
     */
    public List<Rectangle> getPlatformsFor(Hero self) {
        platforms.clear();
        for (Hero hero : heroes) {
            if (hero != self) {
                Rectangle platform = hero.getPlatform();
                if (platform != null) platforms.add(platform);
            }
        }
        return platforms;
    }
}
