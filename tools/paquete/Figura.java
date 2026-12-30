import dev.two.slender.logic.FigureShape;
import dev.two.slender.logic.FigureShape.Part;
import dev.two.slender.logic.FigureShape.Pose;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Las piezas de Slender en cada postura, en JSON, sacadas de la misma clase que usa el plugin: de aquí salen la figura del
 * móvil (figura.py) y la silueta de la estática (imagenes.py). java -cp clases:joml Figura.java > figura.json
 */
public final class Figura {
    public static void main(String[] args) {
        Map<String, Pose> poses = new TreeMap<>(Map.of(
                "de_pie", new Pose(1, 0, 0, 0, 0), "agachado", new Pose(1, 0, 0, 0, 1), "agarra", new Pose(1, 0, 0, 1, 0),
                "agarra_agachado", new Pose(1, 0, 0, 1, 1), "recogido", new Pose(0.12, 0, 0, 0, 0)));
        StringBuilder out = new StringBuilder("{");
        String sep = "\n";
        for (Map.Entry<String, Pose> e : poses.entrySet()) {
            out.append(sep).append('"').append(e.getKey()).append("\": [");
            List<Part> parts = FigureShape.parts(e.getValue(), 1);
            for (int i = 0; i < parts.size(); i++) {
                Part p = parts.get(i);
                out.append(i == 0 ? "\n" : ",\n").append(String.format(Locale.ROOT,
                        "{\"de\": \"%s\", \"en\": [%.5f, %.5f, %.5f], \"giro\": [%.6f, %.6f, %.6f, %.6f], \"mide\": [%.5f, %.5f, %.5f]}",
                        p.stuff(), p.at().x, p.at().y, p.at().z, p.turn().x, p.turn().y, p.turn().z, p.turn().w,
                        p.size().x, p.size().y, p.size().z));
            }
            out.append("]");
            sep = ",\n";
        }
        System.out.println(out.append("\n}"));
    }
}
