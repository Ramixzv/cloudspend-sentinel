
import re
from dataclasses import dataclass, fields, replace

import numpy as np
import pandas as pd

ANOMALIA_COSTO = "ANOMALIA_COSTO"
PROYECCION_PRESUPUESTO = "PROYECCION_PRESUPUESTO"
PRESUPUESTO_EXCEDIDO = "PRESUPUESTO_EXCEDIDO"

INFRAUTILIZACION = "INFRAUTILIZACION"
REDIMENSIONAMIENTO = "REDIMENSIONAMIENTO"
CICLO_VIDA_ALMACENAMIENTO = "CICLO_VIDA_ALMACENAMIENTO"

_ORDEN_SEVERIDAD = {"ALTA": 0, "MEDIA": 1, "BAJA": 2}


@dataclass(frozen=True)
class Umbrales:
    """Parámetros de las reglas. Todos tienen valor por defecto; Java puede enviar solo los que quiera cambiar."""

    # --- anomalías diarias (por recurso) ---
    ventana_dias: int = 30
    min_observaciones: int = 14
    z_minimo: float = 3.0
    piso_sigma_pct: float = 0.05            # sigma nunca baja de 5% de la media
    variacion_diaria_min_pct: float = 20.0
    impacto_diario_min_usd: float = 1.0
    sev_diaria_media_pct: float = 75.0
    sev_diaria_alta_pct: float = 150.0
    # --- variación mensual (por servicio) ---
    variacion_mensual_min_pct: float = 10.0
    impacto_mensual_min_usd: float = 20.0
    sev_mensual_media_pct: float = 20.0
    sev_mensual_alta_pct: float = 50.0
    # --- presupuesto ---
    sev_presupuesto_media_pct: float = 8.0
    sev_presupuesto_alta_pct: float = 20.0
    dias_minimos_proyeccion: int = 5
    dias_ritmo_proyeccion: int = 7
    # --- recomendaciones ---
    dias_recomendacion: int = 30
    dias_minimos_metricas: int = 14
    cpu_infrautilizada_pct: float = 10.0
    memoria_infrautilizada_pct: float = 40.0
    cpu_redimension_pct: float = 25.0
    memoria_redimension_pct: float = 50.0
    ahorro_infrautilizacion_pct: float = 50.0
    ahorro_redimension_pct: float = 30.0
    dias_crecimiento_s3: int = 90
    crecimiento_s3_min_pct: float = 20.0
    s3_gb_minimos: float = 1000.0
    s3_fraccion_archivable_pct: float = 50.0
    s3_precio_standard_gb_mes: float = 0.023
    s3_precio_ia_gb_mes: float = 0.0125
    prioridad_media_usd: float = 20.0
    prioridad_alta_usd: float = 50.0

    @classmethod
    def desde_dict(cls, datos):
        """Crea umbrales desde un dict con claves camelCase o snake_case. Lanza ValueError si hay una clave desconocida."""
        if not datos:
            return cls()
        tipos = {f.name: f.type for f in fields(cls)}
        cambios = {}
        for clave, valor in datos.items():
            nombre = re.sub(r"(?<!^)(?=[A-Z])", "_", clave).lower()
            if nombre not in tipos:
                raise ValueError(f"Umbral desconocido: '{clave}'")
            cambios[nombre] = tipos[nombre](valor)
        return replace(cls(), **cambios)


# --------------------------------------------------------------------------- utilidades

def _a_df(filas, columnas):
    return pd.DataFrame(filas, columns=columnas) if filas else pd.DataFrame(columns=columnas)


def _severidad(valor, umbral_media, umbral_alta):
    if valor >= umbral_alta:
        return "ALTA"
    if valor >= umbral_media:
        return "MEDIA"
    return "BAJA"


def _prioridad_por_ahorro(ahorro, u):
    return _severidad(ahorro, u.prioridad_media_usd, u.prioridad_alta_usd)


def _alerta(servicio_id, recurso_id, tipo, severidad, fecha_evento, observado, esperado, z, variacion, descripcion):
    return {
        "servicio_id": int(servicio_id),
        "recurso_id": None if recurso_id is None else int(recurso_id),
        "tipo": tipo,
        "severidad": severidad,
        "fecha_evento": fecha_evento.date() if isinstance(fecha_evento, pd.Timestamp) else fecha_evento,
        "valor_observado": round(float(observado), 2),
        "valor_esperado": round(float(esperado), 2),
        "z_score": None if z is None else round(float(z), 3),
        "variacion_pct": None if variacion is None else round(float(variacion), 2),
        "descripcion": descripcion,
    }


