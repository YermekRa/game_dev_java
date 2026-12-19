package com.yermek.vikings.entities;

import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.HitKind;

/**
 * Эрик Быстрый: бегает быстрее всех, прыгает выше всех
 * и тараном (F) пробивает треснувшие стены.
 */
public class Erik extends Hero {

    public static final float WIDTH = 22f;

    static final float DASH_SPEED = 430f;
    static final float DASH_TIME = 0.3f;
    static final float DASH_COOLDOWN = 0.4f;

    private float dashTimer;
    private float cooldownTimer;

    public Erik(GameWorld world, float x, float y) {
        super(world, x, y, WIDTH);
    }

    @Override public String getName() { return "Erik"; }
    @Override public String getAbilityHint() { return "SPACE high jump   F dash (breaks cracked walls)"; }

    @Override protected float runSpeed() { return 200f; }
    @Override protected float jumpSpeed() { return 580f; } // ≈ 3.5 клетки

    @Override
    protected void updateAbility(float dt, HeroInput input, boolean actionPressed, boolean action2Pressed) {
        cooldownTimer = Math.max(0f, cooldownTimer - dt);
        if (dashTimer > 0f) {
            dashTimer -= dt;
            velocityX = (facingRight ? 1 : -1) * DASH_SPEED;
            if (dashTimer <= 0f) {
                velocityX *= 0.4f; // после тарана не останавливаемся резко
            }
        } else if (actionPressed && cooldownTimer <= 0f) {
            dashTimer = DASH_TIME;
            cooldownTimer = DASH_TIME + DASH_COOLDOWN;
        }
    }

    @Override
    protected boolean isHorizontalLocked() {
        return isDashing();
    }

    @Override
    protected boolean breakWall(int col, int fromRow, int toRow) {
        if (!isDashing()) return false;
        boolean broke = false;
        for (int row = fromRow; row <= toRow; row++) {
            broke |= world.hitTile(col, row, HitKind.DASH);
        }
        return broke;
    }

    @Override
    protected void onWallBlocked() {
        dashTimer = 0f; // врезался в обычную стену: таран закончился
    }

    public boolean isDashing() {
        return dashTimer > 0f;
    }
}
