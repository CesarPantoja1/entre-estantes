# Contribuir a Entre Estantes

Elige una historia con un alcance que puedas revisar en un PR. Las ramas permanentes son `main` para la versión estable y `develop` para integrar el trabajo. Crea siempre las ramas de trabajo desde `develop`, por ejemplo `feature/catalogo`, `fix/disponibilidad`, `chore/inicializar-proyecto` o `refactor/circulacion`.

Usa [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/) con el tipo estándar y la descripción en español. Por ejemplo, `feat(catalogo): buscar libros por autor`.

1. Sigue los pasos del [README](README.md) para levantar el entorno.
2. Ejecuta las pruebas del área que cambiaste. Usa datos de ejemplo y actualiza la documentación cuando cambie un flujo o un contrato.
3. Abre un pull request hacia `develop`. Enlaza la historia, indica cómo verificarla y adjunta capturas si cambiaste la interfaz.
4. Cuando el conjunto integrado esté listo para la versión estable, abre un PR de `develop` hacia `main`.

El [código de conducta](CODE_OF_CONDUCT.md) orienta la participación. Para temas de seguridad, consulta [SECURITY.md](SECURITY.md).
