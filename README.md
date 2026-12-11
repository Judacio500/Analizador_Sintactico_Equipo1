# BITCHITO — Fase 2, revisión de modo pánico

Analizador léxico y sintáctico para archivos `.bto`, orientado a datos. Conserva la gramática original. No ejecuta instrucciones ni comprueba semántica.

## 1. Generar y compilar

Desde la raíz del proyecto (carpetas `src`, `build`, `pruebas` y `docs` visibles):

```cmd
java -version
javac -version
javacc -OUTPUT_DIRECTORY=src/generado src/Bitchito.jj
javac -encoding UTF-8 -d build src/*.java src/generado/*.java
```

JavaCC clásico 7.x (la versión anterior del proyecto fue generada con 7.0.13) y JDK 21 o 25. No requiere JJTree. Las carpetas `src/generado` y `build` se entregan vacías intencionalmente. No mezclar archivos generados o clases de la entrega anterior. Si el comando de compilación falla por comodines en PowerShell:

```powershell
javac -encoding UTF-8 -d build (Get-ChildItem src/*.java,src/generado/*.java | ForEach-Object {$_.FullName})
```

## Actualización sobre la revisión de modo pánico

Extraer el ZIP de actualización directamente en la raíz existente (donde están `src`, `build` y `docs`), aceptando reemplazar los archivos. Si ya generaste y compilaste la revisión de modo pánico, basta con ejecutar desde CMD:

```cmd
javac -encoding UTF-8 -cp build -d build src\Main.java src\Diagnosticos.java src\Pruebas.java
java -cp build Pruebas
```

No se modifica `Bitchito.jj`, por lo que no se requiere volver a ejecutar JavaCC. Si todavía no has generado el parser de modo pánico, utiliza la sección 1. `--log` cambia únicamente la presentación de los diagnósticos: se acumulan durante el análisis y se imprimen al final, no son excepciones ni trazas en tiempo real. La tabla sigue siendo la salida predeterminada.

## 2. Ejecutar

```cmd
java -cp build Bitchito pruebas/validos/01_arena.bto --todo
java -cp build Bitchito pruebas/validos/02_completo.bto completo.txt
java -cp build Bitchito pruebas/recuperacion/03_mixto.bto
java -cp build Bitchito pruebas/recuperacion/03_mixto.bto --log
java -cp build Bitchito pruebas/recuperacion/04_bloques_anidados.bto
java -cp build Bitchito --ayuda
```

Sintaxis: `java -cp build Bitchito archivo.bto [destino.txt] [--tokens] [--arbol] [--todo] [--log]`.

| Opción | Resultado |
|---|---|
| Sin opciones | Tabla de errores, resumen, estado y árbol en archivo si es válido. |
| `--tokens` | Añade tabla de tokens válidos, incluyendo EOF (no contado como token ordinario). |
| `--arbol` | Añade el CST en consola solamente si no hay errores. |
| `--todo` | Equivale a `--tokens --arbol`. |
| `--log` | Sustituye la tabla de errores por un diagnóstico por línea, ordenado por posición; compatible con las demás opciones. |
| `--ayuda` | Uso del programa. |

El destino predeterminado es `arbol.txt`. Los errores de análisis se escriben en stderr; las opciones de visualización y los resultados exitosos en stdout. Ambos aparecen en la terminal normal. El programa inválido no genera un árbol nuevo, aunque puede existir un archivo de una ejecución anterior: el mensaje lo advierte. La tabla de tokens no incluye espacios, comentarios, caracteres rechazados ni los marcadores internos de recuperación de cadenas. Los lexemas largos se abrevían solo al imprimir la tabla. La entrada y los archivos de árbol usan UTF-8 (fuentes sin BOM).

| Código de salida | Significado |
|---|---|
| 0 | Programa válido |
| 1 | Uno o más errores léxicos, con o sin errores sintácticos |
| 2 | Errores sintácticos sin errores léxicos |
| 3 | Error de archivo o de escritura |
| 64 | Argumentos inválidos |

En modo pánico se reportan los errores recuperables en una misma ejecución. No se promete encontrar cada error de cualquier entrada mal formada; pueden aparecer diagnósticos secundarios, y un comentario sin cerrar consume el resto del archivo. `EOF sintactico: SI` indica que `Programa()` terminó tras consumir EOF, no que el programa sea válido.

## 3. Pruebas

```cmd
java -cp build Pruebas
```

Meta: **64/64**. Incluye 44 verificaciones anteriores, 12 archivos de recuperación y ocho verificaciones de opciones de consola. Los resultados se guardan en `resultados_pruebas/`. Cada caso tiene un límite de 10 segundos para detectar posibles bloqueos. Las pruebas de recuperación verifican conteos esperados, posiciones seleccionadas, ausencia de árbol válido y llegada a EOF.

## 4. Archivos

- `src/Bitchito.jj`: 55 categorías léxicas originales, 52 producciones y acciones de recuperación.
- `src/Lexico.java`: gestor léxico de JavaCC extendido para registrar errores, recuperar posiciones y visualizar tokens.
- `src/Recuperacion.java`: modo pánico sintáctico.
- `src/Diagnosticos.java`: tabla y log de errores compartidos y conteos.
- `src/Main.java`: entrada, argumentos, salida y coordinación.
- `src/Nodo.java`, `src/TreePrinter.java`: representación y exportación del CST, sin cambios.
- `src/Pruebas.java`: ejecutor automatizado.
- `docs/Gramatica.md`: EBNF original de las cadenas válidas.
- `docs/Cambios.md`: diseño de la revisión y mapa del código.
- `docs/Plan_capturas.md`: evidencias para ambos manuales.
- `docs/Verificacion_previa.md`: alcance real de la comprobación previa a la generación.

Los manuales anteriores no se incluyen para evitar presentar documentación obsoleta. Se actualizarán con las nuevas capturas una vez generadas y ejecutadas las clases definitivas.