def _nombre_servicio(srv, servicio_id):
    return srv.loc[servicio_id, "codigo"]


# --------------------------------------------------------------------------- 1. anomalías diarias

def _anomalias_diarias(g, rec, srv, u, desde, hasta):
    pivot = g.pivot_table(index="fecha", columns="recurso_id", values="costo_usd", aggfunc="sum").sort_index()
    pivot = pivot.reindex(pd.date_range(pivot.index.min(), hasta, freq="D"))

    ventana = pivot.rolling(u.ventana_dias, min_periods=u.min_observaciones)
    media = ventana.mean().shift(1)             # shift(1): el día evaluado no entra en su propia referencia
    desv = ventana.std(ddof=0).shift(1)
    sigma = np.maximum(desv, u.piso_sigma_pct * media)

    z = (pivot - media) / sigma
    variacion = (pivot / media - 1.0) * 100.0
    impacto = pivot - media

    marcas = ((media > 0) & (z >= u.z_minimo) & (variacion >= u.variacion_diaria_min_pct)
              & (impacto >= u.impacto_diario_min_usd))
    marcas = marcas.loc[desde:hasta]

    alertas = []
    for i, j in np.argwhere(marcas.to_numpy()):
        fecha = marcas.index[i]
        rid = int(marcas.columns[j])
        r = rec.loc[rid]
        obs, esp = pivot.at[fecha, rid], media.at[fecha, rid]
        var, zz = variacion.at[fecha, rid], z.at[fecha, rid]
        sev = _severidad(var, u.sev_diaria_media_pct, u.sev_diaria_alta_pct)
        desc = (f"Costo de {r['nombre']} ({_nombre_servicio(srv, r['servicio_id'])}) el {fecha:%d/%m/%Y}: "
                f"USD {obs:.2f} frente a un promedio de USD {esp:.2f} en los {u.ventana_dias} días previos "
                f"(+{var:.0f}%, z={zz:.1f}).")
        alertas.append(_alerta(r["servicio_id"], rid, ANOMALIA_COSTO, sev, fecha, obs, esp, zz, var, desc))
    return alertas


# --------------------------------------------------------------------------- 2. variación mensual por servicio

def _diario_por_servicio(g, rec):
    gs = g.merge(rec[["servicio_id"]], left_on="recurso_id", right_index=True)
    diario = gs.groupby(["servicio_id", "fecha"], as_index=False)["costo_usd"].sum()
    diario["mes"] = diario["fecha"].dt.to_period("M")
    return diario


def _anomalias_mensuales(diario, srv, u, desde, hasta):
    mensual = (diario.groupby(["servicio_id", "mes"])
               .agg(total=("costo_usd", "sum"), dias=("fecha", "nunique")).reset_index())
    mensual["prom"] = mensual["total"] / mensual["dias"]
    idx = mensual.set_index(["servicio_id", "mes"])

    alertas = []
    for (sid, mes), fila in idx.iterrows():
        if mes < desde.to_period("M") or fila["dias"] < 5:
            continue
        if (sid, mes - 1) not in idx.index:
            continue
        previo = idx.loc[(sid, mes - 1)]
        if previo["dias"] < 20 or previo["prom"] <= 0:
            continue
        var = (fila["prom"] / previo["prom"] - 1.0) * 100.0
        obs, esp = fila["prom"] * mes.days_in_month, previo["prom"] * mes.days_in_month
        if var < u.variacion_mensual_min_pct or (obs - esp) < u.impacto_mensual_min_usd:
            continue
        en_curso = mes.end_time.normalize() > hasta
        fecha_evento = min(mes.end_time.normalize(), hasta)
        sev = _severidad(var, u.sev_mensual_media_pct, u.sev_mensual_alta_pct)
        desc = (f"El gasto diario promedio de {_nombre_servicio(srv, sid)} en {mes.strftime('%m/%Y')}"
                f"{' (mes en curso)' if en_curso else ''} fue USD {fila['prom']:.2f}, frente a USD "
                f"{previo['prom']:.2f} en {(mes - 1).strftime('%m/%Y')} (+{var:.1f}%). "
                f"Equivale a unos USD {obs - esp:.0f} más en el mes.")
        alertas.append(_alerta(sid, None, ANOMALIA_COSTO, sev, fecha_evento, obs, esp, None, var, desc))
    return alertas


