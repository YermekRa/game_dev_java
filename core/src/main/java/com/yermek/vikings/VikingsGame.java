package com.yermek.vikings;

import com.badlogic.gdx.Game;
import com.yermek.vikings.screens.GameScreen;

/**
 * Точка входа в игру, общая для всех платформ.
 *
 * <p>{@link Game} умеет переключать экраны (меню, уровень, экран победы).
 * Пока экран один: сам уровень.
 */
public class VikingsGame extends Game {

    @Override
    public void create() {
        setScreen(new GameScreen());
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
    }
}
