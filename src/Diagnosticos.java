import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Diagnosticos implements BitchitoConstants
{
    private static final String[] NOMBRES = new String[tokenImage.length];
    static
    {
        NOMBRES[EOF] = "EOF";
        for (java.lang.reflect.Field campo : BitchitoConstants.class.getFields())
        {
            if (campo.getType() != int.class) continue;
            try
            {
                int k = campo.getInt(null);
                if (k >= ARENA && k <= IDENTIFICADOR) NOMBRES[k] = campo.getName();
            }
            catch (IllegalAccessException e) { throw new ExceptionInInitializerError(e); }
        }
    }

    private static class Error
    {
        final String tipo, lexema, detalle;
        final int linea, columna;
        Error(String tipo, int linea, int columna, String lexema, String detalle)
        {
            this.tipo = tipo; this.linea = linea; this.columna = columna;
            this.lexema = lexema; this.detalle = detalle;
        }
    }

    private final List<Error> errores = new ArrayList<Error>();
    private int lexicos, sintacticos;

    public void lexico(int linea, int columna, String lexema, String detalle)
    {
        errores.add(new Error("LEXICO", linea, columna, lexema, detalle));
        lexicos++;
    }

    public void sintactico(Token t, String detalle)
    {
        errores.add(new Error("SINTACTICO", t.beginLine, t.beginColumn, imagen(t), detalle));
        sintacticos++;
    }

    public void sintactico(ParseException e, Token t)
    {
        Set<String> alternativas = new LinkedHashSet<String>();
        if (e.expectedTokenSequences != null)
        {
            for (int[] secuencia : e.expectedTokenSequences)
            {
                if (secuencia.length > 0 && secuencia[0] >= 0)
                    alternativas.add(nombre(secuencia[0]));
            }
        }
        String esperado = alternativas.isEmpty() ? "una construccion valida" : String.join(", ", alternativas);
        sintactico(t, "Se esperaba: " + esperado);
    }

    public int lexicos() { return lexicos; }
    public int sintacticos() { return sintacticos; }
    public int total() { return errores.size(); }

    public static String nombre(int k)
    {
        if (k < 0 || k >= NOMBRES.length) return "DESCONOCIDO";
        return NOMBRES[k] == null ? tokenImage[k] : NOMBRES[k];
    }

    public static String imagen(Token t) { return t.kind == EOF ? "<EOF>" : t.image; }

    public static String visible(String s, int max)
    {
        if (s == null) return "";
        s = s.replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    private void ordenar()
    {
        errores.sort(Comparator.comparingInt((Error e) -> e.linea).thenComparingInt(e -> e.columna));
    }

    public void imprimirLog(PrintStream salida)
    {
        ordenar();
        salida.println("\nBITCHITO - LOG DE ERRORES");
        for (Error e : errores)
            salida.printf("Error %s [%d:%d]: %s. Lexema: %s%n",
                          e.tipo, e.linea, e.columna, e.detalle, visible(e.lexema, 120));
        if (errores.isEmpty()) salida.println("Sin errores.");
    }

    public void imprimir(PrintStream salida)
    {
        ordenar();
        salida.println("\nBITCHITO - TABLA DE ERRORES");
        salida.printf("%-4s %-11s %5s %5s %-24s %s%n", "ID", "TIPO", "LINEA", "COL", "LEXEMA", "DESCRIPCION");
        salida.println("--------------------------------------------------------------------------------");
        int id = 1;
        for (Error e : errores)
            salida.printf("%-4d %-11s %5d %5d %-24s %s%n", id++, e.tipo, e.linea, e.columna, visible(e.lexema,24), e.detalle);
        if (errores.isEmpty()) salida.println("Sin errores.");
    }
}
