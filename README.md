# Red Patrimonial · App móvil (Kotlin + Jetpack Compose)

App Android del MVP para la Red Patrimonial del Arzobispado de Santiago (DSY1105).

## Cómo ejecutarla
1. Levanta MySQL y los 5 microservicios de `RedPatrimonialBackend` (ver su README). La app **ya no trae datos de prueba**: todo viene del backend.
2. Abre esta carpeta en Android Studio y ejecuta la app en un **emulador**. En debug se conecta a `http://10.0.2.2:8081…8085`, que en el emulador es el `localhost` del computador.
3. **En un celular físico:** en `gradle.properties` cambia `api.host=` por la IP del computador (por ejemplo `192.168.1.15`). Agrega esa misma IP en `app/src/debug/res/xml/network_security_config.xml` y conecta ambos equipos a la misma red Wi-Fi.
4. **Versión release:** solo usa HTTPS, con el dominio de `api.hostRelease` en `gradle.properties`.

Si el servidor no responde, la app muestra "Sin conexión con el servidor" y no inventa datos.

Cuentas de demostración del backend (clave `demo1234`): `turista@demo.cl`, `profesor@demo.cl`, `guia@demo.cl`, `encargado@demo.cl`, `admin@demo.cl`. También puedes entrar como invitado.

## Sesión y seguridad
- El login devuelve un **token JWT**, que se envía en cada petición (`Authorization: Bearer …`).
- La sesión queda guardada en el almacenamiento privado del teléfono, así que no hay que volver a iniciar sesión al abrir la app. Vence en 8 horas y se renueva al abrir la app.
- Si el token vence, la app vuelve sola al login. El token no se incluye en los respaldos (`allowBackup=false`).
- HTTP sin cifrar solo en debug y solo hacia el computador local. El Logcat de red solo se activa en debug y no muestra el token.

## Idiomas (español / inglés)
- Todos los textos están en `res/values/strings.xml` (español, por defecto) y `res/values-en/strings.xml` (inglés).
- El idioma se cambia con el botón **ES/EN** en el login o en **Perfil → Configuración**. En Android 13 o superior también se puede cambiar en *Ajustes → Apps → Red Patrimonial → Idioma*.
- La app envía `Accept-Language`, así que los mensajes del backend (por ejemplo "No hay cupos suficientes") también llegan en el idioma elegido.
- Para agregar un idioma, crea `values-xx/strings.xml` con las mismas claves y agrégalo en `res/xml/locales_config.xml` y en `localeFilters` de `app/build.gradle.kts`.

## Arquitectura (MVVM + Navigation)
```
data/
  model/        Modelos (los mismos campos que el JSON del backend)
  remote/       Retrofit: URLs desde BuildConfig, token y idioma en cada petición
  repository/   Repositorios: llaman a la API y convierten los errores en mensajes claros
  local/        Room (favoritos) y SesionStore (token JWT)
viewmodel/      AuthVM, NodoVM, EventoVM, RutaVM, SalidaVM, GuiaVM, AvisoVM (StateFlow + UiTexto traducible)
navigation/     AppScreens (rutas) y AppNavigation (barra inferior según el rol)
ui/screens/     Pantallas en Compose
ui/components/  Componentes reutilizables, etiquetas traducidas, selector de idioma, mapa y QR
util/           Formatos de fecha, idioma, UiTexto y cálculo de rutas
```
Flujo: **Pantalla → ViewModel → Repositorio → Retrofit → Microservicio**.

## Navegación según el rol
| Rol | Barra inferior |
|---|---|
| Invitado / Turista | Mapa · Buscar · Rutas · Avisos · Perfil |
| Profesor | Mapa · Salidas · Rutas · Avisos · Perfil |
| Guía | Mi panel · Mapa · Avisos · Perfil |
| Encargado de templo | Mi templo · Mapa · Avisos · Perfil |
| Administrador | Panel · Mapa · Avisos · Perfil |

## Pantallas y casos de uso
| Pantalla | Casos de uso |
|---|---|
| Login, Registro (con elección de perfil), Recuperar contraseña | Acceso |
| Mapa (inicio) | CU01, CU04 |
| Explorar (filtros por tipo, comuna y "abiertos ahora") | CU02 |
| Ficha patrimonial (Historia / Horarios / Galería / Eventos) | CU03 |
| Agenda cultural y Ticket QR | CU05 |
| Rutas, Detalle de ruta, Crear ruta (con distancia y tiempo calculados) | CU06, CU09 |
| Avisos en vivo (filtros y reportes) | CU14 |
| Perfil (entradas QR, rutas, favoritos) | — |
| Salidas pedagógicas y Nueva salida (asistente de 3 pasos) | CU07, CU08 |
| Panel del guía y Disponibilidad | CU16, CU17, CU18 |
| Mi templo: estado en tiempo real, horarios excepcionales, publicar evento, publicar aviso, solicitudes, editar ficha y galería | CU04, CU10–CU15 |
| Panel de administración (indicadores y permisos por nodo) | CU20, CU21 |

## Pendiente para próximas versiones
- **Mapa real:** reemplazar el mapa esquemático por Google Maps u osmdroid y activar la navegación paso a paso con GPS.
- **Cámara en la galería:** subir fotos desde el teléfono. Hoy los recursos se registran con una dirección https://.
- **Recuperar contraseña:** requiere configurar el envío de correos (SMTP) en ms-usuarios. Hoy la pantalla solo valida el correo.
