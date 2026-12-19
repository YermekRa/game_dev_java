package com.yermek.vikings.entities;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.yermek.vikings.world.CollisionMap;
import com.yermek.vikings.world.GameWorld;

/**
 * Общий предок всех героев: бег, прыжок, гравитация и столкновения с клетками карты.
 *
 * <p>Как это работает за один кадр ({@link #update}):
 * <ol>
 *   <li>Герой обновляет свою способность ({@link #updateAbility}).</li>
 *   <li>По нажатым клавишам меняем скорость (разгон, торможение, прыжок).</li>
 *   <li>Добавляем гравитацию к вертикальной скорости.</li>
 *   <li>Двигаем героя сначала по X и выталкиваем из стен,
 *       затем по Y и выталкиваем из пола и потолка.
 *       Раздельное движение по осям — самый простой надёжный способ
 *       не застревать в углах.</li>
 * </ol>
 *
 * <p>Наследники ({@link Erik}, {@link Baleog}, {@link Olaf}) меняют параметры
 * через методы вроде {@link #jumpSpeed()} и добавляют способности,
 * переопределяя «крючки» ({@link #updateAbility}, {@link #breakWall}, {@link #getPlatform}).
 *
 * <p>Позиция героя — левый нижний угол его прямоугольника, в пикселях мира.
 */
public abstract class Hero {

    public static final float HEIGHT = 40f;

    // Общие параметры управления. Скорость бега и прыжка у каждого героя своя.
    static final float RUN_ACCEL = 1400f;       // разгон на земле, пикс/с²
    static final float AIR_ACCEL = 900f;        // разгон в воздухе (управление слабее)
    static final float FRICTION = 1800f;        // торможение, когда клавиши отпущены
    static final float GRAVITY = 1500f;         // ускорение свободного падения, пикс/с²
    static final float MAX_FALL_SPEED = 700f;   // ограничение скорости падения
    static final float JUMP_CUT = 0.45f;        // потолок скорости взлёта, если прыжок отпущен рано
    static final float COYOTE_TIME = 0.08f;     // можно прыгнуть чуть позже, чем сошёл с края
    static final float JUMP_BUFFER = 0.10f;     // нажатие чуть раньше приземления тоже засчитывается

    /** Маленький зазор, чтобы край героя, лежащий ровно на границе клетки, не задевал соседнюю. */
    private static final float EPS = 0.001f;

    protected final GameWorld world;
    protected final CollisionMap map;
    protected final Rectangle bounds;

    protected float velocityX;
    protected float velocityY;
    protected boolean onGround;
    protected boolean facingRight = true;

    private float timeSinceGrounded = Float.MAX_VALUE;
    private float timeSinceJumpPressed = Float.MAX_VALUE;

    protected Hero(GameWorld world, float x, float y, float width) {
        this.world = world;
        this.map = world.getMap();
        this.bounds = new Rectangle(x, y, width, HEIGHT);
    }

    /** Имя героя для подсказок на экране. */
    public abstract String getName();

    /** Подсказка, какие клавиши что делают у этого героя. */
    public abstract String getAbilityHint();

    /** Максимальная скорость бега, пикс/с. */
    protected float runSpeed() { return 170f; }

    /** Начальная скорость прыжка. Высота прыжка ≈ jumpSpeed² / (2 · GRAVITY). */
    protected float jumpSpeed() { return 520f; }

    /** Максимальная скорость падения. Олаф со щитом над головой падает медленно. */
    protected float maxFallSpeed() { return MAX_FALL_SPEED; }

    /** Обновить способность героя. Вызывается в начале каждого шага физики. */
    protected void updateAbility(float dt, HeroInput input, boolean actionPressed, boolean action2Pressed) { }

    /** Если true, бег не управляется клавишами (например, во время тарана). */
    protected boolean isHorizontalLocked() { return false; }

    /**
     * Герой упёрся в стену в столбце {@code col}. Можно попробовать её сломать.
     * Верните true, если что-то сломали; тогда физика проверит столбец ещё раз.
     */
    protected boolean breakWall(int col, int fromRow, int toRow) { return false; }

    /** Вызывается, когда герой упёрся в стену и остановился. */
    protected void onWallBlocked() { }

    /**
     * Площадка, на которую могут встать другие герои (поднятый щит Олафа),
     * или null, если её нет.
     */
    public Rectangle getPlatform() { return null; }

    /**
     * Обновить героя на {@code delta} секунд.
     * Большие паузы (например, при перетаскивании окна) режем на шаги,
     * чтобы герой не «пролетал» сквозь тонкие стены.
     */
    public void update(float delta, HeroInput input) {
        final float maxStep = 1f / 60f;
        boolean jumpPressed = input.jumpPressed();
        boolean actionPressed = input.actionPressed();
        boolean action2Pressed = input.action2Pressed();
        while (delta > 0f) {
            float step = Math.min(delta, maxStep);
            step(step, input, jumpPressed, actionPressed, action2Pressed);
            // нажатия засчитываем один раз
            jumpPressed = false;
            actionPressed = false;
            action2Pressed = false;
            delta -= step;
        }
    }

