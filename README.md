# Entre Estantes

Sistema de biblioteca para buscar y reservar libros, gestionar ejemplares y registrar préstamos y devoluciones.

[Desarrollo local](#desarrollo-local) · [Arquitectura](#arquitectura) · [Flujo de ramas](#flujo-de-ramas) · [Integración continua](#integración-continua)

> [!NOTE]
> **EE-01 · Catálogo.** Busca títulos, filtra por género o disponibilidad y abre su ficha. El entorno de Docker carga libros de ejemplo en una base vacía.

| Vista prevista | Qué podrá hacer |
| --- | --- |
| **Lector** | Explorar el catálogo, reservar un libro y consultar sus préstamos. |
| **Personal** | Confirmar retiros, registrar devoluciones y gestionar el mantenimiento. |
| **Gerente** | Administrar títulos, ejemplares y disponibilidad. |

## Arquitectura

Angular, Spring Boot y PostgreSQL se levantan como tres servicios de Docker Compose. Angular sirve la interfaz y reenvía las llamadas a `/api`. El backend usa Spring Data JPA con Hibernate para persistencia y Flyway para versionar el esquema.

El backend organiza cada dominio en paquetes por responsabilidad: `controlador` recibe solicitudes HTTP, `servicio` coordina los casos de uso, `repositorio` accede a datos, `entidad` representa el modelo persistente y `dto` define contratos de entrada y salida. El módulo de usuarios incluye `seguridad` para la configuración y los filtros de sesión; la carga de demostración del catálogo está en `configuracion`. Las carpetas aparecen cuando el módulo las necesita.

```mermaid
sequenceDiagram
    actor Lector as Navegador
    participant Web as Angular 22
    participant API as Spring Boot 4.1 · Java 21
    participant DB as PostgreSQL 17
    Lector->>Web: Abre la aplicación en localhost:4200
    Web->>API: GET /api/health mediante el proxy
    API->>DB: Comprueba la conexión
    DB-->>API: Conexión disponible
    API-->>Web: 200 · UP
    Web-->>Lector: Muestra el estado de la conexión
```

## Desarrollo local

Necesitas Docker con Compose. Desde la raíz del repositorio, ejecuta:

```sh
docker compose up --build --wait
```

Abre [la aplicación local](http://localhost:4200). Puedes consultar [el estado de la API](http://localhost:4200/api/health) a través del proxy de Angular.

### API de sesión en desarrollo

El catálogo sigue siendo público. Para iniciar sesión mediante la API, primero solicita `GET /api/csrf` y conserva la cookie de sesión; envía el valor `token` recibido en el encabezado indicado por `encabezado` al hacer `POST /api/sesion`, con `correo` y `contrasena` como formulario URL codificado. Tras autenticarte, `GET /api/sesion` devuelve el nombre, el correo y el rol de la cuenta activa. Para salir, solicita un nuevo token CSRF y envíalo a `POST /api/sesion/cerrar`. Cada solicitud debe conservar la cookie de sesión.

Desde **Iniciar sesión** también puedes registrar una cuenta de lector. La API recibe `POST /api/registro` con `nombre`, `correo` y `contrasena` en JSON y requiere el token CSRF. El registro asigna únicamente el rol lector y guarda un hash BCrypt; no hay cuentas de demostración creadas por defecto. Las rutas bajo `/api/gestion` están reservadas al gerente; las de `/api/mostrador`, al personal y al gerente. Las operaciones concretas de estas áreas llegarán en historias posteriores.

Para probar Gestión en el entorno local, primero registra tu propia cuenta desde la interfaz. Con los valores predeterminados de Compose, abre PostgreSQL con `docker compose exec db psql -U entre_estantes -d entre_estantes` y ejecuta estos comandos interactivos:

```sql
\prompt 'Correo de la cuenta local: ' correo
UPDATE usuario SET rol = 'GERENTE' WHERE correo = lower(trim(:'correo'));
\q
```

Confirma que PostgreSQL indique `UPDATE 1` y vuelve a iniciar sesión para aplicar el nuevo rol. Si cambiaste el usuario o el nombre de la base en `.env`, utiliza esos valores en el comando. Este procedimiento es exclusivamente para la base local de desarrollo; la administración de cuentas para otros entornos queda pendiente.

En cada petición autenticada se comprueba el estado y el rol de la cuenta en la base de datos. Si se desactiva, se elimina o cambia de rol, la sesión se invalida y es necesario volver a iniciar sesión. Esta comprobación añade una consulta a la base por petición autenticada.

### Gestión de títulos en desarrollo

Un gerente autenticado puede buscar, crear y editar títulos desde **Gestión**. En cada título puede consultar, registrar y retirar ejemplares y añadir o cambiar sus fotos. La API ofrece `POST /api/gestion/libros` y `PUT /api/gestion/libros/{id}` con JSON que contiene `titulo`, `autor`, `genero` y `sinopsis`; ambas operaciones requieren el token CSRF.

Para registrar una copia, el gerente envía `POST /api/gestion/libros/{id}/ejemplares` con el JSON `{"codigo":"..."}`. El código debe ser único. Con `POST /api/gestion/ejemplares/{id}/retiro` puede retirar una copia disponible o en mantenimiento; las copias reservadas o prestadas se rechazan y las retiradas conservan su historial. Estas solicitudes también requieren CSRF.

El gerente puede consultar las copias, incluidas las retiradas, mediante `GET /api/gestion/libros/{id}/ejemplares`. La respuesta admite `pagina` y `tamano` y devuelve el total para facilitar la navegación.

Para añadir o reemplazar la foto de una copia, el gerente envía `PUT /api/gestion/ejemplares/{id}/foto` como `multipart/form-data`, con un campo `archivo` y el token CSRF. La API acepta imágenes JPEG o PNG válidas de hasta 2 MB y 16 megapíxeles. La foto se consulta con `GET` en la misma ruta; ambos accesos requieren el rol de gerente.

<details>
<summary>Configuración y recarga durante el desarrollo</summary>

Para personalizar el puerto o la conexión, copia `.env.example` a `.env`. Si cambias las credenciales después de inicializar el volumen de PostgreSQL, actualiza también el usuario de la base existente.

Usa `docker compose up --build --watch` para sincronizar los cambios de Angular y reconstruir el backend al guardar. `docker compose down` detiene el entorno y conserva el volumen de datos.

</details>

## Flujo de ramas

```mermaid
flowchart LR
    subgraph Trabajo["Trabajo por historia"]
        W["feature / fix / chore / refactor"] --> P["PR de la historia"]
    end
    subgraph Integracion["Integración"]
        D["develop"] --> R["PR de versión"]
    end
    subgraph Estable["Versión estable"]
        M["main"]
    end
    D -.->|crear rama| W
    P --> D
    R --> M
    classDef trabajo fill:#f3e4d5,stroke:#a48166,color:#492638;
    classDef integracion fill:#e6ecdd,stroke:#738b64,color:#293a24;
    classDef estable fill:#eee2ea,stroke:#927288,color:#492638;
    class W,P trabajo;
    class D,R integracion;
    class M estable;
```

`develop` nació de `main`. Las ramas de trabajo salen de `develop` y vuelven a ella mediante PR. Cuando el conjunto de cambios está listo, el PR de `develop` a `main` actualiza la versión estable.

## Integración continua

El [workflow](.github/workflows/ci.yml) se ejecuta en los PR y pushes a `develop` y `main`, y puede lanzarse manualmente. Primero inspecciona el cambio completo del PR o del push y valida los mensajes de los commits nuevos.

| Archivos modificados | Comprobaciones |
| --- | --- |
| Solo `frontend/` | Pruebas y compilación Angular. |
| Solo `backend/` | Maven `verify` con PostgreSQL. |
| Ambos componentes, configuración compartida o ejecución manual | Backend y frontend. |
| Solo documentación o plantillas de contribución | Validación de commits y resumen. |

El tipo de commit indica la intención del cambio. Por ejemplo, `fix(catalogo): corregir el filtro por autor` activa Angular si solo toca `frontend/`. Si también toca la API, se ejecutan ambos componentes.

**Conventional Commits.** El CI verifica el formato `tipo(alcance): descripción` con alcance opcional y admite `!` para cambios incompatibles. Evalúa cada commit nuevo del rango y omite los commits de merge. Al fusionar con squash, usa un título convencional. El español y el uso del infinitivo se revisan en el PR. [Commits Convencionales](https://www.conventionalcommits.org/es/v1.0.0/)

**CI Summary.** La pestaña **Summary** muestra cuántos archivos y commits se revisaron y el estado de cada comprobación. El check falla si una tarea requerida falla o se omite por error. En los PR a `main` también exige que el origen sea `develop` del mismo repositorio. Para exigirlo antes de fusionar, configura **CI Summary** como check obligatorio en la protección de la rama.

<details>
<summary>Comandos de verificación local</summary>

- En `frontend/` con Node 24.20.0, ejecuta `npm ci`, `npm run test -- --watch=false` y `npm run build`.
- En `backend/` con Java 21 y una base PostgreSQL de prueba llamada `entre_estantes_test`, configura las variables `SPRING_DATASOURCE_*` y ejecuta `sh mvnw -B -ntp verify` o `.\mvnw.cmd -B -ntp verify` en PowerShell.

</details>

## Guías del repositorio

- [Guía de contribución](CONTRIBUTING.md)
- [Código de conducta](CODE_OF_CONDUCT.md)
- [Política de seguridad](SECURITY.md)

Licencia [MIT](LICENSE).
