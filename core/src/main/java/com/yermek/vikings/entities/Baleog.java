package com.yermek.vikings.entities;

import com.badlogic.gdx.math.Rectangle;
import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.HitKind;

/**
 * Балеог Свирепый: боец. Бьёт мечом (F) и стреляет из лука (G).
 * Меч и стрела дёргают рычаги; в шаге 3 они же будут бить врагов.
 */
public class Baleog extends Hero {

    public static final float WIDTH = 22f;

    static final float SWORD_TIME = 0.22f;
    static final float SWORD_REACH = 20f;
    static final float BOW_COOLDOWN = 0.45f;
    /** Высота, на которой летит стрела, от ног героя. */
    static final float ARROW_HEIGHT = 26f;

    private float swordTimer;
    private float bowTimer;
    private final Rectangle swordBox = new Rectangle();

    public Baleog(GameWorld world, float x, float y) {
        super(world, x, y, WIDTH);
    }

    @Override public String getName() { return "Baleog"; }
    @Override public String getAbilityHint() { return "SPACE jump   F sword   G bow (hit levers)"; }

    @Override
    protected void updateAbility(float dt, HeroInput input, boolean actionPressed, boolean action2Pressed) {
        swordTimer = Math.max(0f, swordTimer - dt);
        bowTimer = Math.max(0f, bowTimer - dt);

        if (actionPressed && swordTimer <= 0f) {
            swordTimer = SWORD_TIME;
            swingSword();
        }
        if (action2Pressed && bowTimer <= 0f) {
            bowTimer = BOW_COOLDOWN;
            float x = facingRight ? bounds.x + bounds.width : bounds.x;
            world.spawnArrow(x, bounds.y + ARROW_HEIGHT, facingRight);
        }
    }

    /** Ударить по всем клеткам, которые задевает меч перед героем. */
    private void swingSword() {
        float x = facingRight ? bounds.x + bounds.width : bounds.x - SWORD_REACH;
        swordBox.set(x, bounds.y + 12f, SWORD_REACH, 22f);
        float ts = map.getTileSize();
        for (int col = tile(swordBox.x, ts); col <= tile(swordBox.x + swordBox.width, ts); col++) {
            for (int row = tile(swordBox.y, ts); row <= tile(swordBox.y + swordBox.height, ts); row++) {
                world.hitTile(col, row, HitKind.SWORD);
            }
        }
    }

    public boolean isSwinging() {
        return swordTimer > 0f;
    }
}
