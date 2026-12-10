# Plataforma de gestión de transporte

API REST para gestionar órdenes de transporte, conductores, asignaciones y sus documentos, construida con microservicios y autenticación JWT.

## Arquitectura

```mermaid
flowchart LR
    C[Cliente HTTP] --> A[auth-service :8083]
    C --> O[order-service :8081]
    C --> D[driver-service :8082]
    O -->|REST con JWT| D
    O -.->|JWKS| A
    D -.->|JWKS| A
    A --> ADB[(auth_db)]
    O --> ODB[(order_db)]
    D --> DDB[(driver_db)]
    O --> F[(Volumen de adjuntos)]
```

| Servicio | Responsabilidad |
| --- | --- |
| `auth-service` | Inicio de sesión, emisión de JWT RS256 y publicación de claves públicas (JWKS). |
| `order-service` | Órdenes, estados, filtros, asignaciones y archivos adjuntos. |
| `driver-service` | Registro y consulta de conductores. |

Cada servicio tiene su propia base de datos y su propio usuario en una instancia PostgreSQL. No hay llaves foráneas ni consultas entre bases.

Las asignaciones pertenecen a `order-service` para que la regla «solo se asigna una orden en estado `CREATED`» se garantice con una transacción local y un bloqueo de la orden.

## Tecnologías

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Data JPA, PostgreSQL 17, Flyway, Spring Security (Resource Server), MapStruct 1.6.3, Springdoc 2.9.0, JUnit 5, Mockito, Maven y Docker Compose.

Con Spring Boot 3, las anotaciones de validación pertenecen a `jakarta.validation` en lugar de `javax.validation`.

## Requisitos

- Para ejecutar: Docker con Docker Compose y los puertos 8081, 8082 y 8083 libres.
- Para ejecutar las pruebas fuera de Docker: JDK 21.

## Puesta en marcha

```bash
git clone https://github.com/EdgarEmanuelOlayorRemedios/ejercicio-practico.git
cd ejercicio-practico
docker compose up --build -d
docker compose ps
```

No hace falta crear un `.env` ni generar claves. El sistema está listo cuando los cuatro contenedores aparecen como `healthy`. La primera construcción descarga dependencias y tarda varios minutos.

| Servicio | URL | Swagger |
| --- | --- | --- |
| Auth | http://localhost:8083 | http://localhost:8083/swagger-ui.html |
| Orders | http://localhost:8081 | http://localhost:8081/swagger-ui.html |
| Drivers | http://localhost:8082 | http://localhost:8082/swagger-ui.html |

## Autenticación

Usuario de demostración, solo para uso local: `demo` / `demo-local-only`.

```bash
curl -s -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"demo-local-only"}' \
  http://localhost:8083/api/v1/auth/login
```

El valor `accessToken` se envía como `Authorization: Bearer <token>` y vence a los 15 minutos. En Swagger se introduce con el botón **Authorize**.

La clave de firma se genera en memoria al arrancar `auth-service`: tras reiniciarlo hay que iniciar sesión de nuevo.

Las contraseñas y el usuario demo se pueden cambiar con un archivo `.env`; ver [`.env.example`](.env.example). Las contraseñas de base de datos y el usuario demo solo se crean la primera vez, con la base vacía.

## Endpoints

| Método | Ruta | Éxito |
| --- | --- | --- |
| POST | `/api/v1/auth/login` | 200 |
| GET | `/.well-known/jwks.json` | 200 |
| POST | `/api/v1/drivers` | 201 |
| GET | `/api/v1/drivers` (solo activos) | 200 |
| GET | `/api/v1/drivers/{id}` | 200 |
| POST | `/api/v1/orders` | 201 |
| GET | `/api/v1/orders/{id}` | 200 |
| GET | `/api/v1/orders` | 200 |
| PATCH | `/api/v1/orders/{id}/status` | 200 |
| POST | `/api/v1/orders/{id}/assignment` | 201 |
| GET | `/api/v1/orders/{id}/assignment` | 200 |
| POST | `/api/v1/assignments/{id}/attachments` (`multipart/form-data`, parte `file`) | 201 |
| GET | `/api/v1/assignments/{id}/attachments` | 200 |

### Filtros del listado de órdenes

```
GET /api/v1/orders?status=CREATED&origin=Puebla&page=0&size=20&sort=createdAt,desc
```

