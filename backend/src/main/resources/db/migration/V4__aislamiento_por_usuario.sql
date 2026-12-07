-- =====================================================================
-- CloudSpend Sentinel - V4: datos separados por usuario (fase 2 del login)
-- Cada recurso, presupuesto y alerta pertenece a un usuario. Los gastos, las métricas y las
-- recomendaciones quedan ligados al usuario a través de su recurso.
-- OJO: los datos de demostración que existían (no tenían dueño) se BORRAN; cada usuario
-- debe importar los suyos desde la pantalla "Importar datos".
-- =====================================================================
TRUNCATE TABLE alertas, recomendaciones, metricas_utilizacion, gastos_cloud, presupuestos, recursos_cloud RESTART IDENTITY;

-- recursos: el identificador ahora es único POR USUARIO
ALTER TABLE recursos_cloud ADD COLUMN usuario_id BIGINT NOT NULL;
ALTER TABLE recursos_cloud ADD CONSTRAINT fk_recursos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id);
ALTER TABLE recursos_cloud DROP CONSTRAINT uq_recursos_servicio_identificador;
ALTER TABLE recursos_cloud ADD CONSTRAINT uq_recursos_usuario_servicio_identificador UNIQUE (usuario_id, servicio_id, identificador);
CREATE INDEX ix_recursos_usuario ON recursos_cloud (usuario_id);

-- presupuestos: un presupuesto por usuario, servicio y mes
ALTER TABLE presupuestos ADD COLUMN usuario_id BIGINT NOT NULL;
ALTER TABLE presupuestos ADD CONSTRAINT fk_presupuestos_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id);
ALTER TABLE presupuestos DROP CONSTRAINT uq_presupuestos_servicio_periodo;
ALTER TABLE presupuestos ADD CONSTRAINT uq_presupuestos_usuario_servicio_periodo UNIQUE (usuario_id, servicio_id, periodo);
CREATE INDEX ix_presupuestos_usuario ON presupuestos (usuario_id);

-- alertas: el usuario se guarda directamente porque las de presupuesto no tienen recurso
ALTER TABLE alertas ADD COLUMN usuario_id BIGINT NOT NULL;
ALTER TABLE alertas ADD CONSTRAINT fk_alertas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id);
DROP INDEX ux_alertas_evento;
CREATE UNIQUE INDEX ux_alertas_evento
    ON alertas (usuario_id, tipo, servicio_id, COALESCE(recurso_id, 0), fecha_evento);
CREATE INDEX ix_alertas_usuario ON alertas (usuario_id);
