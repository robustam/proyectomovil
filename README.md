# Red Patrimonial · Backend (microservicios Spring Boot + Kotlin + MySQL)

Backend de la Red Patrimonial del Arzobispado de Santiago. Son **5 microservicios independientes** y una librería común. Cada servicio tiene su propio puerto y **su propia base de datos MySQL**, según el patrón "una base por microservicio".

| Módulo | Puerto | Base MySQL | Responsabilidad |
|---|---|---|---|
| `comun` | – | – | Librería compartida: seguridad JWT, errores, Swagger y mensajes en español e inglés |
| `ms-usuarios` | 8081 | `red_usuarios` | Registro, login (BCrypt + **token JWT**), roles y templo asignado a cada encargado |
| `ms-nodos` | 8082 | `red_nodos` | Fichas patrimoniales, estado en tiempo real, horarios excepcionales, galería e indicadores |
| `ms-eventos` | 8083 | `red_eventos` | Agenda cultural y litúrgica, inscripciones con código QR y control de entrada |
| `ms-rutas` | 8084 | `red_rutas` | Rutas (distancia y tiempo), guías, disponibilidad y salidas pedagógicas |
| `ms-avisos` | 8085 | `red_avisos` | Avisos comunitarios en tiempo real y reportes |

## Requisitos (sin Docker)
- JDK 17 o superior
- MySQL 8 instalado en el computador ([MySQL Community Server](https://dev.mysql.com/downloads/mysql/) en Windows/macOS, o `sudo apt install mysql-server` en Linux), corriendo en `localhost:3306`
- IntelliJ IDEA (recomendado) o la terminal. Gradle se descarga solo con el wrapper.

## 1. Preparar la base de datos MySQL (solo la primera vez)
```bash
mysql -u root -p < database/00_crear_bases.sql
```
Crea las 5 bases y el usuario `red_patrimonial` (clave `red_patrimonial_2026`). Las tablas las crea cada microservicio al iniciar (`ddl-auto=update`). El esquema completo está documentado en `database/01_esquema.sql`.

> Si prefieres usar directamente tu usuario `root`, sáltate este paso y define `DB_USUARIO=root` y `DB_CLAVE=<tu clave>` antes de iniciar los servicios; las bases se crean solas (`createDatabaseIfNotExist=true`).

## 2. Ejecutar los microservicios
**Todo con un solo comando** (compila y levanta los 5):
```bash
./iniciar-backend.sh        # Linux / macOS  (Ctrl+C detiene todo; registros en logs/)
iniciar-backend.bat         # Windows        (abre una ventana por servicio)
```

**Con IntelliJ:** abre la carpeta `RedPatrimonialBackend`, espera que Gradle sincronice y ejecuta (▶) `MsUsuariosApplication`, `MsNodosApplication`, `MsEventosApplication`, `MsRutasApplication` y `MsAvisosApplication`.

**Con la terminal** (una terminal por servicio):
```bash
./gradlew :ms-usuarios:bootRun
./gradlew :ms-nodos:bootRun
./gradlew :ms-eventos:bootRun
./gradlew :ms-rutas:bootRun
./gradlew :ms-avisos:bootRun
```
En Windows usa `gradlew.bat`.

Pruebas automáticas: `./gradlew test` (usan H2 en memoria, no necesitan MySQL)

## 3. Probar la API con Swagger
- `http://localhost:8081/swagger-ui.html` … `http://localhost:8085/swagger-ui.html`
- Las consultas públicas (mapa, fichas, eventos, rutas, avisos) funcionan sin token.
- Para las rutas protegidas:
  1. En ms-usuarios ejecuta `POST /api/auth/login` con `{"email":"admin@demo.cl","password":"demo1234"}`.
  2. Copia el campo `token`.
  3. En el Swagger de cualquier servicio toca **Authorize** y pega el token.
- Envía la cabecera `Accept-Language: en` para recibir los mensajes de error en inglés.

### Cuentas de demostración (clave `demo1234`)
Se crean solo si `APP_DATOS_INICIALES=true`, que es el valor por defecto. **En producción ponlo en `false`.**

| Correo | Rol |
|---|---|
| turista@demo.cl | TURISTA |
| profesor@demo.cl | PROFESOR |
| guia@demo.cl | GUIA |
| encargado@demo.cl | ENCARGADO (administra el nodo 1, la Catedral) |
| admin@demo.cl | ADMIN |

## Seguridad
- **Token JWT (HS256)**: ms-usuarios lo firma en el login y los demás servicios lo validan con el mismo secreto (`JWT_SECRETO`, mínimo 32 caracteres). Vence en 8 horas (`JWT_MINUTOS`).
- **Permisos por rol y por dueño**: por ejemplo, solo el ENCARGADO de un templo puede cambiar su estado o publicar avisos en él. El usuario siempre se toma del token, nunca de lo que envía el cliente en el cuerpo de la petición.
- Contraseñas con **BCrypt** (8 a 72 caracteres). El login se bloquea 15 minutos tras 5 intentos fallidos.
- Las respuestas de error no exponen detalles internos. Swagger se puede apagar con `SWAGGER_HABILITADO=false`.

## Variables de entorno
| Variable | Por defecto | Uso |
|---|---|---|
| `DB_HOST` / `DB_PORT` | localhost / 3306 | Servidor MySQL |
| `DB_USUARIO` / `DB_CLAVE` | red_patrimonial / red_patrimonial_2026 | Usuario de la aplicación |
| `JWT_SECRETO` | (valor de desarrollo) | **Cámbialo en producción**; debe ser el mismo en los 5 servicios |
| `JWT_MINUTOS` | 480 | Duración de la sesión |
| `APP_DATOS_INICIALES` | true | Carga los datos de demostración |
| `SWAGGER_HABILITADO` | true | Muestra u oculta Swagger |
| `JPA_DDL` | update | Usa `validate` si creas el esquema a mano |

## Endpoints principales
```
POST /api/auth/login        POST /api/auth/registro        GET /api/auth/yo   (token)
GET  /api/nodos?q=&tipo=&comuna=&soloAbiertos=             GET /api/nodos/{id}
PUT  /api/nodos/{id}/estado            (ENCARGADO del templo / ADMIN)
POST /api/nodos/{id}/horarios-excepcionales                 POST /api/nodos/{id}/recursos
GET  /api/eventos?idNodo=   GET /api/categorias-evento       POST /api/eventos/{id}/inscripciones
PUT  /api/inscripciones/codigo/{codigo}/validar             (GUIA / ENCARGADO / ADMIN)
GET  /api/rutas   POST /api/rutas   GET /api/salidas         POST /api/salidas (PROFESOR)
GET  /api/avisos  POST /api/avisos  POST /api/avisos/{id}/reportes
```
