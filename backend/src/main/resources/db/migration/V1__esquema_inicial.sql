-- =====================================================================
-- CloudSpend Sentinel - V1: esquema inicial
-- Motor objetivo: PostgreSQL 14+ (NO se ejecutó aún contra una instancia real)
-- Convenciones:
--   * Dinero: NUMERIC(12,2) en USD  -> BigDecimal en Java
--   * Fechas de gasto/métrica: DATE (un registro por recurso por día)
--   * Periodo de presupuesto: DATE con día 1 del mes (ej. 2026-03-01)
--   * Estados y tipos: VARCHAR + CHECK (más simple que ENUM para Flyway/JPA)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. servicios_cloud: catálogo fijo (EC2, RDS, S3, CLOUDFRONT)
-- ---------------------------------------------------------------------
CREATE TABLE servicios_cloud (
    id                 INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo             VARCHAR(20)  NOT NULL,
    nombre             VARCHAR(100) NOT NULL,
    categoria          VARCHAR(30)  NOT NULL,
    mide_utilizacion   BOOLEAN      NOT NULL DEFAULT FALSE,  -- TRUE: tiene CPU/memoria (EC2, RDS)
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_servicios_codigo UNIQUE (codigo),
    CONSTRAINT ck_servicios_categoria CHECK
        (categoria IN ('COMPUTO', 'BASE_DE_DATOS', 'ALMACENAMIENTO', 'RED_CDN'))
);

-- ---------------------------------------------------------------------
-- 2. recursos_cloud: instancias / buckets / distribuciones concretas
-- ---------------------------------------------------------------------
CREATE TABLE recursos_cloud (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    servicio_id           INT          NOT NULL,
    identificador         VARCHAR(100) NOT NULL,   -- id "AWS": i-..., db-..., nombre de bucket, id de distribución
    nombre                VARCHAR(100) NOT NULL,   -- nombre legible
    tipo_instancia        VARCHAR(50),             -- m5.large, db.r5.large... (NULL en S3/CloudFront)
    region                VARCHAR(30)  NOT NULL DEFAULT 'us-east-1',
    entorno               VARCHAR(10)  NOT NULL DEFAULT 'PROD',
    activo                BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_recursos_servicio FOREIGN KEY (servicio_id) REFERENCES servicios_cloud (id),
    CONSTRAINT uq_recursos_servicio_identificador UNIQUE (servicio_id, identificador),
    CONSTRAINT ck_recursos_entorno CHECK (entorno IN ('PROD', 'DEV', 'TEST'))
);
CREATE INDEX ix_recursos_servicio ON recursos_cloud (servicio_id);

-- ---------------------------------------------------------------------
-- 3. gastos_cloud: costo diario por recurso (clave del UPSERT de importación)
-- ---------------------------------------------------------------------
CREATE TABLE gastos_cloud (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recurso_id     BIGINT        NOT NULL,
    fecha          DATE          NOT NULL,
    costo_usd      NUMERIC(12,2) NOT NULL,
    cantidad_uso   NUMERIC(14,3),                  -- horas (EC2/RDS), GB almacenados (S3), GB transferidos (CloudFront)
    unidad_uso     VARCHAR(10),                    -- 'HORAS' | 'GB'
    creado_en      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_gastos_recurso FOREIGN KEY (recurso_id) REFERENCES recursos_cloud (id),
    CONSTRAINT uq_gastos_recurso_fecha UNIQUE (recurso_id, fecha),
    CONSTRAINT ck_gastos_costo CHECK (costo_usd >= 0),
    CONSTRAINT ck_gastos_cantidad CHECK (cantidad_uso IS NULL OR cantidad_uso >= 0),
    CONSTRAINT ck_gastos_unidad CHECK (unidad_uso IS NULL OR unidad_uso IN ('HORAS', 'GB'))
);
-- El UNIQUE (recurso_id, fecha) ya indexa búsquedas por recurso + rango de fechas.
-- Este índice cubre agregados por fecha para todos los recursos (dashboard):
CREATE INDEX ix_gastos_fecha ON gastos_cloud (fecha);

-- ---------------------------------------------------------------------
-- 4. presupuestos: monto mensual por servicio
-- ---------------------------------------------------------------------
CREATE TABLE presupuestos (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    servicio_id    INT           NOT NULL,
    periodo        DATE          NOT NULL,         -- siempre día 1 del mes
    monto_usd      NUMERIC(12,2) NOT NULL,
    creado_en      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_presupuestos_servicio FOREIGN KEY (servicio_id) REFERENCES servicios_cloud (id),
    CONSTRAINT uq_presupuestos_servicio_periodo UNIQUE (servicio_id, periodo),
    CONSTRAINT ck_presupuestos_monto CHECK (monto_usd > 0),
    CONSTRAINT ck_presupuestos_periodo CHECK (EXTRACT(DAY FROM periodo) = 1)
);

