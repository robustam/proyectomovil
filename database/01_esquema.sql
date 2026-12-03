-- =====================================================================
-- Red Patrimonial · Esquema completo (MySQL 8, InnoDB, utf8mb4)
-- OPCIONAL: los microservicios crean/actualizan estas tablas solos al iniciar
-- (spring.jpa.hibernate.ddl-auto=update). Este script sirve como documentación
-- del modelo de datos y para crear el esquema a mano antes del primer arranque.
-- Ejecutar después de 00_crear_bases.sql.
-- =====================================================================

-- ------------------------- ms-usuarios -------------------------------
USE red_usuarios;

CREATE TABLE IF NOT EXISTS rol (
    id_rol       BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_rol   VARCHAR(50)  NOT NULL UNIQUE,
    descripcion  VARCHAR(150)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario      BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_rol          BIGINT       NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL COMMENT 'BCrypt, nunca texto plano',
    fecha_registro  DATETIME(6),
    estado          VARCHAR(30)  COMMENT 'ACTIVO | INACTIVO',
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS permiso_nodo (
    id_permiso       BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario       BIGINT NOT NULL,
    id_nodo          BIGINT NOT NULL COMMENT 'Nodo de ms-nodos (sin FK: otra base)',
    fecha_asignacion DATETIME(6),
    CONSTRAINT fk_permiso_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
) ENGINE = InnoDB;

-- Los 5 roles los crea ms-usuarios al iniciar (DatosIniciales).

-- --------------------------- ms-nodos --------------------------------
USE red_nodos;

CREATE TABLE IF NOT EXISTS region (
    id_region     BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_region VARCHAR(100)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS comuna (
    id_comuna     BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_region     BIGINT,
    nombre_comuna VARCHAR(100),
    CONSTRAINT fk_comuna_region FOREIGN KEY (id_region) REFERENCES region (id_region)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS zona_pastoral (
    id_zona     BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_zona VARCHAR(100),
    descripcion TEXT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS decanato (
    id_decanato     BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_zona         BIGINT,
    nombre_decanato VARCHAR(100),
    CONSTRAINT fk_decanato_zona FOREIGN KEY (id_zona) REFERENCES zona_pastoral (id_zona)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS tipo_nodo (
    id_tipo_nodo BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_tipo  VARCHAR(50) UNIQUE COMMENT 'TEMPLO | MUSEO | COLEGIO | ARCHIVO'
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS nodo_patrimonial (
    id_nodo               BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_tipo_nodo          BIGINT,
    id_decanato           BIGINT,
    id_comuna             BIGINT,
    nombre_oficial        VARCHAR(150),
    direccion             VARCHAR(200),
    latitud               DECIMAL(10, 6),
    longitud              DECIMAL(11, 6),
    resena_historica      TEXT,
    estilo_arquitectonico VARCHAR(100),
    fecha_construccion    INT,
    estado_operativo      VARCHAR(30) COMMENT 'ABIERTO | CERRADO | EN_CELEBRACION',
    CONSTRAINT fk_nodo_tipo     FOREIGN KEY (id_tipo_nodo) REFERENCES tipo_nodo (id_tipo_nodo),
    CONSTRAINT fk_nodo_decanato FOREIGN KEY (id_decanato)  REFERENCES decanato (id_decanato),
    CONSTRAINT fk_nodo_comuna   FOREIGN KEY (id_comuna)    REFERENCES comuna (id_comuna)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS horario_regular (
    id_horario    BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_nodo       BIGINT,
    dia_semana    INT COMMENT '1 = lunes ... 7 = domingo',
    hora_apertura TIME(6),
    hora_cierre   TIME(6),
    CONSTRAINT fk_horario_nodo FOREIGN KEY (id_nodo) REFERENCES nodo_patrimonial (id_nodo) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS horario_excepcional (
    id_horario_exc  BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_nodo         BIGINT,
    fecha           DATE,
    hora_inicio     TIME(6),
    hora_fin        TIME(6),
    motivo          VARCHAR(200),
    estado_apertura VARCHAR(30),
    CONSTRAINT fk_horario_exc_nodo FOREIGN KEY (id_nodo) REFERENCES nodo_patrimonial (id_nodo) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS recurso_multimedia (
    id_recurso        BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_nodo           BIGINT,
    tipo_recurso      VARCHAR(30) COMMENT 'IMAGEN | AUDIO | VIDEO',
    url_recurso       VARCHAR(255),
    titulo            VARCHAR(100),
    duracion_segundos INT,
    es_principal      BIT(1),
    CONSTRAINT fk_recurso_nodo FOREIGN KEY (id_nodo) REFERENCES nodo_patrimonial (id_nodo) ON DELETE CASCADE
) ENGINE = InnoDB;

-- -------------------------- ms-eventos -------------------------------
USE red_eventos;

CREATE TABLE IF NOT EXISTS categoria_evento (
    id_categoria_ev  BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_categoria VARCHAR(80) UNIQUE,
    descripcion      VARCHAR(255)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS evento_cultural (
    id_evento            BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_nodo              BIGINT COMMENT 'Nodo de ms-nodos',
    nombre_nodo          VARCHAR(150),
    latitud              DOUBLE,
    longitud             DOUBLE,
    id_categoria_ev      BIGINT,
    titulo               VARCHAR(150),
    descripcion          TEXT,
    fecha_inicio         DATETIME(6),
    fecha_fin            DATETIME(6),
    cupo_maximo          INT,
    requiere_inscripcion BIT(1),
    estado               VARCHAR(30) COMMENT 'PROGRAMADO | CANCELADO | FINALIZADO',
    id_publicador        BIGINT COMMENT 'Usuario de ms-usuarios',
    CONSTRAINT fk_evento_categoria FOREIGN KEY (id_categoria_ev) REFERENCES categoria_evento (id_categoria_ev),
    INDEX idx_evento_nodo (id_nodo),
    INDEX idx_evento_inicio (fecha_inicio)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS inscripcion_evento (
    id_inscripcion    BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_evento         BIGINT NOT NULL,
    id_usuario        BIGINT COMMENT 'Usuario de ms-usuarios',
    cantidad_personas INT,
    fecha_inscripcion DATETIME(6),
    estado_asistencia VARCHAR(30) COMMENT 'CONFIRMADA | CANCELADA | ASISTIO',
    codigo_qr         VARCHAR(100) UNIQUE,
    CONSTRAINT fk_inscripcion_evento FOREIGN KEY (id_evento) REFERENCES evento_cultural (id_evento),
    INDEX idx_inscripcion_usuario (id_usuario)
) ENGINE = InnoDB;

-- --------------------------- ms-rutas --------------------------------
USE red_rutas;

CREATE TABLE IF NOT EXISTS ruta_patrimonial (
    id_ruta             BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_creador          BIGINT COMMENT 'NULL = ruta oficial',
    nombre_ruta         VARCHAR(120),
    descripcion         TEXT,
    distancia_km        DOUBLE,
    tiempo_estimado_min INT,
    nivel_dificultad    VARCHAR(30),
    enfoque             VARCHAR(50),
    personalizada       BIT(1)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS parada_ruta (
    id_parada           BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_ruta             BIGINT,
    id_nodo             BIGINT,
    nombre_nodo         VARCHAR(150),
    latitud             DOUBLE,
    longitud            DOUBLE,
    orden_secuencia     INT,
    tiempo_sugerido_min INT,
    notas_recorrido     TEXT,
    CONSTRAINT fk_parada_ruta FOREIGN KEY (id_ruta) REFERENCES ruta_patrimonial (id_ruta) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS guia_voluntario (
    id_guia               BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario            BIGINT UNIQUE COMMENT 'Usuario de ms-usuarios',
    nombre                VARCHAR(120),
    especialidad          VARCHAR(100),
    idiomas               VARCHAR(100),
    certificacion         VARCHAR(100),
    estado_activo         BIT(1),
    calificacion          DOUBLE,
    cantidad_evaluaciones INT,
    guiados_realizados    INT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS disponibilidad_guia (
    id_disponibilidad BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_guia           BIGINT,
    fecha             DATE,
    hora_inicio       TIME(6),
    hora_fin          TIME(6),
    estado_bloque     VARCHAR(30) COMMENT 'DISPONIBLE | OCUPADO',
    CONSTRAINT fk_disponibilidad_guia FOREIGN KEY (id_guia) REFERENCES guia_voluntario (id_guia)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS objetivo_pedagogico (
    id_objetivo       BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo_curricular VARCHAR(30),
    descripcion       TEXT,
    asignatura        VARCHAR(80)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS salida_pedagogica (
    id_salida         BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_profesor_cargo BIGINT COMMENT 'Usuario de ms-usuarios',
    nombre_profesor   VARCHAR(120),
    colegio           VARCHAR(150),
    curso             VARCHAR(50),
    cantidad_alumnos  INT,
    id_ruta           BIGINT,
    fecha_programada  DATE,
    hora_inicio       TIME(6),
    estado_salida     VARCHAR(30) COMMENT 'PENDIENTE | CONFIRMADA | RECHAZADA | FINALIZADA',
    notas_guia        TEXT,
    comentario_final  TEXT,
    CONSTRAINT fk_salida_ruta FOREIGN KEY (id_ruta) REFERENCES ruta_patrimonial (id_ruta)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS detalle_objetivo_salida (
    id_salida   BIGINT NOT NULL,
    id_objetivo BIGINT NOT NULL,
    PRIMARY KEY (id_salida, id_objetivo),
    CONSTRAINT fk_detalle_salida   FOREIGN KEY (id_salida)   REFERENCES salida_pedagogica (id_salida),
    CONSTRAINT fk_detalle_objetivo FOREIGN KEY (id_objetivo) REFERENCES objetivo_pedagogico (id_objetivo)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS asignacion_guia (
    id_asignacion       BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_guia             BIGINT,
    id_salida           BIGINT UNIQUE,
    fecha_asignacion    DATETIME(6),
    estado_confirmacion VARCHAR(30) COMMENT 'PENDIENTE | ACEPTADA | REAGENDAR | FINALIZADA',
    comentario_guia     VARCHAR(255),
    CONSTRAINT fk_asignacion_guia   FOREIGN KEY (id_guia)   REFERENCES guia_voluntario (id_guia),
    CONSTRAINT fk_asignacion_salida FOREIGN KEY (id_salida) REFERENCES salida_pedagogica (id_salida)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS evaluacion_salida (
    id_evaluacion           BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_salida               BIGINT UNIQUE,
    calificacion_docente    INT,
    comentarios_pedagogicos TEXT,
    fecha_registro          DATETIME(6),
    CONSTRAINT fk_evaluacion_salida FOREIGN KEY (id_salida) REFERENCES salida_pedagogica (id_salida)
) ENGINE = InnoDB;

-- --------------------------- ms-avisos -------------------------------
USE red_avisos;

CREATE TABLE IF NOT EXISTS categoria_aviso (
    id_cat_aviso BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre_cat   VARCHAR(50) UNIQUE,
    icono        VARCHAR(50)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS aviso_comunitario (
    id_aviso          BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_nodo           BIGINT,
    nombre_nodo       VARCHAR(150),
    id_usuario        BIGINT,
    id_cat_aviso      BIGINT,
    titulo            VARCHAR(100),
    mensaje           TEXT,
    fecha_publicacion DATETIME(6),
    fecha_expiracion  DATETIME(6),
    latitud           DOUBLE,
    longitud          DOUBLE,
    estado            VARCHAR(30) COMMENT 'ACTIVO | RETIRADO | EN_REVISION',
    CONSTRAINT fk_aviso_categoria FOREIGN KEY (id_cat_aviso) REFERENCES categoria_aviso (id_cat_aviso),
    INDEX idx_aviso_publicacion (fecha_publicacion)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS reporte_aviso (
    id_reporte         BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_aviso           BIGINT,
    id_usuario_reporta BIGINT,
    motivo             VARCHAR(200),
    fecha_reporte      DATETIME(6),
    CONSTRAINT fk_reporte_aviso FOREIGN KEY (id_aviso) REFERENCES aviso_comunitario (id_aviso),
    UNIQUE KEY uk_reporte_usuario (id_aviso, id_usuario_reporta)
) ENGINE = InnoDB;
