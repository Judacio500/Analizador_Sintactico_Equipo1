import java.io.IOException;
import java.io.StringReader;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/* Usa el automata original de JavaCC. Solo interviene si este lanza TokenMgrError. */
public class Lexico extends BitchitoTokenManager implements BitchitoConstants
{
    private static class Flujo extends SimpleCharStream
    {
        int cursor, inicio;
        Flujo(String codigo, int offset)
        {
            super(lector(codigo, offset));
            cursor = inicio = offset;
            setTabSize(1);
        }
        private static StringReader lector(String codigo, int offset)
        {
            StringReader r = new StringReader(codigo);
            try { r.skip(offset); }
            catch (IOException e) { throw new IllegalStateException(e); }
            return r;
        }
        @Override public char BeginToken() throws IOException
        {
            inicio = cursor;
            return super.BeginToken();
        }
        @Override public char readChar() throws IOException
        {
            char c = super.readChar();
            cursor++;
            return c;
        }
        @Override public void backup(int n)
        {
            super.backup(n);
            cursor -= n;
        }
    }

    private final String codigo;
    private final int[] lineas, columnas;
    private final Diagnosticos diagnosticos;
    private final List<Token> reconocidos = new ArrayList<Token>();
    private Flujo flujo;
    private boolean fin;

    public Lexico(String codigo, Diagnosticos diagnosticos)
    {
        super(new Flujo(codigo, 0));
        this.codigo = codigo;
        this.diagnosticos = diagnosticos;
        flujo = (Flujo) input_stream;
        lineas = new int[codigo.length() + 1];
        columnas = new int[codigo.length() + 1];
        int linea = 1, columna = 1;
        for (int i = 0; i < codigo.length(); i++)
        {
            char c = codigo.charAt(i);
            lineas[i] = linea; columnas[i] = columna;
            if (c == '\r')
            {
                if (i + 1 < codigo.length() && codigo.charAt(i + 1) == '\n') columna++;
                else { linea++; columna = 1; }
            }
            else if (c == '\n') { linea++; columna = 1; }
            else columna++;
        }
        lineas[codigo.length()] = linea; columnas[codigo.length()] = columna;
    }

    private void ubicar(Token t, int inicio, int ultimo)
    {
        t.beginLine = lineas[inicio]; t.beginColumn = columnas[inicio];
        t.endLine = lineas[ultimo]; t.endColumn = columnas[ultimo];
    }

    private void reiniciar(int offset)
    {
        flujo = new Flujo(codigo, offset);
        ReInit(flujo); // Restablece el estado DEFAULT y el automata.
    }

    private Token eof()
    {
        Token t = Token.newToken(EOF, "");
        ubicar(t, codigo.length(), codigo.length());
        if (!fin) reconocidos.add(t);
        fin = true;
        return t;
    }

    @Override public Token getNextToken()
    {
        if (fin) return eof();
        while (true)
        {
            try
            {
                Token t = super.getNextToken();
                if (t.kind == EOF) return eof();
                int inicio = flujo.inicio;
                int ultimo = Math.max(inicio, flujo.cursor - 1);
                ubicar(t, inicio, ultimo);
                reconocidos.add(t);
                return t;
            }
            catch (TokenMgrError e)
            {
                int inicio = Math.max(0, Math.min(flujo.inicio, codigo.length()));
                if (inicio == codigo.length())
                {
                    diagnosticos.lexico(lineas[inicio], columnas[inicio], "<EOF>", e.getMessage());
                    return eof();
                }
                int siguiente;
                if (codigo.startsWith("/*", inicio))
                {
                    diagnosticos.lexico(lineas[inicio], columnas[inicio], "/*", "Comentario sin cierre */");
                    return eof(); // El comentario llega a EOF: no existe otro punto seguro.
                }
                if (codigo.charAt(inicio) == '"')
                {
                    siguiente = inicio + 1;
                    boolean cerrado = false;
                    while (siguiente < codigo.length())
                    {
                        char c = codigo.charAt(siguiente);
                        if (c == '\r' || c == '\n') break;
                        siguiente++;
                        if (c == '"') { cerrado = true; break; }
                        if (c == '\\' && siguiente < codigo.length() && codigo.charAt(siguiente) != '\r' && codigo.charAt(siguiente) != '\n') siguiente++;
                    }
                    String fragmento = codigo.substring(inicio, siguiente);
                    diagnosticos.lexico(lineas[inicio], columnas[inicio], fragmento,
                        cerrado ? "Cadena con escape no permitido" : "Cadena sin comillas de cierre");
                    reiniciar(siguiente);
                    // Marcador local para recuperar la estructura; no se cuenta como token valido.
                    Token marcador = Token.newToken(CADENA, fragmento);
                    ubicar(marcador, inicio, siguiente - 1);
                    return marcador;
                }
                siguiente = inicio + Character.charCount(codigo.codePointAt(inicio));
                diagnosticos.lexico(lineas[inicio], columnas[inicio], codigo.substring(inicio, siguiente), "Caracter no reconocido");
                reiniciar(siguiente); // Siempre avanza, aunque el automata haya leido por anticipado.
            }
        }
    }

    public boolean fin() { return fin; }
    public int cantidad() { return reconocidos.size() - (fin ? 1 : 0); }

    public void imprimir(PrintStream salida)
    {
        salida.println("\nBITCHITO - TABLA DE TOKENS");
        salida.printf("%-5s %-17s %-28s %5s %5s%n", "ID", "TOKEN", "LEXEMA", "LINEA", "COL");
        salida.println("-----------------------------------------------------------------------");
        int id = 1;
        for (Token t : reconocidos)
            salida.printf("%-5d %-17s %-28s %5d %5d%n", id++, Diagnosticos.nombre(t.kind), Diagnosticos.visible(Diagnosticos.imagen(t),28), t.beginLine, t.beginColumn);
        salida.println("Tokens validos: " + cantidad() + " (EOF no incluido)");
    }
}
