# Gramática formal de BITCHITO

## Definición

G = (N, T, P, S), donde N es el conjunto de 52 no terminales (los nombres a la izquierda de las producciones), T contiene los terminales descritos abajo, P son las producciones y S = Programa. La gramática es libre de contexto (tipo 2 de Chomsky). Se presenta en EBNF: `|` indica alternativa, `()` agrupación, `*` cero o más, `?` opcional. Los símbolos entre comillas son terminales literales; los terminales en mayúsculas sin comillas son categorías léxicas.

`EOF` es el marcador de fin de entrada que JavaCC añade; obliga a consumir el archivo completo. No es un carácter del lenguaje.

## Producciones

```ebnf
Programa ::= ( DeclaracionSuperior )* EOF

DeclaracionSuperior ::= DeclararArena | DeclararPool | DeclararLayout | DeclararAttach | DeclararImpl | SentenciaGlobal

DeclararArena ::= "arena" IDENTIFICADOR ";"

DeclararPool ::= "pool" IDENTIFICADOR ":" Tipo "[" NUMERO "]" "->" IDENTIFICADOR ";"

DeclararLayout ::= "layout" IDENTIFICADOR "{" ( Campo )* "}"

Campo ::= Tipo IDENTIFICADOR ( Dimension )* ";"

Dimension ::= "[" NUMERO "]"

DeclararAttach ::= "attach" IDENTIFICADOR "to" IDENTIFICADOR ";"

DeclararImpl ::= "impl" IDENTIFICADOR "for" IDENTIFICADOR "{" ( Funcion )* "}"

Funcion ::= "func" IDENTIFICADOR "(" ( Parametro ( "," Parametro )* )? ")" TipoRetorno BloqueFuncion

Parametro ::= Tipo IDENTIFICADOR ( Dimension )*

TipoRetorno ::= Tipo | "void"

Tipo ::= "int" | "float" | "bool" | "string" | IDENTIFICADOR

DeclararVariable ::= Tipo IDENTIFICADOR ( Dimension )* ( "=" Expresion )? ";"

LiberarMemoria ::= "flush" IDENTIFICADOR ";"

Asignacion ::= Referencia "=" Expresion ";"

Referencia ::= IDENTIFICADOR ( Acceso )*

Acceso ::= "." IDENTIFICADOR | "[" Expresion "]"

Llamada ::= IDENTIFICADOR Argumentos

Argumentos ::= "(" ( Expresion ( "," Expresion )* )? ")"

LlamadaSentencia ::= Llamada ";"

Envio ::= Expresion "->" IDENTIFICADOR ";"

Retorno ::= "return" ( Expresion )? ";"

SentenciaGlobal ::= BloqueGlobal | SiGlobal | MientrasGlobal | HacerMientrasGlobal | ParaGlobal | SeleccionGlobal | LiberarMemoria | DeclararVariable | Asignacion | LlamadaSentencia | Envio

BloqueGlobal ::= "{" ( SentenciaGlobal )* "}"

SiGlobal ::= "if" "(" Expresion ")" BloqueGlobal ( "else" ( SiGlobal | BloqueGlobal ) )?

MientrasGlobal ::= "while" "(" Expresion ")" BloqueGlobal

HacerMientrasGlobal ::= "do" BloqueGlobal "while" "(" Expresion ")" ";"

ParaGlobal ::= "for" Tipo IDENTIFICADOR "in" Referencia BloqueGlobal

SeleccionGlobal ::= "switch" "(" Expresion ")" "{" ( CasoGlobal )* ( DefectoGlobal )? "}"

CasoGlobal ::= "case" ValorCaso ":" ( SentenciaGlobal )*

DefectoGlobal ::= "default" ":" ( SentenciaGlobal )*

SentenciaFuncion ::= BloqueFuncion | SiFuncion | MientrasFuncion | HacerMientrasFuncion | ParaFuncion | SeleccionFuncion | LiberarMemoria | Retorno | DeclararVariable | Asignacion | LlamadaSentencia | Envio

BloqueFuncion ::= "{" ( SentenciaFuncion )* "}"

SiFuncion ::= "if" "(" Expresion ")" BloqueFuncion ( "else" ( SiFuncion | BloqueFuncion ) )?

MientrasFuncion ::= "while" "(" Expresion ")" BloqueFuncion

HacerMientrasFuncion ::= "do" BloqueFuncion "while" "(" Expresion ")" ";"

ParaFuncion ::= "for" Tipo IDENTIFICADOR "in" Referencia BloqueFuncion

SeleccionFuncion ::= "switch" "(" Expresion ")" "{" ( CasoFuncion )* ( DefectoFuncion )? "}"

CasoFuncion ::= "case" ValorCaso ":" ( SentenciaFuncion )*

DefectoFuncion ::= "default" ":" ( SentenciaFuncion )*

ValorCaso ::= ( "+" | "-" )? ( NUMERO | FLOTANTE ) | CADENA | "true" | "false"

Expresion ::= Disyuncion

Disyuncion ::= Conjuncion ( "||" Conjuncion )*

Conjuncion ::= Igualdad ( "&&" Igualdad )*

Igualdad ::= Relacional ( ( "==" | "!=" ) Relacional )*

Relacional ::= Aditiva ( ( "<" | "<=" | ">" | ">=" ) Aditiva )*

Aditiva ::= Multiplicativa ( ( "+" | "-" ) Multiplicativa )*

Multiplicativa ::= Unaria ( ( "*" | "/" | "%" ) Unaria )*

Unaria ::= ( "+" | "-" | "!" ) Unaria | Primaria

Primaria ::= Literal | "(" Expresion ")" | IDENTIFICADOR ( Argumentos )? ( Acceso )*

Literal ::= NUMERO | FLOTANTE | CADENA | "true" | "false"
```

