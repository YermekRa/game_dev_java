package com.yermek.vikings.world;

/**
 * Карта для тестов, нарисованная строками. Верхняя строка — верх карты, клетка 32 px.
 * <pre>
 * '.' пусто    '#' стена    'C' треснувшая стена
 * 'L' рычаг    'l' рычаг сработал    'G' ворота
 * </pre>
 */
public class GridMap implements CollisionMap {

    private final char[][] cells; // cells[y][x], y = 0 — низ карты

    public GridMap(String... rows) {
        cells = new char[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            cells[rows.length - 1 - i] = rows[i].toCharArray();
        }
    }

    @Override public float getTileSize() { return 32f; }
    @Override public int getWidthInTiles() { return cells[0].length; }
    @Override public int getHeightInTiles() { return cells.length; }

    @Override
    public TileType getTile(int x, int y) {
        if (x < 0 || x >= getWidthInTiles()) return TileType.SOLID;
        if (y < 0 || y >= getHeightInTiles()) return TileType.EMPTY;
        return switch (cells[y][x]) {
            case '#' -> TileType.SOLID;
            case 'C' -> TileType.CRACKED;
            case 'L' -> TileType.LEVER;
            case 'l' -> TileType.LEVER_ON;
            case 'G' -> TileType.GATE;
            default -> TileType.EMPTY;
        };
    }

    @Override
    public void setTile(int x, int y, TileType type) {
        cells[y][x] = switch (type) {
            case EMPTY -> '.';
            case SOLID -> '#';
            case CRACKED -> 'C';
            case LEVER -> 'L';
            case LEVER_ON -> 'l';
            case GATE -> 'G';
        };
    }
}
