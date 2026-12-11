import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public class Pruebas
{
    private static final Path RESULTADOS = Paths.get("resultados_pruebas");
    private static int total, correctos;

    private static class Resultado
    {
        int codigo;
        String salida, error, arbol;
        boolean tiempo;
        boolean contiene(String texto) { return (salida + error).contains(texto); }
        boolean resumen(int lex, int sin)
        {
            return contiene("Errores lexicos: " + lex + "\n") && contiene("Errores sintacticos: " + sin + "\n") &&
                   contiene("Total de errores: " + (lex + sin) + "\n");
        }
        boolean eof() { return contiene("EOF lexico: SI") && contiene("EOF sintactico: SI"); }
        boolean errorEn(String tipo, int linea, int columna)
        {
            String patron = "(?m)^\\d+\\s+" + tipo + "\\s+" + linea + "\\s+" + columna + "\\s+";
            return java.util.regex.Pattern.compile(patron).matcher(salida + error).find();
        }
    }

    private static Resultado ejecutar(Path fuente, String nombre, String... opciones) throws IOException, InterruptedException
    {
        Path arbol = RESULTADOS.resolve(nombre + ".arbol.txt");
        Path salida = RESULTADOS.resolve(nombre + ".stdout.txt");
        Path error = RESULTADOS.resolve(nombre + ".stderr.txt");
        Files.deleteIfExists(arbol);
        List<String> comando = new ArrayList<String>();
        Collections.addAll(comando, Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                           "-cp", System.getProperty("java.class.path"), "Bitchito", fuente.toString(), arbol.toString());
        Collections.addAll(comando, opciones);
        Process proceso = new ProcessBuilder(comando).redirectOutput(salida.toFile()).redirectError(error.toFile()).start();
        Resultado r = new Resultado();
        r.tiempo = proceso.waitFor(10, TimeUnit.SECONDS);
        if (!r.tiempo) { proceso.destroyForcibly(); proceso.waitFor(); }
        r.codigo = proceso.exitValue();
        r.salida = Files.readString(salida, StandardCharsets.UTF_8).replace("\r\n", "\n");
        r.error = Files.readString(error, StandardCharsets.UTF_8).replace("\r\n", "\n");
        r.arbol = Files.exists(arbol) ? Files.readString(arbol, StandardCharsets.UTF_8) : null;
        return r;
    }

    private static boolean valido(Resultado r)
    {
        return r.tiempo && r.codigo == 0 && r.error.isEmpty() && r.eof() && r.resumen(0, 0) &&
               r.contiene("Resultado: PROGRAMA VALIDO") && r.arbol != null && r.arbol.startsWith("Programa") && r.arbol.trim().endsWith("<EOF>");
    }

    private static boolean invalido(Resultado r, int codigo)
    {
        return r.tiempo && r.codigo == codigo && r.eof() && r.arbol == null &&
               r.contiene("TABLA DE ERRORES") && r.contiene("Resultado: PROGRAMA INVALIDO") &&
               !r.contiene("Exception in thread") && !r.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO");
    }

    private static void registrar(String nombre, boolean ok)
    {
        total++;
        if (ok) correctos++;
        System.out.println((ok ? "OK    " : "FALLO ") + nombre);
    }

    private static void originales() throws IOException, InterruptedException
    {
        String[] grupos = {"validos", "lexicos", "sintacticos"};
        for (int grupo = 0; grupo < grupos.length; grupo++)
        {
            List<Path> archivos = new ArrayList<Path>();
            try (Stream<Path> lista = Files.list(Paths.get("pruebas", grupos[grupo])))
            {
                lista.filter(p -> p.toString().endsWith(".bto")).forEach(archivos::add);
            }
            Collections.sort(archivos);
            for (Path archivo : archivos)
            {
                String nombre = grupos[grupo] + "_" + archivo.getFileName().toString().replace(".bto", "");
                Resultado r = ejecutar(archivo, nombre, "--tokens");
                boolean ok = r.contiene("TABLA DE TOKENS") && r.contiene("<EOF>");
                if (grupo == 0)
                {
                    ok &= valido(r);
                    if (ok && nombre.equals("validos_01_arena"))
                        ok = r.arbol.contains("DeclararArena") && r.arbol.contains("Mundo") && r.arbol.contains("[1:7]");
                    if (ok && nombre.equals("validos_04_expresiones"))
                        ok = r.arbol.contains("Aditiva") && r.arbol.contains("Multiplicativa") && r.arbol.contains("Unaria");
                }
                else ok &= invalido(r, grupo) && r.contiene(grupo == 1 ? "LEXICO" : "SINTACTICO");
                registrar(nombre, ok);
            }
        }
        Resultado r = ejecutar(Paths.get("pruebas", "no_existe.bto"), "archivo_inexistente");
        registrar("archivo_inexistente", r.tiempo && r.codigo == 3 && r.arbol == null && r.error.contains("Error de archivo:"));
    }

    private static void recuperacion() throws IOException, InterruptedException
    {
        // Nombre, lexicos esperados, sintacticos esperados y lexema valido posterior.
        String[][] casos = {
            {"01_varios_sintacticos", "0", "3", "flush"},
            {"02_varios_lexicos", "3", "0", "flush"},
            {"03_mixto", "2", "2", "flush"},
            {"04_bloques_anidados", "0", "4", "Final"},
            {"05_switch", "0", "2", "Final"},
            {"06_cadenas", "2", "1", "Final"},
            {"07_comentario_eof", "2", "1", "Mundo"},
            {"08_misma_linea", "0", "2", "Final"},
            {"09_default_duplicado", "0", "2", "Final"},
            {"10_errores_consecutivos", "3", "3", "Final"},
            {"11_posiciones_crlf", "1", "1", "flush"},
            {"12_error_en_eof", "1", "0", "Mundo"}
        };
        for (String[] caso : casos)
        {
            int lex = Integer.parseInt(caso[1]), sin = Integer.parseInt(caso[2]);
            String nombre = "recuperacion_" + caso[0];
            Resultado r = ejecutar(Paths.get("pruebas", "recuperacion", caso[0] + ".bto"), nombre, "--todo");
            boolean ok = invalido(r, lex > 0 ? 1 : 2) && r.resumen(lex, sin) && r.salida.contains(caso[3]) && r.salida.contains("TABLA DE TOKENS");
            if (caso[0].equals("03_mixto"))
                ok &= r.errorEn("LEXICO", 1, 7) && r.errorEn("SINTACTICO", 2, 7) &&
                      r.errorEn("SINTACTICO", 3, 9) && r.errorEn("LEXICO", 4, 11);
            if (caso[0].equals("11_posiciones_crlf"))
                ok &= r.errorEn("LEXICO", 2, 8) && r.errorEn("SINTACTICO", 3, 10);
            if (caso[0].equals("12_error_en_eof")) ok &= r.errorEn("LEXICO", 2, 1);
            registrar(nombre, ok);
        }
    }

    private static void opciones() throws IOException, InterruptedException
    {
        Path f = Paths.get("pruebas", "validos", "01_arena.bto");
        Resultado normal = ejecutar(f, "opcion_normal");
        registrar("opcion_normal", valido(normal) && !normal.contiene("TABLA DE TOKENS") && !normal.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO"));
        Resultado tokens = ejecutar(f, "opcion_tokens", "--tokens");
        registrar("opcion_tokens", valido(tokens) && tokens.contiene("TABLA DE TOKENS") && !tokens.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO"));
        Resultado arbol = ejecutar(f, "opcion_arbol", "--arbol");
        registrar("opcion_arbol", valido(arbol) && arbol.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO") && !arbol.contiene("TABLA DE TOKENS"));
        Resultado todo = ejecutar(f, "opcion_todo", "--todo");
        registrar("opcion_todo", valido(todo) && todo.contiene("TABLA DE TOKENS") && todo.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO"));
        Resultado invalido = ejecutar(Paths.get("pruebas", "recuperacion", "03_mixto.bto"), "opcion_error_normal");
        registrar("opcion_error_normal", invalido(invalido, 1) && invalido.resumen(2, 2) && !invalido.contiene("TABLA DE TOKENS"));
        Path mixto = Paths.get("pruebas", "recuperacion", "03_mixto.bto");
        Resultado log = ejecutar(mixto, "opcion_log", "--log");
        String[] posiciones = {"Error LEXICO [1:7]", "Error SINTACTICO [2:7]",
                               "Error SINTACTICO [3:9]", "Error LEXICO [4:11]"};
        int anterior = -1;
        boolean orden = true;
        for (String posicion : posiciones)
        {
            int actual = log.error.indexOf(posicion);
            orden &= actual > anterior;
            anterior = actual;
        }
        registrar("opcion_log", log.tiempo && log.codigo == 1 && log.eof() && log.arbol == null &&
                  log.resumen(2, 2) && orden && log.error.lines().filter(l -> l.startsWith("Error ")).count() == 4 &&
                  log.error.contains("LOG DE ERRORES") && !log.contiene("TABLA DE ERRORES") &&
                  log.contiene("Resultado: PROGRAMA INVALIDO") && !log.contiene("Exception in thread"));
        Resultado logValido = ejecutar(f, "opcion_log_valido", "--log");
        registrar("opcion_log_valido", valido(logValido) && logValido.contiene("LOG DE ERRORES") &&
                  logValido.contiene("Sin errores.") && !logValido.contiene("TABLA DE ERRORES") &&
                  logValido.arbol.equals(normal.arbol));
        Resultado logTodo = ejecutar(mixto, "opcion_log_todo", "--todo", "--log");
        registrar("opcion_log_todo", logTodo.tiempo && logTodo.codigo == 1 && logTodo.eof() &&
                  logTodo.arbol == null && logTodo.resumen(2, 2) && logTodo.error.equals(log.error) &&
                  logTodo.salida.contains("TABLA DE TOKENS") && !logTodo.contiene("TABLA DE ERRORES") &&
                  !logTodo.contiene("BITCHITO - ARBOL SINTACTICO CONCRETO"));

    }

    public static void main(String args[]) throws IOException, InterruptedException
    {
        Files.createDirectories(RESULTADOS);
        originales();
        recuperacion();
        opciones();
        System.out.println("\nResultado: " + correctos + "/" + total);
        System.out.println("Evidencias: " + RESULTADOS.toAbsolutePath());
        if (correctos != total) System.exit(1);
    }
}
