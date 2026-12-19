package com.yermek.vikings.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.yermek.vikings.VikingsGame;
import com.yermek.vikings.entities.Arrow;
import com.yermek.vikings.entities.Baleog;
import com.yermek.vikings.entities.Erik;
import com.yermek.vikings.entities.Hero;
import com.yermek.vikings.entities.HeroInput;
import com.yermek.vikings.entities.Olaf;
import com.yermek.vikings.world.GameWorld;
import com.yermek.vikings.world.TiledCollisionMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Экран уровня: загружает карту, передаёт ввод в {@link GameWorld} и рисует всё на экране.
 *
 * <p>libGDX вызывает {@link #render(float)} примерно 60 раз в секунду.
 * Каждый вызов — один кадр игрового цикла: прочитать ввод, обновить мир, нарисовать.
 */
public class GameScreen extends ScreenAdapter {

    /** Размер «виртуального» экрана в пикселях мира. Окно любого размера масштабирует его. */
    private static final float VIEW_WIDTH = 640f;
    private static final float VIEW_HEIGHT = 360f;
    /** Насколько быстро камера догоняет героя (больше — резче). */
    private static final float CAMERA_SPEED = 6f;

    private final VikingsGame game;

    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
    private final ScreenViewport hudViewport = new ScreenViewport();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();

    private final TiledMap map;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final GameWorld world;
    private final float mapWidth;
    private final float mapHeight;

    /** Где появился каждый герой: туда он вернётся, если упадёт в пропасть. */
    private final Map<Hero, Vector2> spawns = new HashMap<>();

    private final Texture erikTexture = new Texture("sprites/erik.png");
    private final Texture baleogTexture = new Texture("sprites/baleog.png");
    private final Texture baleogAttackTexture = new Texture("sprites/baleog_attack.png");
    private final Texture olafTexture = new Texture("sprites/olaf.png");
    private final Texture olafShieldUpTexture = new Texture("sprites/olaf_shield_up.png");
    private final Texture arrowTexture = new Texture("sprites/arrow.png");
    private final Texture markerTexture = new Texture("sprites/marker.png");

    private float time;

    public GameScreen(VikingsGame game) {
        this.game = game;
        map = new TmxMapLoader().load("maps/level1.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map, batch);
        TiledCollisionMap collisionMap = new TiledCollisionMap(map);
        world = new GameWorld(collisionMap);
        mapWidth = collisionMap.getWidthInTiles() * collisionMap.getTileSize();
        mapHeight = collisionMap.getHeightInTiles() * collisionMap.getTileSize();

        // Точки появления героев — объекты в слое "objects" карты.
        Vector2 erikSpawn = spawnPoint("spawn_erik");
        Vector2 baleogSpawn = spawnPoint("spawn_baleog");
        Vector2 olafSpawn = spawnPoint("spawn_olaf");
        spawns.put(world.addHero(new Erik(world, erikSpawn.x, erikSpawn.y)), erikSpawn);
        spawns.put(world.addHero(new Baleog(world, baleogSpawn.x, baleogSpawn.y)), baleogSpawn);
        spawns.put(world.addHero(new Olaf(world, olafSpawn.x, olafSpawn.y)), olafSpawn);

        // Сразу ставим камеру на первого героя, без плавного переезда.
        Hero active = world.getActiveHero();
        camera.position.set(cameraTargetX(active), cameraTargetY(active), 0);
    }

    private Vector2 spawnPoint(String name) {
        MapObject object = map.getLayers().get("objects").getObjects().get(name);
        if (object == null) {
            throw new IllegalStateException("В слое objects нет объекта " + name);
        }
        Rectangle rect = ((RectangleMapObject) object).getRectangle();
        return new Vector2(rect.x, rect.y);
    }

    @Override
    public void render(float delta) {
        time += delta;

        // 1. Ввод
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            game.startLevel(); // начать уровень заново
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            Gdx.app.exit();
            return;
        }
        handleHeroSwitch();
        HeroInput input = readInput();

        // 2. Обновление мира
        world.update(delta, input);
        for (Hero hero : world.getHeroes()) {
            if (hero.getY() < -Hero.HEIGHT * 3) {
                Vector2 spawn = spawns.get(hero);
                hero.setPosition(spawn.x, spawn.y); // упал в пропасть
            }
        }
        updateCamera(delta);

        // 3. Отрисовка
        ScreenUtils.clear(0.42f, 0.66f, 0.88f, 1f); // небо
        viewport.apply();
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        for (Hero hero : world.getHeroes()) {
            if (hero != world.getActiveHero()) drawHero(hero); // неактивные сзади
        }
        drawHero(world.getActiveHero());
        for (Arrow arrow : world.getArrows()) {
            drawArrow(arrow);
        }
        drawActiveMarker();
        batch.end();

        drawHud();
    }

    private void handleHeroSwitch() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || Gdx.input.isKeyJustPressed(Input.Keys.Q)) {
            world.switchToNextHero();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) world.switchToHero(0);
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) world.switchToHero(1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) world.switchToHero(2);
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
        boolean action = Gdx.input.isKeyJustPressed(Input.Keys.F);
        boolean action2 = Gdx.input.isKeyJustPressed(Input.Keys.G);
        return new HeroInput(left, right, jumpPressed, jumpHeld, action, action2);
    }

    // ---------- Камера ----------

    private float cameraTargetX(Hero hero) {
        float halfW = VIEW_WIDTH / 2f;
        return MathUtils.clamp(hero.getCenterX(), halfW, Math.max(halfW, mapWidth - halfW));
    }

    private float cameraTargetY(Hero hero) {
        float halfH = VIEW_HEIGHT / 2f;
        return MathUtils.clamp(hero.getCenterY(), halfH, Math.max(halfH, mapHeight - halfH));
    }

    /**
     * Камера плавно едет к активному герою и не показывает пустоту за краями карты.
     * При переключении героя она сама «перелетает» к новому.
     */
    private void updateCamera(float delta) {
        Hero hero = world.getActiveHero();
        float t = Math.min(1f, CAMERA_SPEED * delta);
        camera.position.x += (cameraTargetX(hero) - camera.position.x) * t;
        camera.position.y += (cameraTargetY(hero) - camera.position.y) * t;
        camera.update();
    }

    // ---------- Отрисовка ----------

    private void drawHero(Hero hero) {
        Texture texture = textureFor(hero);
        // Спрайты нарисованы так, что середина тела героя находится в bodyCenter пикселей
        // от левого края картинки. Ставим её на середину прямоугольника столкновений.
        float bodyCenter = hero instanceof Olaf ? 17f : 14f;
        float w = texture.getWidth();
        float h = texture.getHeight();
        float x = Math.round(hero.getCenterX());
        float y = Math.round(hero.getY());
        // Отрицательная ширина отражает картинку, когда герой смотрит влево.
        if (hero.isFacingRight()) {
            batch.draw(texture, x - bodyCenter, y, w, h);
        } else {
            batch.draw(texture, x + bodyCenter, y, -w, h);
        }
    }

    private Texture textureFor(Hero hero) {
        if (hero instanceof Erik) return erikTexture;
        if (hero instanceof Baleog baleog) return baleog.isSwinging() ? baleogAttackTexture : baleogTexture;
        if (hero instanceof Olaf olaf) return olaf.isShieldUp() ? olafShieldUpTexture : olafTexture;
        throw new IllegalArgumentException("Нет спрайта для " + hero.getName());
    }

    private void drawArrow(Arrow arrow) {
        float w = arrowTexture.getWidth();
        float h = arrowTexture.getHeight();
        float y = arrow.getY() - h / 2f;
        if (arrow.isFlyingRight()) {
            batch.draw(arrowTexture, arrow.getTipX() - w, y, w, h);
        } else {
            batch.draw(arrowTexture, arrow.getTipX() + w, y, -w, h);
        }
    }

    /** Стрелка над активным героем, слегка покачивается. */
    private void drawActiveMarker() {
        Hero hero = world.getActiveHero();
        float bob = MathUtils.sin(time * 6f) * 2f;
        float top = hero.getY() + Hero.HEIGHT + (hero instanceof Olaf o && o.isShieldUp() ? 10f : 6f);
        batch.draw(markerTexture, Math.round(hero.getCenterX() - markerTexture.getWidth() / 2f),
                Math.round(top + 4f + bob));
    }

    private void drawHud() {
        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);
        batch.begin();
        Hero hero = world.getActiveHero();
        float top = hudViewport.getWorldHeight() - 12f;
        font.setColor(Color.WHITE);
        font.draw(batch, hero.getName() + ":   " + hero.getAbilityHint(), 12f, top);
        font.setColor(0.9f, 0.9f, 0.9f, 1f);
        font.draw(batch, "Arrows/WASD move   TAB or 1-3 switch hero   R restart   Esc quit", 12f, top - 22f);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
        hudViewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        map.dispose();
        mapRenderer.dispose();
        batch.dispose();
        font.dispose();
        erikTexture.dispose();
        baleogTexture.dispose();
        baleogAttackTexture.dispose();
        olafTexture.dispose();
        olafShieldUpTexture.dispose();
        arrowTexture.dispose();
        markerTexture.dispose();
    }
}
