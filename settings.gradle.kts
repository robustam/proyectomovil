rootProject.name = "red-patrimonial-backend"

include(
    "comun",        // librería compartida: seguridad JWT, errores, Swagger, mensajes (es/en)
    "ms-usuarios",  // puerto 8081 - usuarios, roles, login (emite el token JWT) y permisos por nodo
    "ms-nodos",     // puerto 8082 - fichas patrimoniales, horarios y multimedia
    "ms-eventos",   // puerto 8083 - oferta cultural/litúrgica e inscripciones
    "ms-rutas",     // puerto 8084 - rutas, salidas pedagógicas y guías
    "ms-avisos"     // puerto 8085 - avisos comunitarios en tiempo real
)
