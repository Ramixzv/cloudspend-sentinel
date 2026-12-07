"""Modelos de entrada y salida de la API. Los nombres JSON van en camelCase para coincidir con los DTO de Java."""
from datetime import date

from pydantic import BaseModel, ConfigDict
from pydantic.alias_generators import to_camel


class Base(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


# ----------------------------------------------------------------- entrada
class ServicioIn(Base):
    id: int
    codigo: str
    categoria: str
    mide_utilizacion: bool


class RecursoIn(Base):
    id: int
    servicio_id: int
    identificador: str
    nombre: str
    tipo_instancia: str | None = None
    entorno: str


class GastoIn(Base):
    recurso_id: int
    fecha: date
    costo_usd: float
    cantidad_uso: float | None = None
    unidad_uso: str | None = None


class PresupuestoIn(Base):
    servicio_id: int
    periodo: date
    monto_usd: float


class MetricaIn(Base):
    recurso_id: int
    fecha: date
    cpu_promedio_pct: float
    memoria_promedio_pct: float


class AnalisisIn(Base):
    fecha_corte: date
    desde: date | None = None
    umbrales: dict[str, float] | None = None
    servicios: list[ServicioIn]
    recursos: list[RecursoIn]
    gastos: list[GastoIn]
    presupuestos: list[PresupuestoIn] = []
    metricas: list[MetricaIn] = []


# ----------------------------------------------------------------- salida
class AlertaOut(Base):
    servicio_id: int
    recurso_id: int | None = None
    tipo: str
    severidad: str
    fecha_evento: date
    valor_observado: float
    valor_esperado: float
    z_score: float | None = None
    variacion_pct: float | None = None
    descripcion: str


class RecomendacionOut(Base):
    recurso_id: int
    tipo: str
    prioridad: str
    titulo: str
    descripcion: str
    ahorro_mensual_estimado_usd: float
    fecha_analisis: date


class ResumenOut(Base):
    fecha_corte: date
    desde: date
    filas_gastos: int
    total_alertas: int
    total_recomendaciones: int


class AnalisisOut(Base):
    resumen: ResumenOut
    alertas: list[AlertaOut]
    recomendaciones: list[RecomendacionOut]