# --------------------------------------------------------------------------- 3. presupuesto

def _alertas_presupuesto(diario, pres, srv, u, desde, hasta):
    if pres.empty:
        return []
    pres = pres.copy()
    pres["mes"] = pd.to_datetime(pres["periodo"]).dt.to_period("M")
    total_mes = diario.groupby(["servicio_id", "mes"])["costo_usd"].sum()

    alertas = []
    for _, p in pres.iterrows():
        sid, mes, monto = int(p["servicio_id"]), p["mes"], float(p["monto_usd"])
        if mes < desde.to_period("M") or mes > hasta.to_period("M") or sid not in srv.index:
            continue
        actual = float(total_mes.get((sid, mes), 0.0))
        nombre = _nombre_servicio(srv, sid)
        fin_mes = mes.end_time.normalize()

        if fin_mes <= hasta:                                   # mes completo
            if actual > monto:
                exceso = (actual / monto - 1.0) * 100.0
                desc = (f"{nombre} cerró {mes.strftime('%m/%Y')} en USD {actual:.2f}, "
                        f"{exceso:.1f}% sobre su presupuesto de USD {monto:.2f}.")
                alertas.append(_alerta(sid, None, PRESUPUESTO_EXCEDIDO,
                                       _severidad(exceso, u.sev_presupuesto_media_pct, u.sev_presupuesto_alta_pct),
                                       fin_mes, actual, monto, None, exceso, desc))
            continue

        # mes en curso
        if actual > monto:
            exceso = (actual / monto - 1.0) * 100.0
            desc = (f"{nombre} ya gastó USD {actual:.2f} en {mes.strftime('%m/%Y')}, "
                    f"{exceso:.1f}% sobre su presupuesto de USD {monto:.2f}, y el mes aún no termina.")
            alertas.append(_alerta(sid, None, PRESUPUESTO_EXCEDIDO,
                                   _severidad(exceso, u.sev_presupuesto_media_pct, u.sev_presupuesto_alta_pct),
                                   hasta, actual, monto, None, exceso, desc))
            continue
        dias_transcurridos = hasta.day
        if dias_transcurridos < u.dias_minimos_proyeccion:
            continue
        ritmo = diario[(diario["servicio_id"] == sid)
                       & (diario["fecha"] > hasta - pd.Timedelta(days=u.dias_ritmo_proyeccion))
                       & (diario["fecha"] <= hasta)]["costo_usd"].mean()
        if pd.isna(ritmo):
            continue
        proyeccion = actual + ritmo * (mes.days_in_month - dias_transcurridos)
        if proyeccion > monto:
            exceso = (proyeccion / monto - 1.0) * 100.0
            desc = (f"Al ritmo de los últimos {u.dias_ritmo_proyeccion} días (USD {ritmo:.2f}/día), {nombre} "
                    f"cerraría {mes.strftime('%m/%Y')} en USD {proyeccion:.2f}, {exceso:.1f}% sobre su "
                    f"presupuesto de USD {monto:.2f}. Gastado hasta ahora: USD {actual:.2f}.")
            alertas.append(_alerta(sid, None, PROYECCION_PRESUPUESTO,
                                   _severidad(exceso, u.sev_presupuesto_media_pct, u.sev_presupuesto_alta_pct),
                                   hasta, proyeccion, monto, None, exceso, desc))
    return alertas


# --------------------------------------------------------------------------- 4. recomendaciones

def _recomendacion(rid, tipo, prioridad, titulo, descripcion, ahorro, fecha):
    return {
        "recurso_id": int(rid),
        "tipo": tipo,
        "prioridad": prioridad,
        "titulo": titulo,
        "descripcion": descripcion,
        "ahorro_mensual_estimado_usd": round(float(ahorro), 2),
        "fecha_analisis": fecha.date(),
    }


