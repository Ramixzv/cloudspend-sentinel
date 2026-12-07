
import argparse
import csv
import math
import os
import random
from collections import defaultdict
from copy import deepcopy
from datetime import date, timedelta

INICIO = date(2025, 11, 1)
DIAS = 365  # termina el 2026-10-31
MARGEN_PRESUPUESTO = 1.05  # presupuesto = gasto "limpio" mensual + 5%

# ---------------------------------------------------------------------------
# Catálogo de recursos y perfiles de comportamiento
# ---------------------------------------------------------------------------
# tipo "HORAS": EC2/RDS -> costo = precio_hora * 24 * (1 + estacionalidad + ruido)
# tipo "ALMACEN": S3    -> GB crecen de forma compuesta semanal; costo = GB * 0.023 / 30 + solicitudes
# tipo "CDN": CloudFront -> GB transferidos/día; costo = GB * 0.085
RECURSOS = [
    # EC2
    dict(servicio="EC2", rid="i-0a1b2c3d4e5f60001", nombre="web-prod-01", tipo_inst="m5.large",
         region="us-east-1", entorno="PROD", modelo="HORAS", precio_hora=0.096, amp=0.04,
         cpu=38, cpu_amp=6, mem=52),
    dict(servicio="EC2", rid="i-0a1b2c3d4e5f60002", nombre="web-prod-02", tipo_inst="m5.large",
         region="us-east-1", entorno="PROD", modelo="HORAS", precio_hora=0.096, amp=0.04,
         cpu=36, cpu_amp=6, mem=50),
    dict(servicio="EC2", rid="i-0a1b2c3d4e5f60003", nombre="batch-analytics-01", tipo_inst="c5.2xlarge",
         region="us-east-1", entorno="PROD", modelo="HORAS", precio_hora=0.34, amp=0.08,
         cpu=55, cpu_amp=10, mem=61),
    dict(servicio="EC2", rid="i-0a1b2c3d4e5f60004", nombre="dev-sandbox-01", tipo_inst="m5.xlarge",
         region="us-east-1", entorno="DEV", modelo="HORAS", precio_hora=0.192, amp=0.02,
         cpu=4, cpu_amp=1, mem=18),
    # RDS
    dict(servicio="RDS", rid="db-prod-orders", nombre="db-prod-orders", tipo_inst="db.r5.large",
         region="us-east-1", entorno="PROD", modelo="HORAS", precio_hora=0.25, amp=0.01,
         cpu=44, cpu_amp=4, mem=63),
    dict(servicio="RDS", rid="db-dev-reporting", nombre="db-dev-reporting", tipo_inst="db.m5.large",
         region="us-east-1", entorno="DEV", modelo="HORAS", precio_hora=0.171, amp=0.01,
         cpu=6, cpu_amp=1, mem=22),
    # S3
    dict(servicio="S3", rid="novatech-logs-prod", nombre="logs-prod", tipo_inst="",
         region="us-east-1", entorno="PROD", modelo="ALMACEN", gb0=4200, crec_sem=0.005, solicitudes=0.35),
    dict(servicio="S3", rid="novatech-backups", nombre="backups", tipo_inst="",
         region="us-east-1", entorno="PROD", modelo="ALMACEN", gb0=6000, crec_sem=0.02, solicitudes=0.10),
    dict(servicio="S3", rid="novatech-assets", nombre="assets", tipo_inst="",
         region="us-east-1", entorno="PROD", modelo="ALMACEN", gb0=900, crec_sem=0.002, solicitudes=0.50),
    # CloudFront
    dict(servicio="CLOUDFRONT", rid="E1A2B3C4D5E6F7", nombre="cdn-assets", tipo_inst="",
         region="global", entorno="PROD", modelo="CDN", gb_dia=300, crec_sem=0.003, amp=0.12),
    dict(servicio="CLOUDFRONT", rid="E7F6E5D4C3B2A1", nombre="cdn-portal", tipo_inst="",
         region="global", entorno="PROD", modelo="CDN", gb_dia=90, crec_sem=0.002, amp=0.20),
]

