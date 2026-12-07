"""Construye el cuerpo de la petición /analyze a partir de los CSV del dataset simulado."""
import csv
from pathlib import Path

SERVICIOS = [
    {"id": 1, "codigo": "EC2", "categoria": "COMPUTO", "mide_utilizacion": True},
    {"id": 2, "codigo": "RDS", "categoria": "BASE_DE_DATOS", "mide_utilizacion": True},
    {"id": 3, "codigo": "S3", "categoria": "ALMACENAMIENTO", "mide_utilizacion": False},
    {"id": 4, "codigo": "CLOUDFRONT", "categoria": "RED_CDN", "mide_utilizacion": False},
]


def _leer(ruta):
    with open(ruta, newline="", encoding="utf-8") as fh:
        return list(csv.DictReader(fh))


def _num(texto):
    return float(texto) if texto not in ("", None) else None


def construir_payload(carpeta):
    """Devuelve (payload en snake_case, dict {identificador_recurso: id_asignado})."""
    carpeta = Path(carpeta)
    consumo = _leer(carpeta / "consumo_diario.csv")
    presupuestos = _leer(carpeta / "presupuestos.csv")
    servicio_id = {s["codigo"]: s["id"] for s in SERVICIOS}

    recursos, ids = {}, {}
    for fila in sorted(consumo, key=lambda f: (f["servicio"], f["recurso_id"])):
        clave = (fila["servicio"], fila["recurso_id"])
        if clave not in recursos:
            ids[fila["recurso_id"]] = len(recursos) + 1
            recursos[clave] = {"id": ids[fila["recurso_id"]], "servicio_id": servicio_id[fila["servicio"]],
                               "identificador": fila["recurso_id"], "nombre": fila["nombre_recurso"],
                               "tipo_instancia": fila["tipo_instancia"] or None, "entorno": fila["entorno"]}

    gastos, metricas = [], []
    for f in consumo:
        rid = ids[f["recurso_id"]]
        gastos.append({"recurso_id": rid, "fecha": f["fecha"], "costo_usd": float(f["costo_usd"]),
                       "cantidad_uso": _num(f["cantidad_uso"]), "unidad_uso": f["unidad_uso"] or None})
        if f["cpu_promedio_pct"] != "":
            metricas.append({"recurso_id": rid, "fecha": f["fecha"],
                             "cpu_promedio_pct": float(f["cpu_promedio_pct"]),
                             "memoria_promedio_pct": float(f["memoria_promedio_pct"])})
    pres = [{"servicio_id": servicio_id[p["servicio"]], "periodo": p["periodo"], "monto_usd": float(p["monto_usd"])}
            for p in presupuestos]
    payload = {"servicios": SERVICIOS, "recursos": list(recursos.values()), "gastos": gastos,
               "presupuestos": pres, "metricas": metricas}
    return payload, ids


def a_camel(valor):
    """Convierte recursivamente las claves snake_case a camelCase (formato que usa la API)."""
    if isinstance(valor, dict):
        return {_camel(k): a_camel(v) for k, v in valor.items()}
    if isinstance(valor, list):
        return [a_camel(v) for v in valor]
    return valor


def _camel(clave):
    partes = clave.split("_")
    return partes[0] + "".join(p.capitalize() for p in partes[1:])