-- ---------------------------------------------------------------------
-- 5. metricas_utilizacion: CPU / memoria diaria por recurso (solo EC2 y RDS)
-- ---------------------------------------------------------------------
CREATE TABLE metricas_utilizacion (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recurso_id            BIGINT       NOT NULL,
    fecha                 DATE         NOT NULL,
    cpu_promedio_pct      NUMERIC(5,2) NOT NULL,
    memoria_promedio_pct  NUMERIC(5,2) NOT NULL,
    creado_en             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actualizado_en        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_metricas_recurso FOREIGN KEY (recurso_id) REFERENCES recursos_cloud (id),
    CONSTRAINT uq_metricas_recurso_fecha UNIQUE (recurso_id, fecha),
    CONSTRAINT ck_metricas_cpu CHECK (cpu_promedio_pct BETWEEN 0 AND 100),
    CONSTRAINT ck_metricas_memoria CHECK (memoria_promedio_pct BETWEEN 0 AND 100)
);

-- ---------------------------------------------------------------------
-- 6. alertas: anomalías de costo y alertas de presupuesto (con datos para explicarlas)
-- ---------------------------------------------------------------------
CREATE TABLE alertas (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    servicio_id      INT           NOT NULL,
    recurso_id       BIGINT,                       -- NULL si la alerta es a nivel de servicio (ej. presupuesto)
    tipo             VARCHAR(30)   NOT NULL,
    severidad        VARCHAR(10)   NOT NULL,
    estado           VARCHAR(12)   NOT NULL DEFAULT 'NUEVA',
    fecha_evento     DATE          NOT NULL,       -- día de la anomalía o fecha de corte de la evaluación
    valor_observado  NUMERIC(14,2) NOT NULL,       -- costo real (USD) o gasto acumulado
    valor_esperado   NUMERIC(14,2) NOT NULL,       -- media histórica (USD), presupuesto o proyección de referencia
    z_score          NUMERIC(8,3),                 -- NULL si no aplica
    variacion_pct    NUMERIC(9,2),                 -- NULL si no aplica
    descripcion      TEXT          NOT NULL,
    detectada_en     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizada_en   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_alertas_servicio FOREIGN KEY (servicio_id) REFERENCES servicios_cloud (id),
    CONSTRAINT fk_alertas_recurso  FOREIGN KEY (recurso_id)  REFERENCES recursos_cloud (id),
    CONSTRAINT ck_alertas_tipo CHECK
        (tipo IN ('ANOMALIA_COSTO', 'PROYECCION_PRESUPUESTO', 'PRESUPUESTO_EXCEDIDO')),
    CONSTRAINT ck_alertas_severidad CHECK (severidad IN ('BAJA', 'MEDIA', 'ALTA')),
    CONSTRAINT ck_alertas_estado CHECK (estado IN ('NUEVA', 'REVISADA', 'DESCARTADA'))
);
-- Idempotencia del análisis: una alerta por (tipo, servicio, recurso, día).
-- COALESCE permite tratar recurso_id NULL como un valor único.
CREATE UNIQUE INDEX ux_alertas_evento
    ON alertas (tipo, servicio_id, COALESCE(recurso_id, 0), fecha_evento);
CREATE INDEX ix_alertas_estado_fecha ON alertas (estado, fecha_evento DESC);
CREATE INDEX ix_alertas_servicio ON alertas (servicio_id);

-- ---------------------------------------------------------------------
-- 7. recomendaciones: sugerencias informativas de optimización por recurso
-- ---------------------------------------------------------------------
CREATE TABLE recomendaciones (
    id                          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recurso_id                  BIGINT        NOT NULL,
    tipo                        VARCHAR(30)   NOT NULL,
    prioridad                   VARCHAR(10)   NOT NULL,
    estado                      VARCHAR(12)   NOT NULL DEFAULT 'PENDIENTE',
    titulo                      VARCHAR(150)  NOT NULL,
    descripcion                 TEXT          NOT NULL,
    ahorro_mensual_estimado_usd NUMERIC(12,2) NOT NULL DEFAULT 0,
    fecha_analisis              DATE          NOT NULL,
    generada_en                 TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizada_en              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_recomendaciones_recurso FOREIGN KEY (recurso_id) REFERENCES recursos_cloud (id),
    CONSTRAINT ck_recomendaciones_tipo CHECK
        (tipo IN ('INFRAUTILIZACION', 'REDIMENSIONAMIENTO', 'CICLO_VIDA_ALMACENAMIENTO', 'CONSUMO_EXCESIVO')),
    CONSTRAINT ck_recomendaciones_prioridad CHECK (prioridad IN ('BAJA', 'MEDIA', 'ALTA')),
    CONSTRAINT ck_recomendaciones_estado CHECK (estado IN ('PENDIENTE', 'APLICADA', 'DESCARTADA')),
    CONSTRAINT ck_recomendaciones_ahorro CHECK (ahorro_mensual_estimado_usd >= 0)
);
-- Idempotencia: como máximo UNA recomendación PENDIENTE por (recurso, tipo).
-- Al reanalizar se actualiza esa fila en lugar de duplicarla.
CREATE UNIQUE INDEX ux_recomendaciones_pendiente
    ON recomendaciones (recurso_id, tipo)
    WHERE estado = 'PENDIENTE';
CREATE INDEX ix_recomendaciones_estado ON recomendaciones (estado);
