# Refactorings ejecutados (Parte E)

La carpeta `.git` conserva el historial real. Los 7 commits de técnicas distintas son:

1. `87c95e6` — Rename Variable
2. `2479a65` — Replace Magic Number with Symbolic Constant
3. `5be67e6` — Remove Dead Code
4. `918ba78` — Extract Method
5. `c832b00` — Introduce Parameter Object
6. `69d2dd8` — Consolidate Duplicate Conditional Fragments
7. `c51c47d` — Decompose Conditional

En cada etapa se ejecutaron `javac --release 17` y la comparación exacta de los textos de una muestra de boletas, facturas y reportes (snapshot del código original), con resultado PASS. Se anota expresamente que la comprobación con `mvn test` previa a cada commit sigue pendiente por falta de Maven en el entorno utilizado.