| Parámetro | Comportamiento |
| --- | --- |
| `status` | Estado exacto. |
| `origin`, `destination` | Coincidencia parcial sin distinguir mayúsculas. |
| `createdFrom`, `createdTo` | Fechas ISO-8601; inicio inclusivo y fin exclusivo. |
| `page`, `size` | Página desde 0; tamaño de 1 a 100, 20 por defecto. |
| `sort` | `createdAt`, `updatedAt`, `status`, `origin` o `destination`, con `asc` o `desc`. |

## Flujo de prueba

El archivo [`requests/flow.http`](requests/flow.http) recorre el flujo completo: login, conductores, orden, asignación, carga de PDF e imagen, cambios de estado y filtros, además de casos de error. Se ejecuta con el cliente HTTP de IntelliJ IDEA mediante **Run all requests in file**, con el sistema levantado. Cada ejecución crea datos nuevos.

## Reglas de negocio

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> IN_TRANSIT: con conductor asignado
    CREATED --> CANCELLED
    IN_TRANSIT --> DELIVERED
```

- `DELIVERED` y `CANCELLED` son estados finales.
- Repetir el estado actual responde 200 sin modificar la orden.
- Solo se asigna un conductor activo a una orden en estado `CREATED`, con una única asignación por orden.
- La licencia de cada conductor es única.
- Se admiten PDF, PNG y JPG/JPEG de hasta 10 MiB. Se comprueban la extensión y la firma binaria.
- Los adjuntos no son obligatorios para transportar ni entregar, y no se aceptan en órdenes canceladas.

## Errores

Las respuestas usan `application/problem+json` con un campo `code`.

| HTTP | Ejemplos |
| --- | --- |
| 400 | Datos, parámetros o archivo inválidos. |
| 401 | Token ausente, alterado, vencido o con emisor o audiencia incorrectos. |
| 404 | Orden, conductor o asignación inexistente. |
| 409 | Transición inválida, conductor inactivo, asignación o licencia duplicada. |
| 413 | Archivo o petición demasiado grande. |
| 415 | Formato no admitido. |
| 502 / 503 / 504 | Respuesta inválida, servicio inaccesible o tiempo agotado al consultar `driver-service`. |

## Pruebas

```bash
./mvnw clean test
```

Son pruebas unitarias y de la capa web; no requieren Docker ni servicios externos. En Windows se usa `mvnw.cmd`.

## Decisiones técnicas

- **Comunicación síncrona** con `RestClient` y `@HttpExchange`, con tiempo de conexión de 1 s y de lectura de 2 s. El token del usuario se propaga a `driver-service`.
- **Sin transacciones abiertas durante llamadas remotas:** se consulta al conductor y después se revalida la orden bajo bloqueo antes de guardar la asignación.
- **JWT validado localmente** en cada servicio con las claves públicas del JWKS, comprobando firma, vigencia, emisor y audiencia.
- **Archivos en un volumen privado** y metadatos en PostgreSQL. Si falla el guardado de los metadatos, el archivo se elimina.
- **Flyway** gestiona el esquema e Hibernate solo lo valida.
- **Logs estructurados** en formato ECS (JSON).

## Limitaciones

- El comportamiento ante peticiones concurrentes (dos asignaciones a la vez, o asignar mientras se cancela) está protegido por bloqueo y restricción única, pero no tiene pruebas automatizadas.
- No hay identificador de correlación entre servicios.
- La clave de firma no es persistente ni rotativa; no hay refresh tokens, roles ni límite de intentos de inicio de sesión.
- Justo después de detener `driver-service`, una asignación puede responder 504 en lugar de 503 mientras se conserva su dirección en caché. La resolución DNS no está cubierta por los tiempos de espera.
- Una caída abrupta durante una carga puede dejar un archivo sin metadatos.
- No hay descarga de adjuntos ni pruebas de integración con Testcontainers.
- La configuración es de demostración local: sin TLS ni gestión de secretos.

## Operación

```bash
docker compose logs -f order-service
docker compose down
```

`docker compose down` conserva los datos. `docker compose down -v` **borra la base de datos y los archivos subidos**.

PostgreSQL no se publica fuera de Docker. Para acceder a él durante el desarrollo:

```bash
docker compose -f compose.yml -f compose.dev.yml up -d postgres
```
