package com.yermek.vikings;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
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
        startLevel();
    }

    /** Начать уровень заново: всё (стены, ворота, герои) возвращается как было. */
    public void startLevel() {
        Screen old = getScreen();
        setScreen(new GameScreen(this));
        if (old != null) old.dispose();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
    }
}