    private void step(float dt, HeroInput input, boolean jumpPressed,
                      boolean actionPressed, boolean action2Pressed) {
        int direction = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        if (direction != 0 && !isHorizontalLocked()) {
            facingRight = direction > 0;
        }

        updateAbility(dt, input, actionPressed, action2Pressed);

        // --- 1. Горизонтальная скорость ---
        if (!isHorizontalLocked()) {
            if (direction != 0) {
                float accel = onGround ? RUN_ACCEL : AIR_ACCEL;
                velocityX = approach(velocityX, direction * runSpeed(), accel * dt);
            } else {
                float decel = onGround ? FRICTION : AIR_ACCEL * 0.5f;
                velocityX = approach(velocityX, 0f, decel * dt);
            }
        }

        // --- 2. Прыжок ---
        timeSinceGrounded = onGround ? 0f : timeSinceGrounded + dt;
        timeSinceJumpPressed = jumpPressed ? 0f : timeSinceJumpPressed + dt;

        boolean canJump = timeSinceGrounded <= COYOTE_TIME;
        boolean wantsJump = timeSinceJumpPressed <= JUMP_BUFFER;
        if (canJump && wantsJump) {
            velocityY = jumpSpeed();
            onGround = false;
            timeSinceGrounded = Float.MAX_VALUE;
            timeSinceJumpPressed = Float.MAX_VALUE;
        }
        // Отпустил прыжок, пока летит вверх: прыжок получается ниже.
        if (!input.jumpHeld()) {
            velocityY = Math.min(velocityY, jumpSpeed() * JUMP_CUT);
        }

        // --- 3. Гравитация ---
        velocityY = Math.max(velocityY - GRAVITY * dt, -maxFallSpeed());

        // --- 4. Движение и столкновения, по одной оси за раз ---
        moveX(velocityX * dt);
        onGround = false;
        moveY(velocityY * dt);
    }

    private void moveX(float dx) {
        if (dx == 0f) return;
        bounds.x += dx;
        float ts = map.getTileSize();
        int bottomRow = tile(bounds.y, ts);
        int topRow = tile(bounds.y + bounds.height - EPS, ts);

        int col = dx > 0f ? tile(bounds.x + bounds.width - EPS, ts) : tile(bounds.x, ts);
        if (!anySolidInColumn(col, bottomRow, topRow)) return;
        if (breakWall(col, bottomRow, topRow) && !anySolidInColumn(col, bottomRow, topRow)) {
            return; // стену пробили, едем дальше
        }
        if (dx > 0f) {
            bounds.x = col * ts - bounds.width; // прижали к левой грани стены
        } else {
            bounds.x = (col + 1) * ts; // прижали к правой грани стены
        }
        velocityX = 0f;
        onWallBlocked();
    }

    private void moveY(float dy) {
        if (dy == 0f) return;
        float previousBottom = bounds.y;
        bounds.y += dy;
        float ts = map.getTileSize();
        int leftCol = tile(bounds.x, ts);
        int rightCol = tile(bounds.x + bounds.width - EPS, ts);

        if (dy > 0f) {
            int row = tile(bounds.y + bounds.height - EPS, ts);
            if (anySolidInRow(row, leftCol, rightCol)) {
                bounds.y = row * ts - bounds.height; // ударился головой о потолок
                velocityY = 0f;
            }
            return;
        }

        int row = tile(bounds.y, ts);
        if (anySolidInRow(row, leftCol, rightCol)) {
            land((row + 1) * ts); // встал на пол
            return;
        }
        // Площадки других героев: встать можно, только если падаешь на них сверху.
        for (Rectangle platform : world.getPlatformsFor(this)) {
            float top = platform.y + platform.height;
            boolean wasAbove = previousBottom >= top - EPS;
            boolean overlapsX = bounds.x < platform.x + platform.width
                    && bounds.x + bounds.width > platform.x;
            if (wasAbove && bounds.y < top && overlapsX) {
                land(top);
                return;
            }
        }
    }

    private void land(float groundY) {
        bounds.y = groundY;
        velocityY = 0f;
        onGround = true;
    }

    private boolean anySolidInColumn(int col, int fromRow, int toRow) {
        for (int row = fromRow; row <= toRow; row++) {
            if (map.isSolid(col, row)) return true;
        }
        return false;
    }

    private boolean anySolidInRow(int row, int fromCol, int toCol) {
        for (int col = fromCol; col <= toCol; col++) {
            if (map.isSolid(col, row)) return true;
        }
        return false;
    }

    /** Номер клетки, в которую попадает координата. */
    protected static int tile(float coord, float tileSize) {
        return MathUtils.floor(coord / tileSize);
    }

    /** Плавно приблизить value к target, но не больше чем на maxDelta. */
    private static float approach(float value, float target, float maxDelta) {
        if (value < target) return Math.min(value + maxDelta, target);
        return Math.max(value - maxDelta, target);
    }

    public float getX() { return bounds.x; }
    public float getY() { return bounds.y; }
    public float getWidth() { return bounds.width; }
    public float getCenterX() { return bounds.x + bounds.width / 2f; }
    public float getCenterY() { return bounds.y + bounds.height / 2f; }
    public float getVelocityX() { return velocityX; }
    public float getVelocityY() { return velocityY; }
    public boolean isOnGround() { return onGround; }
    public boolean isFacingRight() { return facingRight; }
    public Rectangle getBounds() { return bounds; }

    public void setPosition(float x, float y) {
        bounds.setPosition(x, y);
        velocityX = 0f;
        velocityY = 0f;
    }
}
