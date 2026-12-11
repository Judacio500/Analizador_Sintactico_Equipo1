import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class TreePrinter
{
    public static void guardar(Nodo raiz, Path destino) throws IOException
    {
        try (BufferedWriter salida = Files.newBufferedWriter(destino, StandardCharsets.UTF_8))
        {
            salida.write(raiz.etiqueta());
            salida.newLine();
            escribirHijos(raiz, "", salida);
        }
    }

    private static void escribirHijos(Nodo nodo, String prefijo, BufferedWriter salida) throws IOException
    {
        List<Nodo> hijos = nodo.hijos();
        for (int i = 0; i < hijos.size(); i++)
        {
            Nodo hijo = hijos.get(i);
            boolean ultimo = i == hijos.size() - 1;
            salida.write(prefijo + (ultimo ? "`-- " : "|-- ") + hijo.etiqueta());
            salida.newLine();
            escribirHijos(hijo, prefijo + (ultimo ? "    " : "|   "), salida);
        }
    }
}
