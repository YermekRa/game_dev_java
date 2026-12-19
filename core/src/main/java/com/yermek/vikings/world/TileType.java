package com.yermek.vikings.world;

/**
 * Виды клеток на карте. В Tiled вид задаётся свойством {@code type} у тайла
 * в тайлсете; тайл без этого свойства в слое {@code ground} считается обычной стеной.
 */
public enum TileType {
    /** Пусто: можно пройти. */
    EMPTY(false, null),
    /** Обычная стена или пол. */
    SOLID(true, null),
    /** Треснувшая стена: Эрик пробивает её тараном. */
    CRACKED(true, "cracked"),
    /** Рычаг: срабатывает от меча или стрелы Балеога и открывает все ворота. */
    LEVER(true, "lever"),
    /** Рычаг после срабатывания. */
    LEVER_ON(true, "lever_on"),
    /** Ворота: исчезают, когда дёрнули рычаг. */
    GATE(true, "gate");

    private final boolean solid;
    private final String tiledName;

    TileType(boolean solid, String tiledName) {
        this.solid = solid;
        this.tiledName = tiledName;
    }

    public boolean isSolid() {
        return solid;
    }

    /** Значение свойства {@code type} в Tiled, или null для обычных клеток. */
    public String getTiledName() {
        return tiledName;
    }

    /** Вид клетки по значению свойства {@code type} из Tiled. */
    public static TileType fromTiledName(String name) {
        if (name != null) {
            for (TileType type : values()) {
                if (name.equals(type.tiledName)) return type;
            }
        }
        return SOLID;
    }
}
