package com.yermek.vikings.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.yermek.vikings.entities.Hero;
import com.yermek.vikings.entities.HeroInput;
import com.yermek.vikings.world.CollisionMap;
import com.yermek.vikings.world.TiledCollisionMap;

/**
 * Экран уровня: загружает карту, обновляет героя и рисует всё на экране.
 *
 * <p>libGDX вызывает {@link #render(float)} примерно 60 раз в секунду.
 * Каждый вызов — один кадр игрового цикла: прочитать ввод, обновить мир, нарисовать.
 */
public class GameScreen extends ScreenAdapter {

    /** Размер «виртуального» экрана в пикселях мира. Окно любого размера масштабирует его. */
    private static final float VIEW_WIDTH = 640f;
    private static final float VIEW_HEIGHT = 360f;

    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
    private final SpriteBatch batch = new SpriteBatch();

    private final TiledMap map;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final CollisionMap collisionMap;
    private final Texture heroTexture;
    private final Hero hero;

    private final float spawnX;
    private final float spawnY;

    public GameScreen() {
        map = new TmxMapLoader().load("maps/level1.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map, batch);
        collisionMap = new TiledCollisionMap(map);
        heroTexture = new Texture("sprites/hero.png");

        // Точку появления героя берём из объекта "spawn" в слое "objects" карты.
        Rectangle spawn = ((RectangleMapObject) map.getLayers().get("objects")
                .getObjects().get("spawn")).getRectangle();
        spawnX = spawn.x;
        spawnY = spawn.y;
        hero = new Hero(collisionMap, spawnX, spawnY);
    }

    @Override
    public void render(float delta) {
        // 1. Ввод
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            hero.setPosition(spawnX, spawnY); // начать заново
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            Gdx.app.exit();
        }
        HeroInput input = readInput();

        // 2. Обновление мира
        hero.update(delta, input);
        if (hero.getY() < -Hero.HEIGHT * 3) {
            hero.setPosition(spawnX, spawnY); // упал в пропасть
        }
        updateCamera();

        // 3. Отрисовка
        ScreenUtils.clear(0.42f, 0.66f, 0.88f, 1f); // небо
        viewport.apply();
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawHero();
        batch.end();
    }

    private HeroInput readInput() {
        boolean left = Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A);
        boolean right = Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D);
        boolean jumpPressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.UP)
                || Gdx.input.isKeyJustPressed(Input.Keys.W);
        boolean jumpHeld = Gdx.input.isKeyPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyPressed(Input.Keys.UP)
                || Gdx.input.isKeyPressed(Input.Keys.W);
        return new HeroInput(left, right, jumpPressed, jumpHeld);
    }

    /** Камера следует за героем, но не показывает пустоту за краями карты. */
    private void updateCamera() {
        MapProperties props = map.getProperties();
        float mapWidth = props.get("width", Integer.class) * collisionMap.getTileSize();
        float mapHeight = props.get("height", Integer.class) * collisionMap.getTileSize();

        float halfW = VIEW_WIDTH / 2f;
        float halfH = VIEW_HEIGHT / 2f;
        camera.position.x = MathUtils.clamp(hero.getCenterX(), halfW, Math.max(halfW, mapWidth - halfW));
        camera.position.y = MathUtils.clamp(hero.getCenterY(), halfH, Math.max(halfH, mapHeight - halfH));
        // Округляем до целых пикселей, чтобы между тайлами не мелькали щели.
        camera.position.x = MathUtils.round(camera.position.x);
        camera.position.y = MathUtils.round(camera.position.y);
        camera.update();
    }

    private void drawHero() {
        // Спрайт шире хитбокса: рисуем его по центру прямоугольника столкновений.
        float w = heroTexture.getWidth();
        float h = heroTexture.getHeight();
        float x = hero.getCenterX() - w / 2f;
        float y = hero.getY();
        // Отрицательная ширина отражает картинку, когда герой смотрит влево.
        if (hero.isFacingRight()) {
            batch.draw(heroTexture, x, y, w, h);
        } else {
            batch.draw(heroTexture, x + w, y, -w, h);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void dispose() {
        map.dispose();
        mapRenderer.dispose();
        heroTexture.dispose();
        batch.dispose();
    }
}
