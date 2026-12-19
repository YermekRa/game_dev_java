package com.yermek.vikings.entities;

import com.badlogic.gdx.math.MathUtils;
import com.yermek.vikings.world.CollisionMap;
import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.HitKind;

/** Стрела Балеога: летит прямо, без гравитации, и бьёт первую твёрдую клетку на пути. */
public class Arrow {

    public static final float SPEED = 420f;
    public static final float LENGTH = 14f;
    static final float MAX_LIFETIME = 2f;

    private float x;
    private final float y;
    private final boolean flyingRight;
    private float lifetime;
    private boolean alive = true;

    /** @param x кончик стрелы, @param y высота полёта */
    public Arrow(float x, float y, boolean flyingRight) {
        this.x = x;
        this.y = y;
        this.flyingRight = flyingRight;
    }

    public void update(float dt, GameWorld world) {
        if (!alive) return;
        lifetime += dt;
        if (lifetime > MAX_LIFETIME) {
            alive = false;
            return;
        }
        x += (flyingRight ? SPEED : -SPEED) * dt;

        CollisionMap map = world.getMap();
        int tileX = MathUtils.floor(x / map.getTileSize());
        int tileY = MathUtils.floor(y / map.getTileSize());
        if (map.isSolid(tileX, tileY)) {
            world.hitTile(tileX, tileY, HitKind.ARROW);
            alive = false;
        }
    }

    /** Кончик стрелы. */
    public float getTipX() { return x; }
    public float getY() { return y; }
    public boolean isFlyingRight() { return flyingRight; }
    public boolean isAlive() { return alive; }
}
