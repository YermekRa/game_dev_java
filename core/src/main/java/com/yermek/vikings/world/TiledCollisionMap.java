package com.yermek.vikings.world;

import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import java.util.EnumMap;
import java.util.Map;

/**
 * Карта клеток, построенная по слою карты из редактора Tiled.
 *
 * <p>Клетки берутся из слоя с именем {@link #SOLID_LAYER}. Вид клетки определяется
 * свойством {@code type} у тайла (см. {@link TileType}). Когда игра меняет клетку,
 * меняется и сам слой, поэтому на экране сразу видно, что стена пробита
 * или ворота открылись.
 */
public class TiledCollisionMap implements CollisionMap {

    /** Имя слоя в Tiled, клетки которого считаются стенами и полом. */
    public static final String SOLID_LAYER = "ground";

    private final TiledMapTileLayer layer;
    /** Какой тайл из тайлсета рисовать для каждого особого вида клетки. */
    private final Map<TileType, TiledMapTile> tilesByType = new EnumMap<>(TileType.class);

    public TiledCollisionMap(TiledMap map) {
        this.layer = (TiledMapTileLayer) map.getLayers().get(SOLID_LAYER);
        if (layer == null) {
            throw new IllegalArgumentException("В карте нет слоя \"" + SOLID_LAYER + "\"");
        }
        for (TiledMapTileSet tileSet : map.getTileSets()) {
            for (TiledMapTile tile : tileSet) {
                TileType type = typeOf(tile);
                if (type.getTiledName() != null) {
                    tilesByType.putIfAbsent(type, tile);
                }
            }
        }
    }

    private static TileType typeOf(TiledMapTile tile) {
        return TileType.fromTiledName(tile.getProperties().get("type", String.class));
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
    public TileType getTile(int tileX, int tileY) {
        if (tileX < 0 || tileX >= layer.getWidth()) {
            return TileType.SOLID; // за левым и правым краем карты стена
        }
        if (tileY < 0 || tileY >= layer.getHeight()) {
            return TileType.EMPTY; // снизу пропасть, сверху небо
        }
        TiledMapTileLayer.Cell cell = layer.getCell(tileX, tileY);
        return cell == null ? TileType.EMPTY : typeOf(cell.getTile());
    }

    @Override
    public void setTile(int tileX, int tileY, TileType type) {
        if (tileX < 0 || tileX >= layer.getWidth() || tileY < 0 || tileY >= layer.getHeight()) {
            return;
        }
        if (type == TileType.EMPTY) {
            layer.setCell(tileX, tileY, null);
            return;
        }
        TiledMapTile tile = tilesByType.get(type);
        if (tile == null) {
            throw new IllegalStateException("В тайлсете нет тайла с type=" + type.getTiledName());
        }
        TiledMapTileLayer.Cell cell = layer.getCell(tileX, tileY);
        if (cell == null) {
            cell = new TiledMapTileLayer.Cell();
            layer.setCell(tileX, tileY, cell);
        }
        cell.setTile(tile);
    }
}
