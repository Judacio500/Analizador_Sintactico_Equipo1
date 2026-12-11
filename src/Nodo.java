import java.util.ArrayList;
import java.util.List;

public class Nodo
{
    private final String nombre;
    private final Token token;
    private final List<Nodo> hijos = new ArrayList<Nodo>();

    public Nodo(String nombre)
    {
        this.nombre = nombre;
        this.token = null;
    }

    private Nodo(Token token)
    {
        this.nombre = BitchitoConstants.tokenImage[token.kind];
        this.token = token;
    }

    public void agregar(Nodo nodo)
    {
        hijos.add(nodo);
    }

    public void agregar(Token token)
    {
        hijos.add(new Nodo(token));
    }

    public String etiqueta()
    {
        if (token == null)
            return nombre;
        if (token.kind == BitchitoConstants.EOF)
            return "<EOF>";

        String imagen = token.image.replace("\\", "\\\\")
                                   .replace("\"", "\\\"")
                                   .replace("\n", "\\n")
                                   .replace("\r", "\\r")
                                   .replace("\t", "\\t");

        return nombre + " : \"" + imagen + "\" [" + token.beginLine + ":" + token.beginColumn + "]";
    }

    public List<Nodo> hijos()
    {
        return hijos;
    }
}
