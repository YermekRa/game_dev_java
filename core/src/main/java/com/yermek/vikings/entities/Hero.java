package com.yermek.vikings.entities;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.yermek.vikings.world.CollisionMap;

/**
 * Герой-платформер: бег, прыжок, гравитация и столкновения с клетками карты.
 *
 * <p>Как это работает за один кадр ({@link #update}):
 * <ol>
 *   <li>По нажатым клавишам меняем скорость (разгон, торможение, прыжок).</li>
 *   <li>Добавляем гравитацию к вертикальной скорости.</li>
 *   <li>Двигаем героя сначала по X и выталкиваем из стен,
 *       затем по Y и выталкиваем из пола и потолка.
 *       Раздельное движение по осям — самый простой надёжный способ
 *       не застревать в углах.</li>
 * </ol>
 *
 * <p>Позиция героя — левый нижний угол его прямоугольника, в пикселях мира.
 * В шаге 2 этот класс станет общим предком для трёх героев.
 */
public class Hero {

    // Размер героя в пикселях (клетка 32×32, герой чуть уже клетки и выше её).
    public static final float WIDTH = 22f;
    public static final float HEIGHT = 40f;

    // Параметры «ощущения» управления. Их удобно подбирать, играя.
    static final float RUN_SPEED = 170f;        // макс. скорость бега, пикс/с
    static final float RUN_ACCEL = 1400f;       // разгон на земле, пикс/с²
    static final float AIR_ACCEL = 900f;        // разгон в воздухе (управление слабее)
    static final float FRICTION = 1800f;        // торможение, когда клавиши отпущены
    static final float GRAVITY = 1500f;         // ускорение свободного падения, пикс/с²
    static final float JUMP_SPEED = 520f;       // начальная скорость прыжка (≈ 2.8 клетки)
    static final float MAX_FALL_SPEED = 700f;   // ограничение скорости падения
    static final float JUMP_CUT = 0.45f;        // потолок скорости взлёта, если прыжок отпущен рано
    static final float COYOTE_TIME = 0.08f;     // можно прыгнуть чуть позже, чем сошёл с края
    static final float JUMP_BUFFER = 0.10f;     // нажатие чуть раньше приземления тоже засчитывается

    /** Маленький зазор, чтобы край героя, лежащий ровно на границе клетки, не задевал соседнюю. */
    private static final float EPS = 0.001f;

    private final CollisionMap map;
    private final Rectangle bounds = new Rectangle(0, 0, WIDTH, HEIGHT);

    private float velocityX;
    private float velocityY;
    private boolean onGround;
    private boolean facingRight = true;

    private float timeSinceGrounded = Float.MAX_VALUE;
    private float timeSinceJumpPressed = Float.MAX_VALUE;

    public Hero(CollisionMap map, float x, float y) {
        this.map = map;
        bounds.setPosition(x, y);
    }

    /**
     * Обновить героя на {@code delta} секунд.
     * Большие паузы (например, при перетаскивании окна) режем на шаги,
     * чтобы герой не «пролетал» сквозь тонкие стены.
     */
    public void update(float delta, HeroInput input) {
        final float maxStep = 1f / 60f;
        boolean jumpPressed = input.jumpPressed();
        while (delta > 0f) {
            float step = Math.min(delta, maxStep);
            step(step, input, jumpPressed);
            jumpPressed = false; // нажатие засчитываем один раз
            delta -= step;
        }
    }

    private void step(float dt, HeroInput input, boolean jumpPressed) {
        // --- 1. Горизонтальная скорость ---
        int direction = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        if (direction != 0) {
            facingRight = direction > 0;
            float accel = onGround ? RUN_ACCEL : AIR_ACCEL;
            velocityX = approach(velocityX, direction * RUN_SPEED, accel * dt);
        } else {
            float decel = onGround ? FRICTION : AIR_ACCEL * 0.5f;
            velocityX = approach(velocityX, 0f, decel * dt);
        }

        // --- 2. Прыжок ---
        timeSinceGrounded = onGround ? 0f : timeSinceGrounded + dt;
        timeSinceJumpPressed = jumpPressed ? 0f : timeSinceJumpPressed + dt;

        boolean canJump = timeSinceGrounded <= COYOTE_TIME;
        boolean wantsJump = timeSinceJumpPressed <= JUMP_BUFFER;
        if (canJump && wantsJump) {
            velocityY = JUMP_SPEED;
            onGround = false;
            timeSinceGrounded = Float.MAX_VALUE;
            timeSinceJumpPressed = Float.MAX_VALUE;
        }
        // Отпустил прыжок, пока летит вверх: прыжок получается ниже.
        if (!input.jumpHeld()) {
            velocityY = Math.min(velocityY, JUMP_SPEED * JUMP_CUT);
        }

        // --- 3. Гравитация ---
        velocityY = Math.max(velocityY - GRAVITY * dt, -MAX_FALL_SPEED);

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

        if (dx > 0f) {
            int col = tile(bounds.x + bounds.width - EPS, ts);
            if (anySolidInColumn(col, bottomRow, topRow)) {
                bounds.x = col * ts - bounds.width; // прижали к левой грани стены
                velocityX = 0f;
            }
        } else {
            int col = tile(bounds.x, ts);
            if (anySolidInColumn(col, bottomRow, topRow)) {
                bounds.x = (col + 1) * ts; // прижали к правой грани стены
                velocityX = 0f;
            }
        }
    }

    private void moveY(float dy) {
        if (dy == 0f) return;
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
        } else {
            int row = tile(bounds.y, ts);
            if (anySolidInRow(row, leftCol, rightCol)) {
                bounds.y = (row + 1) * ts; // встал на пол
                velocityY = 0f;
                onGround = true;
            }
        }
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
    private static int tile(float coord, float tileSize) {
        return MathUtils.floor(coord / tileSize);
    }

    /** Плавно приблизить value к target, но не больше чем на maxDelta. */
    private static float approach(float value, float target, float maxDelta) {
        if (value < target) return Math.min(value + maxDelta, target);
        return Math.max(value - maxDelta, target);
    }

    public float getX() { return bounds.x; }
    public float getY() { return bounds.y; }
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