def _recomendaciones(g, rec, srv, met, u, hasta):
    resultado = []
    inicio = hasta - pd.Timedelta(days=u.dias_recomendacion - 1)

    # --- utilización (EC2 / RDS) ---
    gr = g[(g["fecha"] >= inicio) & (g["fecha"] <= hasta)]
    costo = gr.groupby("recurso_id")["costo_usd"].agg(["sum", "count"])
    if not met.empty:
        mr = met[(met["fecha"] >= inicio) & (met["fecha"] <= hasta)]
        prom = mr.groupby("recurso_id").agg(cpu=("cpu_promedio_pct", "mean"),
                                            mem=("memoria_promedio_pct", "mean"),
                                            n=("fecha", "nunique"))
        for rid, fila in prom.iterrows():
            if rid not in rec.index or rid not in costo.index or fila["n"] < u.dias_minimos_metricas:
                continue
            r = rec.loc[rid]
            if not bool(srv.loc[r["servicio_id"], "mide_utilizacion"]):
                continue
            costo_mensual = costo.loc[rid, "sum"] / costo.loc[rid, "count"] * u.dias_recomendacion
            es_dev = str(r["entorno"]).upper() == "DEV"
            tipo_inst = f", {r['tipo_instancia']}" if r["tipo_instancia"] else ""
            base = (f"{r['nombre']} ({_nombre_servicio(srv, r['servicio_id'])}{tipo_inst}, {r['entorno']}) promedió "
                    f"CPU {fila['cpu']:.1f}% y memoria {fila['mem']:.1f}% en los últimos {u.dias_recomendacion} días. ")
            if fila["cpu"] < u.cpu_infrautilizada_pct and fila["mem"] < u.memoria_infrautilizada_pct:
                ahorro = costo_mensual * u.ahorro_infrautilizacion_pct / 100.0
                sugerencia = ("Cámbialo a un tipo de instancia menor" +
                              (" o programa su apagado fuera del horario de trabajo, al ser de desarrollo. " if es_dev
                               else ". "))
                desc = (base + sugerencia + f"Ahorro estimado: ~{u.ahorro_infrautilizacion_pct:.0f}% de su costo "
                        f"mensual (USD {costo_mensual:.2f}).")
                resultado.append(_recomendacion(rid, INFRAUTILIZACION, _prioridad_por_ahorro(ahorro, u),
                                                f"Recurso infrautilizado: {r['nombre']}", desc, ahorro, hasta))
            elif fila["cpu"] < u.cpu_redimension_pct and fila["mem"] < u.memoria_redimension_pct:
                ahorro = costo_mensual * u.ahorro_redimension_pct / 100.0
                desc = (base + "Evalúa reducir un tamaño de instancia. "
                        f"Ahorro estimado: ~{u.ahorro_redimension_pct:.0f}% de su costo mensual "
                        f"(USD {costo_mensual:.2f}).")
                resultado.append(_recomendacion(rid, REDIMENSIONAMIENTO, _prioridad_por_ahorro(ahorro, u),
                                                f"Posible redimensionamiento: {r['nombre']}", desc, ahorro, hasta))

    # --- almacenamiento (S3): crecimiento sostenido sin gestión de ciclo de vida ---
    for rid in rec.index:
        r = rec.loc[rid]
        if srv.loc[r["servicio_id"], "categoria"] != "ALMACENAMIENTO":
            continue
        gb = g[(g["recurso_id"] == rid)].set_index("fecha")["cantidad_uso"].dropna().sort_index()
        if gb.empty:
            continue
        ahora = gb[(gb.index > hasta - pd.Timedelta(days=7)) & (gb.index <= hasta)]
        ref_fin = hasta - pd.Timedelta(days=u.dias_crecimiento_s3)
        antes = gb[(gb.index > ref_fin - pd.Timedelta(days=7)) & (gb.index <= ref_fin)]
        if len(ahora) < 3 or len(antes) < 3 or antes.mean() <= 0:
            continue
        gb_ahora, gb_antes = float(ahora.mean()), float(antes.mean())
        crecimiento = (gb_ahora / gb_antes - 1.0) * 100.0
        if gb_ahora < u.s3_gb_minimos or crecimiento < u.crecimiento_s3_min_pct:
            continue
        ahorro = (gb_ahora * u.s3_fraccion_archivable_pct / 100.0
                  * (u.s3_precio_standard_gb_mes - u.s3_precio_ia_gb_mes))
        desc = (f"El bucket {r['nombre']} creció {crecimiento:.0f}% en {u.dias_crecimiento_s3} días y almacena "
                f"~{gb_ahora:,.0f} GB. Una política de ciclo de vida que mueva a S3 Infrequent Access los datos "
                f"poco consultados podría ahorrar unos USD {ahorro:.0f} al mes (supuestos: "
                f"{u.s3_fraccion_archivable_pct:.0f}% de los datos archivables y una diferencia de precio de "
                f"USD {u.s3_precio_standard_gb_mes - u.s3_precio_ia_gb_mes:.4f} por GB-mes).")
        resultado.append(_recomendacion(rid, CICLO_VIDA_ALMACENAMIENTO, _prioridad_por_ahorro(ahorro, u),
                                        f"Ciclo de vida para {r['nombre']}", desc, ahorro, hasta))
    return resultado