# ---------------------------------------------------------------------------
# Anomalías sembradas (se aplican DESPUÉS de generar la serie "limpia")
# efecto: "x" multiplica el costo; "rampa" sube linealmente hasta el factor indicado
# ---------------------------------------------------------------------------
ANOMALIAS = [
    dict(id="A-01", rid="i-0a1b2c3d4e5f60003", ini=date(2026, 3, 12), fin=date(2026, 3, 14),
         efecto="x", factor=3.0, cpu_pico=95, severidad="ALTA",
         desc="Job de analítica fuera de control: costo x3 durante 3 dias y CPU al 95% (excede presupuesto de marzo)"),
    dict(id="A-02", rid="novatech-logs-prod", ini=date(2026, 5, 6), fin=date(2026, 5, 6),
         efecto="x", factor=4.0, cpu_pico=None, severidad="ALTA",
         desc="Pico de solicitudes S3 por logging mal configurado: costo x4 un solo dia"),
    dict(id="A-03", rid="E1A2B3C4D5E6F7", ini=date(2026, 7, 20), fin=date(2026, 7, 31),
         efecto="rampa", factor=1.9, cpu_pico=None, severidad="MEDIA",
         desc="Aumento sostenido de trafico CDN: sube gradualmente hasta x1.9 (provoca exceso de presupuesto en julio)"),
    dict(id="A-04", rid="db-prod-orders", ini=date(2026, 9, 15), fin=date(2026, 9, 30),
         efecto="x", factor=1.4, cpu_pico=None, severidad="MEDIA",
         desc="Cambio de nivel en RDS prod (+40% por IOPS aprovisionadas) durante la 2da quincena de septiembre (excede presupuesto de septiembre)"),
    dict(id="A-05", rid="i-0a1b2c3d4e5f60002", ini=date(2026, 10, 2), fin=date(2026, 10, 2),
         efecto="x", factor=1.6, cpu_pico=None, severidad="BAJA",
         desc="Pico puntual leve en web-prod-02: costo x1.6 un solo dia"),
]

# Oportunidades de optimización sembradas (para validar recomendaciones)
OPORTUNIDADES = [
    dict(id="O-01", tipo="INFRAUTILIZACION", rid="i-0a1b2c3d4e5f60004",
         desc="EC2 de desarrollo con CPU ~4% y memoria ~18% todo el año"),
    dict(id="O-02", tipo="INFRAUTILIZACION", rid="db-dev-reporting",
         desc="RDS de desarrollo con CPU ~6% y memoria ~22% todo el año"),
    dict(id="O-03", tipo="CICLO_VIDA_ALMACENAMIENTO", rid="novatech-backups",
         desc="Bucket que crece ~2% semanal (x2.8 en el año): candidato a politica de ciclo de vida"),
]


def generar_serie_limpia(rng):
    """Devuelve filas limpias: dict[(rid, fecha)] -> dict(costo, cantidad, unidad, cpu, mem)."""
    filas = {}
    for r in RECURSOS:
        for i in range(DIAS):
            d = INICIO + timedelta(days=i)
            laboral = d.weekday() < 5
            signo = 1 if laboral else -1
            semanas = i / 7.0
            if r["modelo"] == "HORAS":
                ruido = rng.gauss(0, 0.04)
                costo = r["precio_hora"] * 24 * (1 + signo * r["amp"] + ruido)
                cpu = r["cpu"] + signo * r["cpu_amp"] + rng.gauss(0, 3)
                mem = r["mem"] + rng.gauss(0, 2)
                filas[(r["rid"], d)] = dict(
                    costo=costo, cantidad=24.0, unidad="HORAS",
                    cpu=min(100.0, max(0.0, cpu)), mem=min(100.0, max(0.0, mem)))
            elif r["modelo"] == "ALMACEN":
                gb = r["gb0"] * (1 + r["crec_sem"]) ** semanas * (1 + rng.gauss(0, 0.003))
                costo = gb * 0.023 / 30 * (1 + rng.gauss(0, 0.02)) + r["solicitudes"] * (1 + rng.gauss(0, 0.10))
                filas[(r["rid"], d)] = dict(costo=costo, cantidad=gb, unidad="GB", cpu=None, mem=None)
            else:  # CDN
                gb = r["gb_dia"] * (1 + r["crec_sem"]) ** semanas * (1 + signo * r["amp"]) * (1 + rng.gauss(0, 0.06))
                filas[(r["rid"], d)] = dict(costo=gb * 0.085, cantidad=gb, unidad="GB", cpu=None, mem=None)
    return filas


