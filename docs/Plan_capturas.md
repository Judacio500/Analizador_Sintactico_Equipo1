# Plan de capturas — manuales técnico y de usuario

Realizar los comandos desde la raíz de esta revisión. No reutilizar las capturas de la entrega anterior como si correspondieran al nuevo analizador. Enviar imágenes completas, legibles, sin recortes obligatorios. Si un comando falla, enviar también su salida; no hace falta ocultar advertencias. La prioridad es confirmar primero que la generación y las pruebas funcionan.

| N.º | Comando | Evidencia esperada | Manual |
|---|---|---|---|
| 01 | `java -version` y `javac -version` | Entorno de desarrollo | Técnico |
| 02 | `javacc -OUTPUT_DIRECTORY=src/generado src/Bitchito.jj` | Generación de JavaCC y posibles advertencias | Técnico |
| 03 | `javac -encoding UTF-8 -d build src/*.java src/generado/*.java` | Compilación correcta | Técnico |
| 04 | `java -cp build Bitchito pruebas/validos/01_arena.bto arena.txt --todo` | Tabla de 3 tokens válidos + EOF, 0 errores, CST y EOF | Ambos |
| 05 | `java -cp build Bitchito pruebas/validos/02_completo.bto completo.txt` | Programa válido, cero errores, archivo de árbol | Ambos |
| 06 | `java -cp build Bitchito pruebas/recuperacion/03_mixto.bto` | 2 errores léxicos y 2 sintácticos, EOF y resultado inválido | Ambos |
| 07 | `java -cp build Bitchito pruebas/recuperacion/04_bloques_anidados.bto` | 4 errores sintácticos dentro de diferentes bloques y EOF | Técnico |
| 08 | `java -cp build Bitchito pruebas/recuperacion/02_varios_lexicos.bto --tokens` | 3 errores léxicos, tokens válidos posteriores y EOF | Técnico |
| 09 | `java -cp build Pruebas` | Meta 64/64, evidencias guardadas | Técnico |
| 10 | `java -cp build Bitchito pruebas/recuperacion/03_mixto.bto --log` | Cuatro diagnósticos individuales en orden y resumen idéntico al de la tabla | Ambos |

También toma una captura del editor mostrando `pruebas/recuperacion/03_mixto.bto` con sus cinco líneas y, si es posible, otra de `pruebas/validos/02_completo.bto`. La primera es clave para interpretar las posiciones de los errores de la captura 06. Si la captura 04 u 08 no cabe en pantalla, toma dos imágenes (tabla y resumen/árbol). El manual de usuario mostrará solo las opciones públicas, los ejemplos y la interpretación de los errores, no la maquinaria interna.

## Opcionales, si tienes tiempo

```cmd
java -cp build Bitchito pruebas/validos/06_solo_sintaxis.bto --arbol
java -cp build Bitchito pruebas/recuperacion/01_varios_sintacticos.bto
java -cp build Bitchito pruebas/recuperacion/08_misma_linea.bto
java -cp build Bitchito inexistente.bto
```

## Para la profesora

Dos comandos centrales de la demostración:

```cmd
java -cp build Bitchito pruebas/recuperacion/03_mixto.bto --todo
java -cp build Bitchito pruebas/validos/01_arena.bto --todo
```

Para mostrar los mismos errores en formato log, repetir el primer comando agregando `--log`. El primero debe demostrar la tabla de tokens, cuatro errores, recuperación y EOF sin un árbol válido. El segundo muestra el análisis exitoso y su CST. Después, `java -cp build Pruebas` evidencia la regresión y los casos nuevos.

Envíame las capturas y, si algún caso falla, el ZIP o carpeta `resultados_pruebas/` generada por el ejecutor. La fecha oficial y portadas ya están disponibles; solo informar si la profesora pidió algo nuevo o cambió los datos de portada.
