# Entre Estantes

Proyecto de portafolio para gestionar el catálogo y la circulación de libros físicos. El lector consulta el catálogo y reserva libros, el personal registra retiros y devoluciones, y el gerente administra los títulos y ejemplares.

El estado inicial del código es **EE-00**. Incluye una pantalla de verificación que consulta Spring Boot y comprueba que el backend está conectado a PostgreSQL. El catálogo se implementará en EE-01.

## Desarrollo local

Necesitas Docker con Compose. Desde la raíz del repositorio, ejecuta:

```sh
docker compose up --build --wait
```

Abre [la aplicación local](http://localhost:4200). Debe indicar que la conexión con la biblioteca está disponible. También puedes consultar [el estado de la API](http://localhost:4200/api/health) a través del proxy de Angular.

Para personalizar el puerto o los datos de conexión, copia `.env.example` a `.env` y ajusta sus valores. La configuración incluida es de desarrollo local. Si cambias las credenciales después de inicializar el volumen de PostgreSQL, actualiza también el usuario de la base existente.

Para trabajar con sincronización al guardar, usa `docker compose up --build --watch`. Compose sincroniza el código de Angular y reconstruye el backend cuando cambia. Con `docker compose down` puedes detener el entorno y conservar el volumen de datos.

## Pruebas

- **Frontend.** Con Node 24.20.0, ejecuta en `frontend/` los comandos `npm ci`, `npm run test -- --watch=false` y `npm run build`.
- **Backend.** El flujo de GitHub Actions ejecuta `sh mvnw -B -ntp verify` con Java 21 y PostgreSQL. Para una comprobación de extremo a extremo en local, inicia Compose y consulta `/api/health` desde el puerto del frontend.

GitHub Actions compila y prueba los PR y los pushes en `develop` y `main`. El proyecto usa Java 21, Spring Boot 4.1.2, Angular 22 y PostgreSQL 17.

## Flujo de ramas

Las ramas de trabajo nacen de `develop` y se integran allí mediante PR. La versión estable se actualiza mediante un PR de `develop` a `main`. El CI comprueba el origen de los PR a `main`. Para que el resultado impida integrar un PR, el repositorio debe exigir el check **Flujo de ramas** en la protección de `main`.

## Guías del repositorio

- [Guía de contribución](CONTRIBUTING.md)
- [Código de conducta](CODE_OF_CONDUCT.md)
- [Política de seguridad](SECURITY.md)

Licencia [MIT](LICENSE).
