package com.yermek.vikings.entities;

/**
 * Что игрок нажал в этом кадре.
 *
 * <p>Герой получает команды через этот объект, а не читает клавиатуру сам.
 * Так логику героя легко проверять в тестах и позже управлять им
 * чем угодно: клавиатурой, геймпадом или скриптом.
 *
 * @param left           зажата клавиша «влево»
 * @param right          зажата клавиша «вправо»
 * @param jumpPressed    клавишу прыжка нажали именно в этом кадре
 * @param jumpHeld       клавиша прыжка удерживается
 * @param actionPressed  нажата первая способность (F)
 * @param action2Pressed нажата вторая способность (G)
 */
public record HeroInput(boolean left, boolean right, boolean jumpPressed, boolean jumpHeld,
                        boolean actionPressed, boolean action2Pressed) {

    public static final HeroInput NONE = new HeroInput(false, false, false, false, false, false);

    /** Только движение и прыжок, без способностей. */
    public HeroInput(boolean left, boolean right, boolean jumpPressed, boolean jumpHeld) {
        this(left, right, jumpPressed, jumpHeld, false, false);
    }
}