## Terminales léxicos

- Palabras reservadas y símbolos: cada literal entre comillas de las producciones; sus nombres JavaCC se encuentran en `Bitchito.jj`.
- `IDENTIFICADOR`: `[A-Za-z_][A-Za-z0-9_]*`; las palabras reservadas tienen prioridad en coincidencias de igual longitud.
- `NUMERO`: `[0-9]+`.
- `FLOTANTE`: `[0-9]+\.[0-9]+` (punto decimal, ambos lados obligatorios).
- `CADENA`: comillas dobles, sin saltos de línea literales; admite `\n`, `\t`, `\r`, `\"` y `\\`. El resto de caracteres Unicode es permitido dentro de cadenas y comentarios.
- Se omiten espacios, tabuladores, CR, LF, comentarios `//` hasta el fin de línea o archivo y comentarios `/* ... */` no anidados. Un comentario multilínea sin cierre produce error léxico.
- Se distingue mayúsculas y minúsculas. El signo de un número se analiza como operador unario, excepto en `ValorCaso` donde se reconoce directamente el signo opcional.

## Decisiones de alcance

- Los campos de un layout no tienen inicializador; las variables sí pueden tenerlo. Las dimensiones de arreglos y la capacidad del pool son literales enteros sin signo (la positividad no se comprueba).
- `void` solamente aparece como tipo de retorno. Se admiten nombres de tipos definidos por el usuario sin comprobar su existencia. Se admiten arreglos multidimensionales de tamaño fijo y parámetros con dimensiones.
- Las funciones se declaran únicamente dentro de `impl`. `return` solo puede aparecer en una función, incluidos sus bloques anidados; esto se expresa mediante dos familias de producciones, no con una tabla de símbolos. El programa y los bloques pueden estar vacíos.
- Las declaraciones de arquitectura (`arena`, `pool`, `layout`, `attach`, `impl`) solo están en el nivel superior. En el nivel superior y en bloques se admiten declaraciones de variables, asignaciones, llamadas, envíos, `flush` y control de flujo. Las llaves son obligatorias en los cuerpos de control; `else if` es una excepción de escritura que encadena otro `if`.
- `for` recorre una referencia (nombre, campos o índices); no existe el `for` de tres cláusulas. `switch` admite casos de literales y un único `default` opcional al final. No existe `break`. Las decisiones sobre ejecución son solamente de diseño previsto.
- Asignar requiere una referencia como destino. Las llamadas son de la forma `nombre(argumentos)`; no hay métodos ni llamadas encadenadas. Se puede acceder a campos o índices de una referencia o resultado de llamada en una expresión. El envío acepta una expresión a la izquierda y un identificador a la derecha. Asignación y envío no son expresiones anidables. Una expresión sola no constituye una sentencia, excepto una llamada.
- La precedencia se expresa por niveles, de menor a mayor: disyunción, conjunción, igualdad, relacional, aditiva, multiplicativa, unaria y primaria. Las cadenas de operadores binarios se interpretarán de izquierda a derecha, los unarios de derecha a izquierda. No hay evaluación en esta fase.
- JavaCC usa anticipación explícita en `SentenciaGlobal` y `SentenciaFuncion`: dos tokens para distinguir una declaración de variable, y anticipación sintáctica de referencia seguida de `=` o llamada seguida de `;`. Las demás expresiones de inicio compartido solo son válidas como envíos. La anticipación no altera las producciones ni crea nodos.
- No se verifica existencia, duplicidad, tipos, capacidad, ámbitos, argumentos ni retorno compatible. La corrección sintáctica no implica que el programa pueda ejecutarse.

## Árbol

Cada producción crea un nodo con su nombre y añade en orden los nodos de las producciones hijas y las hojas correspondientes a los terminales consumidos (incluido EOF). Los comentarios y espacios omitidos no son hojas. Las hojas conservan el lexema y posición, excepto EOF que solo marca el fin de entrada. Es un árbol sintáctico concreto, no un AST de ejecución. La gramática EBNF se implementa mediante las 52 producciones de `Bitchito.jj`. En esta revisión, las repeticiones de unidades superiores, campos, funciones, sentencias y casos se coordinan mediante acciones Java que invocan las mismas producciones y permiten capturar errores. La restricción de un único `default` al final se conserva en `Recuperacion.casos()`. No se agrega JJTree ni se genera un segundo parser. El árbol se publica únicamente si no existen errores.

## Recuperación (no forma parte de las cadenas válidas)

La recuperación no amplía el lenguaje: se descartan fragmentos inválidos y se conservan fronteras para continuar. Las categorías léxicas y las producciones EBNF anteriores no cambian. Véase `Cambios.md` para el contrato de recuperación.
