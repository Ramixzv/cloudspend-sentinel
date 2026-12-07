"""
Valida el motor contra el dataset simulado SIN levantar el servidor.

Compara lo que detecta el motor con la "respuesta correcta" (referencia_sembrados.csv):
qué anomalías sembradas encontró, qué alertas no se explican por ninguna siembra y qué recomendaciones generó.

Uso:
    python scripts/validar_con_dataset.py --datos ../cloudspend-sentinel/data [--corte 2026-10-31]
"""
import argparse
import csv
import sys
from collections import Counter
from datetime import date
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
sys.path.insert(0, str(Path(__file__).resolve().parent))

from app.analisis import Umbrales, analizar  # noqa: E402
from _payload import SERVICIOS, construir_payload  # noqa: E402

COD = {s["codigo"]: s["id"] for s in SERVICIOS}


def mes(d):
    return (d.year, d.month)


def meses_entre(ini, fin):
    m, fm = mes(ini), mes(fin)
    out = []
    while m <= fm:
        out.append(m)
        m = (m[0] + (m[1] // 12), (m[1] % 12) + 1)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--datos", required=True, help="carpeta con consumo_diario.csv, presupuestos.csv y referencia_sembrados.csv")
    ap.add_argument("--corte", default="2026-10-31")
    args = ap.parse_args()

    payload, ids = construir_payload(args.datos)
    resultado = analizar(**payload, fecha_corte=args.corte, umbrales=Umbrales())
    alertas, recs = resultado["alertas"], resultado["recomendaciones"]
    print("Resumen:", resultado["resumen"])
    print("Alertas por tipo y severidad:", dict(Counter((a["tipo"], a["severidad"]) for a in alertas)))

    with open(Path(args.datos) / "referencia_sembrados.csv", newline="", encoding="utf-8") as fh:
        ref = list(csv.DictReader(fh))
    anomalias = [r for r in ref if r["tipo"] == "ANOMALIA_COSTO"]
    oportunidades = [r for r in ref if r["tipo"] != "ANOMALIA_COSTO"]

    explicadas = set()
    print("\n== Anomalías sembradas ==")
    for r in anomalias:
        rid, sid = ids[r["recurso_id"]], COD[r["servicio"]]
        ini, fin = date.fromisoformat(r["fecha_inicio"]), date.fromisoformat(r["fecha_fin"])
        meses = meses_entre(ini, fin)
        diarias = [i for i, a in enumerate(alertas) if a["tipo"] == "ANOMALIA_COSTO" and a["recurso_id"] == rid
                   and ini <= a["fecha_evento"] <= fin]
        mensuales = [i for i, a in enumerate(alertas) if a["tipo"] == "ANOMALIA_COSTO" and a["recurso_id"] is None
                     and a["servicio_id"] == sid and mes(a["fecha_evento"]) in meses]
        presup = [i for i, a in enumerate(alertas) if a["tipo"] in ("PRESUPUESTO_EXCEDIDO", "PROYECCION_PRESUPUESTO")
                  and a["servicio_id"] == sid and mes(a["fecha_evento"]) in meses]
        explicadas.update(diarias + mensuales + presup)
        sev_d = sorted({alertas[i]["severidad"] for i in diarias})
        print(f"{r['id']} {r['servicio']:<10} {r['fecha_inicio']}..{r['fecha_fin']} esperada={r['severidad_esperada']:<5} "
              f"| diaria: {'SI ' + str(len(diarias)) + ' dia(s) ' + '/'.join(sev_d) if diarias else 'no'} "
              f"| mensual: {'SI' if mensuales else 'no'} | presupuesto: {'SI' if presup else 'no'}")

    sin_explicar = [a for i, a in enumerate(alertas) if i not in explicadas]
    print(f"\n== Alertas no explicadas por ninguna siembra: {len(sin_explicar)} ==")
    for a in sin_explicar:
        print(f"  {a['fecha_evento']} {a['tipo']} {a['severidad']} srv={a['servicio_id']} rec={a['recurso_id']} :: {a['descripcion'][:110]}")

    print("\n== Recomendaciones ==")
    for r in recs:
        print(f"  [{r['prioridad']}] {r['tipo']} recurso={r['recurso_id']} ahorro=USD {r['ahorro_mensual_estimado_usd']}/mes :: {r['titulo']}")
    esperados = {(ids[o["recurso_id"]], o["tipo"]) for o in oportunidades}
    generados = {(r["recurso_id"], r["tipo"]) for r in recs}
    print("Oportunidades sembradas encontradas:", len(esperados & generados), "de", len(esperados))
    print("Recomendaciones no sembradas:", sorted(generados - esperados))


if __name__ == "__main__":
    main()