# --------------------------------------------------------------------------- punto de entrada

def analizar(servicios, recursos, gastos, presupuestos, metricas, fecha_corte, desde=None, umbrales=None):
    """
    Analiza los datos hasta `fecha_corte` (inclusive).

    Si no se indica `desde`, se analiza desde que hay historial suficiente (primer día + ventana).
    Devuelve {"resumen": {...}, "alertas": [...], "recomendaciones": [...]} con claves en snake_case.
    """
    u = umbrales or Umbrales()
    hasta = pd.Timestamp(fecha_corte).normalize()

    srv = _a_df(servicios, ["id", "codigo", "categoria", "mide_utilizacion"]).set_index("id")
    rec = _a_df(recursos, ["id", "servicio_id", "identificador", "nombre", "tipo_instancia", "entorno"]).set_index("id")
    g = _a_df(gastos, ["recurso_id", "fecha", "costo_usd", "cantidad_uso"])
    if not g.empty:
        g = g.assign(fecha=pd.to_datetime(g["fecha"]),
                     costo_usd=g["costo_usd"].astype(float),
                     cantidad_uso=pd.to_numeric(g["cantidad_uso"], errors="coerce"))
        g = g[(g["fecha"] <= hasta) & g["recurso_id"].isin(rec.index)]

    if g.empty:
        return {"resumen": _resumen(hasta, hasta, 0, [], []), "alertas": [], "recomendaciones": []}

    desde_ts = (pd.Timestamp(desde).normalize() if desde
                else g["fecha"].min() + pd.Timedelta(days=u.ventana_dias))

    met = _a_df(metricas, ["recurso_id", "fecha", "cpu_promedio_pct", "memoria_promedio_pct"])
    if not met.empty:
        met = met.assign(fecha=pd.to_datetime(met["fecha"]),
                         cpu_promedio_pct=met["cpu_promedio_pct"].astype(float),
                         memoria_promedio_pct=met["memoria_promedio_pct"].astype(float))
    pres = _a_df(presupuestos, ["servicio_id", "periodo", "monto_usd"])

    diario = _diario_por_servicio(g, rec)
    alertas = (_anomalias_diarias(g, rec, srv, u, desde_ts, hasta)
               + _anomalias_mensuales(diario, srv, u, desde_ts, hasta)
               + _alertas_presupuesto(diario, pres, srv, u, desde_ts, hasta))
    alertas.sort(key=lambda a: (a["fecha_evento"], _ORDEN_SEVERIDAD[a["severidad"]], a["tipo"]))

    recomendaciones = _recomendaciones(g, rec, srv, met, u, hasta)
    recomendaciones.sort(key=lambda r: (_ORDEN_SEVERIDAD[r["prioridad"]], -r["ahorro_mensual_estimado_usd"]))

    return {"resumen": _resumen(hasta, desde_ts, len(g), alertas, recomendaciones),
            "alertas": alertas, "recomendaciones": recomendaciones}


def _resumen(hasta, desde, filas, alertas, recomendaciones):
    return {
        "fecha_corte": hasta.date(),
        "desde": desde.date(),
        "filas_gastos": int(filas),
        "total_alertas": len(alertas),
        "total_recomendaciones": len(recomendaciones),
    }
