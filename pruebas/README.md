# Casos de prueba

| Carpeta | Cantidad | Resultado esperado |
|---|---:|---|
| `validos` | 10 | Código 0 y árbol completo, consola silenciosa |
| `lexicos` | 6 | Código 1 y mensaje `Error lexico:` |
| `sintacticos` | 27 | Código 2 y mensaje `Error sintactico:` |

El nombre de cada archivo describe el caso. Ejecutar `java Pruebas` desde la raíz después de generar las clases JavaCC y compilar. Incluye un caso adicional de archivo inexistente.

Casos relevantes:

- `validos/01_arena.bto`: árbol pequeño para explicar derivación.
- `validos/02_completo.bto`: arena, layout, pool, attach, impl, funciones, control, acceso a campos y envío.
- `validos/03_control.bto`: control de flujo, casos con signo y retornos anidados.
- `validos/04_expresiones.bto`: precedencia, indexación, unarios, llamadas y envíos.
- `validos/05_comentarios.bto`: escapes y comentario al final sin salto de línea.
- `validos/06_solo_sintaxis.bto`: errores potencialmente semánticos aceptados por diseño.
- `validos/07_vacio.bto`: archivo vacío, válido según la gramática.
- `lexicos/04_comentario_sin_cierre.bto`: prueba de estado léxico y EOF.
- `sintacticos/07_return_global.bto` y `08_return_bloque_global.bto`: restricción gramatical de retorno.
- `sintacticos/18_entrada_sobrante.bto`: el parser debe consumir toda la entrada.
