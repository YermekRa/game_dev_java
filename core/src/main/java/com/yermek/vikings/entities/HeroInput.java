package com.yermek.vikings.entities;

/**
 * Что игрок нажал в этом кадре.
 *
 * <p>Герой получает команды через этот объект, а не читает клавиатуру сам.
 * Так логику героя легко проверять в тестах и позже управлять им
 * чем угодно: клавиатурой, геймпадом или скриптом.
 *
 * @param left        зажата клавиша «влево»
 * @param right       зажата клавиша «вправо»
 * @param jumpPressed клавишу прыжка нажали именно в этом кадре
 * @param jumpHeld    клавиша прыжка удерживается
 */
public record HeroInput(boolean left, boolean right, boolean jumpPressed, boolean jumpHeld) {

    public static final HeroInput NONE = new HeroInput(false, false, false, false);
}
