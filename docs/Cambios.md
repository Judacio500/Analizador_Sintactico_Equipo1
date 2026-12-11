# Cambios de la segunda presentación

## Contrato de comportamiento

Se conservan el nombre BITCHITO, extensión `.bto`, vocabulario, 52 producciones, precedencia, LOOKAHEAD, restricciones de contexto y árbol concreto de la entrega anterior. No se introduce `main` obligatorio ni análisis semántico. Las 43 entradas de prueba previas permanecen idénticas. `Programa()` recibe el archivo completo y exige EOF. Se consideran inválidas las entradas que han producido cualquier diagnóstico, incluso si el parser ha logrado recuperarse hasta EOF.

## Léxico

`Lexico` hereda de `BitchitoTokenManager`: el autómata generado por JavaCC sigue reconociendo los tokens. `Flujo`, una extensión de `SimpleCharStream`, registra la posición absoluta de cada comienzo de token y los avances/retrocesos del flujo. Si JavaCC lanza `TokenMgrError`, `Lexico.getNextToken()` registra la posición original y vuelve a inicializar el gestor desde el siguiente punto seguro. No se implementa un segundo lexer para reconocer las construcciones válidas.

- Carácter no reconocido: descarta ese punto de código Unicode y continúa, incluso si JavaCC leyó caracteres posteriores durante la anticipación.
- Cadena mal formada: descarta hasta comilla de cierre no escapada, fin de línea o EOF; devuelve un marcador interno CADENA para reducir diagnósticos sintácticos secundarios. El marcador no figura en la tabla de tokens válidos; el diagnóstico léxico sí se muestra. La entrada nunca será aceptada por el marcador.
- Comentario multilínea sin cerrar: registra el comienzo del comentario y alcanza EOF, porque no existe una frontera de cierre segura.
- Posiciones: líneas y columnas desde 1; CRLF cuenta como un salto, tabulador cuenta una columna, índices basados en unidades UTF-16 de Java. Se reconstruyen sobre el texto original al reinicializar.
- La tabla se registra cuando el gestor entrega tokens, incluyendo los solicitados por LOOKAHEAD; cada token reconocido se registra una sola vez. El flujo normal de tokens lo controla el parser.

## Sintáctico: modo pánico

Antes, un `ParseException` salía hasta `Main` y finalizaba el análisis. Ahora se captura en límites de unidades sintácticas. Las secuencias repetidas en 11 producciones delegan sus iteraciones a `Recuperacion.secuencia()` o `Recuperacion.casos()`, conservando el reconocimiento de cada unidad en las producciones originales.

1. Se intenta reconocer la siguiente unidad (declaración superior, campo, función, sentencia o caso) mediante las reglas originales.
2. Si se produce `ParseException`, se registra el token inesperado, su línea/columna y categorías esperadas reportadas por JavaCC.
3. Se descartan tokens hasta una frontera de sincronización segura: `;`, `}`, `case`, `default` o EOF, según el contexto. Cuando hay indicios de una nueva unidad (p. ej. una declaración tras un punto y coma omitido), se conserva su comienzo. Se consideran llaves, paréntesis y corchetes durante el descarte para reducir saltos incorrectos.
4. Se reintenta la siguiente unidad. Se comprueba progreso de consumo para evitar un ciclo sin avance.
5. En caso de error no se publica el CST parcial como si fuese válido. Se conserva la tabla de errores y el resumen.

Los conjuntos FIRST y FOLLOW motivan la selección de tokens de inicio y frontera. No se calculan automáticamente todos los conjuntos formales del lenguaje: los puntos de sincronización son una selección heurística adaptada a las producciones. La restricción de `switch` (un único `default`, al final) se valida en el control de su secuencia; sigue siendo sintáctica. El modo pánico no es una corrección automática de código y no garantiza todos los errores de cualquier archivo, especialmente si hay delimitadores faltantes o errores en cascada.

## Mapa rápido

| Ubicación | Función |
|---|---|
| `Bitchito.jj`, `TOKEN`, `SKIP`, `MORE` | Vocabulario original |
| `Programa()` | Entrada, repetición de unidades superiores, consumo de EOF |
| `DeclararLayout()`, `DeclararImpl()` | Recuperación de campos y funciones |
| `BloqueGlobal()`, `BloqueFuncion()` | Recuperación de sentencias anidadas |
| `SeleccionGlobal()`, `SeleccionFuncion()` | Recuperación de casos y validación del orden de default |
| `CasoGlobal()`, `DefectoGlobal()`, `CasoFuncion()`, `DefectoFuncion()` | Recuperación dentro de casos |
| `SentenciaGlobal()`, `SentenciaFuncion()` | Selección predictiva y LOOKAHEAD original |
| `Expresion()` a `Literal()` | Precedencia original |
| `Lexico.getNextToken()` | Captura de errores léxicos y reanudación |
| `Recuperacion.secuencia()` | Bucle de intento, captura, sincronización y progreso |
| `Recuperacion.sincronizar()` | Tokens de recuperación |
| `Recuperacion.casos()` | Secuencia de switch |
| `Diagnosticos.imprimir()` / `imprimirLog()` | Tabla o log ordenado por línea y columna |
| `Main.analizar()` | Argumentos, resultado y exportación |
| `Pruebas.main()` | 64 verificaciones |

## Pruebas nuevas

| Archivo de `pruebas/recuperacion/` | Léxicos | Sintácticos | Qué comprueba |
|---|---:|---:|---|
| `01_varios_sintacticos.bto` | 0 | 3 | Errores independientes y punto y coma omitido |
| `02_varios_lexicos.bto` | 3 | 0 | Caracteres y escape inválido |
| `03_mixto.bto` | 2 | 2 | Errores de ambas etapas en un solo archivo |
| `04_bloques_anidados.bto` | 0 | 4 | Layout, función, if y continuación posterior |
| `05_switch.bto` | 0 | 2 | Recuperación dentro de casos |
| `06_cadenas.bto` | 2 | 1 | Cadena sin cierre y escape ilegal; diagnóstico secundario esperado |
| `07_comentario_eof.bto` | 2 | 1 | Comentario sin cierre al final |
| `08_misma_linea.bto` | 0 | 2 | Errores independientes en la misma línea |
| `09_default_duplicado.bto` | 0 | 2 | Default repetido y case posterior |
| `10_errores_consecutivos.bto` | 3 | 3 | Avance ante símbolos consecutivos |
| `11_posiciones_crlf.bto` | 1 | 1 | Posiciones después de CRLF y tabuladores |
| `12_error_en_eof.bto` | 1 | 0 | Carácter ilegal al final sin salto de línea |

Estos son resultados esperados para la prueba final con JavaCC. La comprobación previa se explica en `Verificacion_previa.md`.

## Actualización de presentación: `--log`

La tabla sigue siendo la salida predeterminada. `--log` la sustituye por un mensaje por diagnóstico con tipo, línea, columna, detalle y lexema. Los mismos errores se acumulan durante el análisis y se ordenan por posición al finalizar. El resumen, los códigos de salida, la recuperación, el CST y las demás opciones conservan su comportamiento. No se modifica el `.jj` ni es necesario regenerar las clases de JavaCC ya generadas para esta revisión. Tres pruebas adicionales verifican log inválido, log válido y combinación con `--todo`.