def aplicar_anomalias(limpias):
    """Copia la serie limpia y aplica anomalías de forma determinista (sin azar)."""
    filas = deepcopy(limpias)
    for a in ANOMALIAS:
        n = (a["fin"] - a["ini"]).days + 1
        for k in range(n):
            d = a["ini"] + timedelta(days=k)
            f = filas[(a["rid"], d)]
            factor = a["factor"] if a["efecto"] == "x" else 1 + (a["factor"] - 1) * (k + 1) / n
            f["costo"] *= factor
            if a["efecto"] == "rampa":
                f["cantidad"] *= factor  # el trafico (GB) sube junto con el costo
            if a["cpu_pico"] is not None:
                f["cpu"] = float(a["cpu_pico"])
    return filas


def presupuestos_desde_limpias(limpias):
    """Presupuesto mensual por servicio = gasto limpio del mes * margen, redondeado hacia arriba a 10 USD."""
    por_rid = {r["rid"]: r["servicio"] for r in RECURSOS}
    acum = defaultdict(float)
    for (rid, d), f in limpias.items():
        acum[(por_rid[rid], d.replace(day=1))] += round(f["costo"], 2)
    filas = []
    for (servicio, periodo), total in sorted(acum.items()):
        filas.append((servicio, periodo, math.ceil(total * MARGEN_PRESUPUESTO / 10) * 10))
    return filas


def escribir_consumo(ruta, filas):
    por_rid = {r["rid"]: r for r in RECURSOS}
    encabezado = ["fecha", "servicio", "recurso_id", "nombre_recurso", "tipo_instancia", "region",
                  "entorno", "costo_usd", "cantidad_uso", "unidad_uso", "cpu_promedio_pct",
                  "memoria_promedio_pct"]
    with open(ruta, "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(encabezado)
        for (rid, d) in sorted(filas, key=lambda k: (k[1], por_rid[k[0]]["servicio"], k[0])):
            r, f = por_rid[rid], filas[(rid, d)]
            w.writerow([
                d.isoformat(), r["servicio"], rid, r["nombre"], r["tipo_inst"], r["region"], r["entorno"],
                f"{f['costo']:.2f}", f"{f['cantidad']:.3f}", f["unidad"],
                "" if f["cpu"] is None else f"{f['cpu']:.2f}",
                "" if f["mem"] is None else f"{f['mem']:.2f}",
            ])


def escribir_presupuestos(ruta, filas):
    with open(ruta, "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(["servicio", "periodo", "monto_usd"])
        for servicio, periodo, monto in filas:
            w.writerow([servicio, periodo.isoformat(), f"{monto:.2f}"])


def escribir_referencia(ruta):
    por_rid = {r["rid"]: r for r in RECURSOS}
    fin = (INICIO + timedelta(days=DIAS - 1)).isoformat()
    with open(ruta, "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(["id", "tipo", "servicio", "recurso_id", "fecha_inicio", "fecha_fin",
                    "severidad_esperada", "descripcion"])
        for a in ANOMALIAS:
            w.writerow([a["id"], "ANOMALIA_COSTO", por_rid[a["rid"]]["servicio"], a["rid"],
                        a["ini"].isoformat(), a["fin"].isoformat(), a["severidad"], a["desc"]])
        for o in OPORTUNIDADES:
            w.writerow([o["id"], o["tipo"], por_rid[o["rid"]]["servicio"], o["rid"],
                        INICIO.isoformat(), fin, "", o["desc"]])


def main():
    ap = argparse.ArgumentParser(description="Genera el dataset simulado de CloudSpend Sentinel")
    ap.add_argument("--semilla", type=int, default=42)
    ap.add_argument("--salida", default=os.path.dirname(os.path.abspath(__file__)))
    args = ap.parse_args()
    os.makedirs(args.salida, exist_ok=True)

    rng = random.Random(args.semilla)
    limpias = generar_serie_limpia(rng)
    filas = aplicar_anomalias(limpias)
    presupuestos = presupuestos_desde_limpias(limpias)

    # Validaciones básicas
    assert len(filas) == len(RECURSOS) * DIAS
    assert all(f["costo"] >= 0 for f in filas.values())

    escribir_consumo(os.path.join(args.salida, "consumo_diario.csv"), filas)
    escribir_presupuestos(os.path.join(args.salida, "presupuestos.csv"), presupuestos)
    escribir_referencia(os.path.join(args.salida, "referencia_sembrados.csv"))
    print(f"OK semilla={args.semilla}: {len(filas)} filas de consumo, "
          f"{len(presupuestos)} presupuestos, {len(ANOMALIAS)} anomalias, {len(OPORTUNIDADES)} oportunidades")


if __name__ == "__main__":
    main()
