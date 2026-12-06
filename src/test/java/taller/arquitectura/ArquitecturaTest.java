package taller.arquitectura;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Verifica las reglas de dependencia MVVM: View -> ViewModel -> Model. */
class ArquitecturaTest {
    private static final Path FUENTES = Path.of("src", "main", "java", "taller");

    private static List<String> importsInvalidos(String paquete, List<String> prohibidos) throws IOException {
        try (Stream<Path> archivos = Files.walk(FUENTES.resolve(paquete))) {
            return archivos.filter(p -> p.toString().endsWith(".java"))
                    .flatMap(p -> {
                        try {
                            return Files.readAllLines(p).stream()
                                    .filter(l -> l.startsWith("import "))
                                    .filter(l -> prohibidos.stream().anyMatch(l::contains))
                                    .map(l -> p.getFileName() + ": " + l);
                        } catch (IOException e) {
                            throw new IllegalStateException(e);
                        }
                    }).toList();
        }
    }

    @Test
    void elModeloNoConoceJavaFxNiFxgl() throws IOException {
        List<String> malos = importsInvalidos("model", List.of("javafx", "com.almasb"));
        assertTrue(malos.isEmpty(), "el modelo importa la interfaz: " + malos);
    }

    @Test
    void elViewModelNoImportaFxglNiNodosGraficos() throws IOException {
        List<String> malos = importsInvalidos("viewmodel", List.of("com.almasb", "javafx.scene", "javafx.application", "taller.view"));
        assertTrue(malos.isEmpty(), "el ViewModel importa la vista: " + malos);
    }

    @Test
    void elModeloNoDependeDelViewModelNiDeLaVista() throws IOException {
        List<String> malos = importsInvalidos("model", List.of("taller.viewmodel", "taller.view"));
        assertTrue(malos.isEmpty(), malos.toString());
    }
}
