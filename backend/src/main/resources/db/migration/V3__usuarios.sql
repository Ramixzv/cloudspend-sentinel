-- CloudSpend Sentinel - V3: cuentas de usuario (fase 1 del login)
CREATE TABLE usuarios (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre      VARCHAR(100) NOT NULL,
    correo      VARCHAR(150) NOT NULL,   -- siempre en minúsculas
    clave_hash  VARCHAR(100) NOT NULL,   -- BCrypt; nunca se guarda la contraseña
    activo      BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_usuarios_correo UNIQUE (correo)
);
