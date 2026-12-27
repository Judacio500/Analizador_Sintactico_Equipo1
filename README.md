# BITCHITO — lexical and syntax analyzer

A JavaCC-based front end for a small data-oriented language. It recognizes UTF-8 `.bto` programs, builds a concrete syntax tree (CST) for valid inputs and reports recoverable lexical and syntactic errors in a single run using panic-mode recovery.

The project is the second stage of the [original lexer](https://github.com/Judacio500/Analizador_Lexico_Equipo1). It does not perform semantic analysis or execute the programs.

## Build

Requires JDK 21 or 25 and JavaCC 7.x (the project used 7.0.13). From the repository root:

```sh
mkdir -p src/generado build
javacc -OUTPUT_DIRECTORY=src/generado src/Bitchito.jj
javac -encoding UTF-8 -d build src/*.java src/generado/*.java
```

For Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force src/generado,build | Out-Null
javacc -OUTPUT_DIRECTORY=src/generado src/Bitchito.jj
javac -encoding UTF-8 -d build (Get-ChildItem src/*.java,src/generado/*.java).FullName
```

## Example

```sh
java -cp build Bitchito pruebas/validos/02_completo.bto --todo
java -cp build Bitchito pruebas/recuperacion/03_mixto.bto --log
java -cp build Pruebas
```

The test runner covers 64 checks, including valid programs, lexical and syntax failures, recovery cases and CLI options. The results are written to `resultados_pruebas/`. See [test fixtures](pruebas/README.md) for the cases.

Valid inputs can generate a CST in a text file. Invalid inputs report errors and a summary without generating a new valid tree. Diagnostics are in Spanish.

## CLI

`java -cp build Bitchito archivo.bto [destino.txt] [--tokens] [--arbol] [--todo] [--log]`

| Option | Purpose |
| --- | --- |
| `--tokens` | Print recognized tokens |
| `--arbol` | Print CST for valid input |
| `--todo` | Both token and tree output |
| `--log` | Use one diagnostic per line instead of a table |
| `--ayuda` | Usage |

Exit codes: 0 valid, 1 lexical error, 2 syntax error, 3 I/O error, 64 invalid arguments.

## Implementation

- [Bitchito.jj](src/Bitchito.jj): grammar and parser actions.
- [Lexico.java](src/Lexico.java), [Recuperacion.java](src/Recuperacion.java), [Diagnosticos.java](src/Diagnosticos.java): token handling, recovery and diagnostics.
- [Nodo.java](src/Nodo.java), [TreePrinter.java](src/TreePrinter.java): CST and export.
- [Main.java](src/Main.java), [Pruebas.java](src/Pruebas.java): CLI and test harness.

See the [grammar](docs/Gramatica.md), [revision notes](docs/Cambios.md) and [verification scope](docs/Verificacion_previa.md) for the original Spanish documentation. Recovery is best-effort: malformed inputs may produce secondary diagnostics, and unclosed comments can consume the rest of the file.
