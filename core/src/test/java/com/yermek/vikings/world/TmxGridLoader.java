package com.yermek.vikings.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Читает слой {@code ground} из настоящего файла уровня в {@link GridMap},
 * чтобы проверять уровень в тестах без видеокарты.
 * Номера тайлов соответствуют тайлсету {@code assets/maps/tileset.png}.
 */
public final class TmxGridLoader {

    private TmxGridLoader() { }

    public static GridMap load(Path tmx) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(Files.newInputStream(tmx));
        NodeList layers = doc.getElementsByTagName("layer");
        for (int i = 0; i < layers.getLength(); i++) {
            Element layer = (Element) layers.item(i);
            if (!TiledCollisionMap.SOLID_LAYER.equals(layer.getAttribute("name"))) continue;
            int width = Integer.parseInt(layer.getAttribute("width"));
            String[] ids = layer.getElementsByTagName("data").item(0).getTextContent().trim().split("[,\\s]+");
            List<String> rows = new ArrayList<>();
            for (int start = 0; start < ids.length; start += width) {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x < width; x++) {
                    row.append(switch (Integer.parseInt(ids[start + x])) {
                        case 0 -> '.';
                        case 5 -> 'C';
                        case 6 -> 'L';
                        case 7 -> 'l';
                        case 8 -> 'G';
                        default -> '#';
                    });
                }
                rows.add(row.toString());
            }
            return new GridMap(rows.toArray(new String[0]));
        }
        throw new IllegalArgumentException("Нет слоя ground в " + tmx);
    }
}
