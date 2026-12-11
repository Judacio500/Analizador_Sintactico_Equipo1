/* Recuperacion en modo panico. Las producciones originales siguen reconociendo las unidades. */
public class Recuperacion implements BitchitoConstants
{
    public static final int SUPERIOR = 0, CAMPO = 1, FUNCION = 2, GLOBAL = 3,
                            LOCAL = 4, CASO_GLOBAL = 5, CASO_LOCAL = 6, SWITCH = 7;

    private static boolean caso(int modo) { return modo == CASO_GLOBAL || modo == CASO_LOCAL; }
    private static boolean frontera(int k, int modo)
    {
        if (k == EOF) return true;
        if (modo == SUPERIOR) return false;
        if (k == RBRACE) return true;
        if (caso(modo) && (k == CASE || k == DEF)) return true;
        // Una etiqueta o un else en un bloque sin cerrar debe llegar al contexto que lo contiene.
        if ((modo == GLOBAL || modo == LOCAL) && (k == CASE || k == DEF || k == ELSE)) return true;
        return false;
    }

    private static boolean tipo(int k)
    {
        return k == INT || k == FLOAT || k == BOOL || k == STRING || k == IDENTIFICADOR;
    }

    private static boolean inicio(Bitchito p, int modo)
    {
        int k = p.getToken(1).kind;
        if (modo == CAMPO) return tipo(k) && p.getToken(2).kind == IDENTIFICADOR;
        if (modo == FUNCION) return k == FUNC;
        if (modo == SWITCH) return k == CASE || k == DEF;
        if (modo == SUPERIOR && (k == ARENA || k == POOL || k == LAYOUT || k == ATTACH || k == IMPL)) return true;
        if ((modo == LOCAL || modo == CASO_LOCAL) && k == RETURN) return true;
        if (k == IF || k == WHILE || k == DO || k == FOR || k == SWITCH || k == FLUSH || k == LBRACE) return true;
        if (k == IDENTIFICADOR)
        {
            int s = p.getToken(2).kind;
            return s == IDENTIFICADOR || s == ASSIGN || s == LPAREN || s == DOT || s == LBRACKET || s == LINK;
        }
        return tipo(k) || k == TRUE || k == FALSE || k == NUMERO || k == FLOTANTE || k == CADENA ||
               k == LPAREN || k == PLUS || k == MINUS || k == NOT;
    }

    private static boolean esperaPuntoComa(ParseException e)
    {
        if (e.expectedTokenSequences != null)
            for (int[] s : e.expectedTokenSequences)
                if (s.length > 0 && s[0] == SEMICOLON) return true;
        return false;
    }

    /* Las fronteras se conservan para que la produccion exterior consuma su cierre. */
    private static void sincronizar(Bitchito p, int modo, Token antes, Token primero, boolean faltaPuntoComa)
    {
        int llaves = 0, parentesis = 0, corchetes = 0;
        while (true)
        {
            Token t = p.getToken(1);
            int k = t.kind;
            if (k == EOF) return;
            if (llaves == 0)
            {
                if (frontera(k, modo) || (modo == SWITCH && (k == CASE || k == DEF))) return;
                if (k == RBRACE) { p.getNextToken(); return; }
                if (parentesis == 0 && corchetes == 0)
                {
                    if (k == SEMICOLON) { p.getNextToken(); return; }
                    if (p.getToken(0) != antes && inicio(p, modo) &&
                        (faltaPuntoComa || t.beginLine > primero.beginLine)) return;
                }
            }
            p.getNextToken();
            if (k == LBRACE) llaves++;
            else if (k == RBRACE && llaves > 0)
            {
                llaves--;
                if (llaves == 0) return;
            }
            else if (k == LPAREN) parentesis++;
            else if (k == RPAREN && parentesis > 0) parentesis--;
            else if (k == LBRACKET) corchetes++;
            else if (k == RBRACKET && corchetes > 0) corchetes--;
        }
    }

    public static void secuencia(Bitchito p, Nodo n, int modo, Diagnosticos d)
    {
        while (!frontera(p.getToken(1).kind, modo))
        {
            Token antes = p.getToken(0), primero = p.getToken(1);
            try
            {
                Nodo h;
                switch (modo)
                {
                    case SUPERIOR: h = p.DeclaracionSuperior(); break;
                    case CAMPO: h = p.Campo(); break;
                    case FUNCION: h = p.Funcion(); break;
                    case GLOBAL: case CASO_GLOBAL: h = p.SentenciaGlobal(); break;
                    default: h = p.SentenciaFuncion(); break;
                }
                n.agregar(h);
            }
            catch (ParseException e)
            {
                d.sintactico(e, p.getToken(1));
                sincronizar(p, modo, antes, primero, esperaPuntoComa(e));
            }
            // Defensa adicional: cada iteracion consume entrada o termina en una frontera.
            if (p.getToken(0) == antes && !frontera(p.getToken(1).kind, modo)) p.getNextToken();
        }
    }

    public static void casos(Bitchito p, Nodo n, boolean local, Diagnosticos d)
    {
        boolean huboDefault = false;
        while (!frontera(p.getToken(1).kind, SWITCH))
        {
            Token antes = p.getToken(0), primero = p.getToken(1);
            try
            {
                if (primero.kind == CASE)
                {
                    if (huboDefault) d.sintactico(primero, "No se permite case despues de default");
                    n.agregar(local ? p.CasoFuncion() : p.CasoGlobal());
                }
                else if (primero.kind == DEF)
                {
                    if (huboDefault) d.sintactico(primero, "Solo se permite un default");
                    huboDefault = true;
                    n.agregar(local ? p.DefectoFuncion() : p.DefectoGlobal());
                }
                else
                {
                    d.sintactico(primero, "Se esperaba CASE, DEF o RBRACE");
                    sincronizar(p, SWITCH, antes, primero, false);
                }
            }
            catch (ParseException e)
            {
                d.sintactico(e, p.getToken(1));
                sincronizar(p, SWITCH, antes, primero, false);
            }
            if (p.getToken(0) == antes && !frontera(p.getToken(1).kind, SWITCH)) p.getNextToken();
        }
    }
}
