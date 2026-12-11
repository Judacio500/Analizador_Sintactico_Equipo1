import java.io.IOException;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main
{
    public static void main(String args[])
    {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
        int codigo = analizar(args);
        if (codigo != 0) System.exit(codigo);
    }

    private static void uso(PrintStream out)
    {
        out.println("Uso: java -cp build Bitchito <archivo.bto> [arbol.txt] [--tokens] [--arbol] [--todo] [--log]");
        out.println("--tokens: tabla de tokens | --arbol: CST valido en consola | --todo: ambas opciones");
        out.println("--log: errores individuales en lugar de tabla (compatible con --tokens, --arbol y --todo).");
        out.println("Los diagnosticos y el resumen aparecen siempre.");
    }

    private static int analizar(String args[])
    {
        if (args.length == 1 && args[0].equals("--ayuda")) { uso(System.out); return 0; }
        if (args.length < 1 || args[0].startsWith("--")) { uso(System.err); return 64; }
        boolean tokens = false, arbol = false, log = false, destinoFijado = false;
        String nombreDestino = "arbol.txt";
        for (int i = 1; i < args.length; i++)
        {
            switch (args[i])
            {
                case "--tokens": tokens = true; break;
                case "--arbol": arbol = true; break;
                case "--todo": tokens = arbol = true; break;
                case "--log": log = true; break;
                default:
                    if (args[i].startsWith("-") || destinoFijado) { uso(System.err); return 64; }
                    nombreDestino = args[i]; destinoFijado = true;
            }
        }
        try
        {
            Path fuente = Paths.get(args[0]).toAbsolutePath().normalize();
            Path destino = Paths.get(nombreDestino).toAbsolutePath().normalize();
            if (fuente.equals(destino) || (Files.exists(destino) && Files.isSameFile(fuente, destino)))
                throw new IOException("El archivo del arbol no puede ser el archivo fuente.");
            String codigo = StandardCharsets.UTF_8.newDecoder()
                            .decode(ByteBuffer.wrap(Files.readAllBytes(fuente))).toString();
            Diagnosticos d = new Diagnosticos();
            Lexico lexico = new Lexico(codigo, d);
            Bitchito parser = new Bitchito(lexico);
            parser.usarDiagnosticos(d);
            Nodo raiz = null;
            boolean llegoEOF = false;
            try
            {
                raiz = parser.Programa();
                llegoEOF = true;
            }
            catch (ParseException e)
            {
                d.sintactico(e, parser.getToken(1));
                // Defensa exterior: no confundir un drenado lexico con recuperacion sintactica.
                while (parser.getToken(1).kind != BitchitoConstants.EOF) parser.getNextToken();
            }
            System.out.println("BITCHITO - Analizador lexico y sintactico");
            System.out.println("Archivo: " + args[0]);
            if (tokens) lexico.imprimir(System.out);
            PrintStream salida = d.total() == 0 ? System.out : System.err;
            if (log) d.imprimirLog(salida);
            else d.imprimir(salida);
            salida.println("\nRESUMEN DEL ANALISIS");
            salida.println("Tokens validos: " + lexico.cantidad());
            salida.println("Errores lexicos: " + d.lexicos());
            salida.println("Errores sintacticos: " + d.sintacticos());
            salida.println("Total de errores: " + d.total());
            salida.println("EOF lexico: " + (lexico.fin() ? "SI" : "NO"));
            salida.println("EOF sintactico: " + (llegoEOF ? "SI" : "NO"));
            if (d.total() != 0 || raiz == null)
            {
                salida.println("Resultado: PROGRAMA INVALIDO");
                salida.println("No se genero un arbol valido; un archivo anterior no se modifica.");
                return d.lexicos() > 0 ? 1 : 2;
            }
            TreePrinter.guardar(raiz, destino);
            salida.println("Resultado: PROGRAMA VALIDO");
            salida.println("Arbol guardado en: " + destino);
            if (arbol)
            {
                System.out.println("\nBITCHITO - ARBOL SINTACTICO CONCRETO");
                System.out.print(Files.readString(destino, StandardCharsets.UTF_8));
            }
            return 0;
        }
        catch (IOException | InvalidPathException e)
        {
            System.err.println("Error de archivo: " + e.getMessage());
            return 3;
        }
    }
}
