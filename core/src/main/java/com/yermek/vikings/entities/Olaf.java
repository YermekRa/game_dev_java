package com.yermek.vikings.entities;

import com.badlogic.gdx.math.Rectangle;
import com.yermek.vikings.world.GameWorld;

/**
 * Олаф Крепкий: щитоносец. F переключает щит: вперёд или над головой.
 *
 * <p>Щит над головой даёт две вещи:
 * <ul>
 *   <li>Олаф медленно планирует вниз и может перелететь широкую пропасть;</li>
 *   <li>на щит могут встать другие герои, как на ступеньку.</li>
 * </ul>
 * Щит вперёд в шаге 3 будет защищать от врагов.
 */
public class Olaf extends Hero {

    public static final float WIDTH = 26f;
    /** Толщина щита над головой: настолько выше Олафа стоит тот, кто на нём. */
    public static final float SHIELD_THICKNESS = 6f;
    static final float GLIDE_FALL_SPEED = 80f;

    private boolean shieldUp;
    private final Rectangle shieldPlatform = new Rectangle();

    public Olaf(GameWorld world, float x, float y) {
        super(world, x, y, WIDTH);
    }

    @Override public String getName() { return "Olaf"; }
    @Override public String getAbilityHint() { return "SPACE jump   F shield up/forward (glide, step for others)"; }

    @Override protected float runSpeed() { return 160f; }
    @Override protected float jumpSpeed() { return 480f; } // ≈ 2.4 клетки, Олаф тяжёлый

    @Override
    protected float maxFallSpeed() {
        return shieldUp ? GLIDE_FALL_SPEED : super.maxFallSpeed();
    }

    @Override
    protected void updateAbility(float dt, HeroInput input, boolean actionPressed, boolean action2Pressed) {
        if (actionPressed) {
            shieldUp = !shieldUp;
        }
    }

    @Override
    public Rectangle getPlatform() {
        if (!shieldUp) return null;
        // Щит чуть шире Олафа, чтобы на него было проще запрыгнуть.
        return shieldPlatform.set(bounds.x - 4f, bounds.y + bounds.height,
                bounds.width + 8f, SHIELD_THICKNESS);
    }

    public boolean isShieldUp() {
        return shieldUp;
    }

    public void setShieldUp(boolean shieldUp) {
        this.shieldUp = shieldUp;
    }
}
