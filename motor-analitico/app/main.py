"""API del motor analítico (FastAPI). Sin estado: no guarda nada, solo analiza lo que recibe."""
from fastapi import FastAPI, HTTPException

from app.analisis import Umbrales, analizar
from app.modelos import AnalisisIn, AnalisisOut

app = FastAPI(
    title="CloudSpend Sentinel - Motor analítico",
    version="1.0.0",
    description="Detecta anomalías de costo, evalúa presupuestos y genera recomendaciones de optimización.",
)


@app.get("/health")
def salud():
    return {"estado": "ok"}


@app.post("/analyze", response_model=AnalisisOut)
def analizar_costos(entrada: AnalisisIn):
    try:
        umbrales = Umbrales.desde_dict(entrada.umbrales)
    except (ValueError, TypeError) as error:
        raise HTTPException(status_code=422, detail=f"Umbrales no válidos: {error}")

    return analizar(
        servicios=[s.model_dump() for s in entrada.servicios],
        recursos=[r.model_dump() for r in entrada.recursos],
        gastos=[g.model_dump() for g in entrada.gastos],
        presupuestos=[p.model_dump() for p in entrada.presupuestos],
        metricas=[m.model_dump() for m in entrada.metricas],
        fecha_corte=entrada.fecha_corte,
        desde=entrada.desde,
        umbrales=umbrales,
    )
