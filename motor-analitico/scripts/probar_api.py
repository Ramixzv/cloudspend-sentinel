"""
Prueba el servidor ya levantado: envía el dataset simulado a POST /analyze y muestra un resumen.
(Solo usa la biblioteca estándar.)

Uso:
    uvicorn app.main:app --port 8000          # en otra terminal
    python scripts/probar_api.py --datos ../cloudspend-sentinel/data [--corte 2026-10-31] [--url http://localhost:8000]
"""
import argparse
import json
import sys
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from _payload import a_camel, construir_payload  # noqa: E402


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--datos", required=True)
    ap.add_argument("--corte", default="2026-10-31")
    ap.add_argument("--url", default="http://localhost:8000")
    args = ap.parse_args()

    payload, _ = construir_payload(args.datos)
    cuerpo = a_camel({**payload, "fecha_corte": args.corte})
    peticion = urllib.request.Request(args.url + "/analyze", data=json.dumps(cuerpo).encode("utf-8"),
                                      headers={"Content-Type": "application/json"}, method="POST")
    try:
        with urllib.request.urlopen(peticion, timeout=60) as respuesta:
            datos = json.load(respuesta)
    except urllib.error.HTTPError as e:
        print("Error", e.code, e.read().decode("utf-8"))
        sys.exit(1)

    print("Resumen:", datos["resumen"])
    for a in datos["alertas"]:
        print(f"  {a['fechaEvento']} {a['tipo']:<22} {a['severidad']:<5} servicio={a['servicioId']} recurso={a['recursoId']}")
    for r in datos["recomendaciones"]:
        print(f"  [{r['prioridad']}] {r['tipo']} recurso={r['recursoId']} ahorro=USD {r['ahorroMensualEstimadoUsd']}/mes")


if __name__ == "__main__":
    main()
