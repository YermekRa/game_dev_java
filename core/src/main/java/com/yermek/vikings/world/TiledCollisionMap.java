package com.yermek.vikings.world;

import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;

/**
 * Карта столкновений, построенная по слою карты из редактора Tiled.
 *
 * <p>Твёрдой считается любая непустая клетка в слое с именем {@link #SOLID_LAYER}.
 * Остальные слои (например, фон) только рисуются и не мешают движению.
 */
public class TiledCollisionMap implements CollisionMap {

    /** Имя слоя в Tiled, клетки которого считаются стенами и полом. */
    public static final String SOLID_LAYER = "ground";

    private final TiledMapTileLayer layer;

    public TiledCollisionMap(TiledMap map) {
        this.layer = (TiledMapTileLayer) map.getLayers().get(SOLID_LAYER);
        if (layer == null) {
            throw new IllegalArgumentException("В карте нет слоя \"" + SOLID_LAYER + "\"");
        }
    }

    @Override
    public float getTileSize() {
        return layer.getTileWidth();
    }

    @Override
    public int getWidthInTiles() {
        return layer.getWidth();
    }

    @Override
    public int getHeightInTiles() {
        return layer.getHeight();
    }

    @Override
    public boolean isSolid(int tileX, int tileY) {
        if (tileX < 0 || tileX >= layer.getWidth()) {
            return true; // за левым и правым краем карты стена
        }
        if (tileY < 0 || tileY >= layer.getHeight()) {
            return false; // снизу пропасть, сверху небо
        }
        return layer.getCell(tileX, tileY) != null;
    }
}
