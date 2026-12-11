"""Análisis de los experimentos B1, B2 y B3 de PE-U2.

Lee los CSV crudos de data/ (nunca los modifica) y genera:
  - docs/tablas/*.tex  tablas booktabs que el informe incluye con \\input
  - analysis/graficos/*.png gráficos a 300 DPI (el enunciado pide los gráficos en /analysis/)

Uso (desde la raíz del repositorio; sin Python instalado: experimentos/analizar.ps1 lo corre en Docker):
    python analysis/analizar.py                 # todo; en cada experimento, el equipo con más filas
    python analysis/analizar.py --solo b1       # solo la tabla y la figura de B1 (o b2, b3, pruebas, entorno)
    python analysis/analizar.py --equipo PC-01  # fija el equipo de la medición oficial

Ningún número del informe se escribe a mano: todo sale de aquí.
"""

from __future__ import annotations

import argparse
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
import numpy as np  # noqa: E402
import pandas as pd  # noqa: E402

RAIZ = Path(__file__).resolve().parent.parent
DATOS = RAIZ / "data"
TABLAS = RAIZ / "docs" / "tablas"
FIGURAS = RAIZ / "analysis" / "graficos"
DPI = 300


# ---------------------------------------------------------------- utilidades
def num(valor: float, decimales: int = 2) -> str:
    """Número con coma decimal, como se escribe en español."""
    if pd.isna(valor):
        return "--"
    return f"{valor:.{decimales}f}".replace(".", ",")


def tex(texto: object) -> str:
    """Escapa los caracteres especiales de LaTeX en un texto libre (nombre del equipo, CPU, SO)."""
    especiales = {"\\": r"\textbackslash{}", "&": r"\&", "%": r"\%", "$": r"\$", "#": r"\#", "_": r"\_",
                  "{": r"\{", "}": r"\}", "~": r"\textasciitilde{}", "^": r"\textasciicircum{}"}
    return "".join(especiales.get(c, c) for c in str(texto))


def media_de(serie: pd.Series, decimales: int = 2) -> str:
    """media ± desviación estándar (n)."""
    serie = serie.dropna()
    if serie.empty:
        return "--"
    if len(serie) == 1:
        return f"{num(serie.mean(), decimales)} (n=1)"
    return f"{num(serie.mean(), decimales)} $\\pm$ {num(serie.std(ddof=1), decimales)}"


def elegir_equipo(tabla: pd.DataFrame, pedido: str | None, nombre: str) -> pd.DataFrame:
    if pedido:
        elegido = pedido
    else:
        elegido = tabla["equipo"].value_counts().idxmax()
    print(f"{nombre}: equipo {elegido} ({(tabla['equipo'] == elegido).sum()} filas de {len(tabla)})")
    return tabla[tabla["equipo"] == elegido].copy()


def escribir_tabla(archivo: str, encabezado: list[str], filas: list[list[str]], titulo: str, etiqueta: str,
                   columnas: str) -> None:
    lineas = [
        "% Generado por analysis/analizar.py: no editar a mano.",
        "\\begin{table}[H]",
        "\\centering",
        "\\small",
        f"\\caption{{{titulo}}}",
        f"\\label{{{etiqueta}}}",
        # adjustbox achica la tabla solo si no cabe en el ancho de la página (evita desbordes).
        "\\begin{adjustbox}{max width=\\textwidth}",
        f"\\begin{{tabular}}{{{columnas}}}",
        "\\toprule",
        " & ".join(encabezado) + " \\\\",
        "\\midrule",
    ]
    lineas += [" & ".join(f) + " \\\\" for f in filas]
    lineas += ["\\bottomrule", "\\end{tabular}", "\\end{adjustbox}", "\\end{table}", ""]
    (TABLAS / archivo).write_text("\n".join(lineas), encoding="utf-8")
    print(f"  tabla  docs/tablas/{archivo}")


def guardar_figura(figura: plt.Figure, archivo: str) -> None:
    figura.tight_layout()
    figura.savefig(FIGURAS / archivo, dpi=DPI)
    plt.close(figura)
    print(f"  figura analysis/graficos/{archivo}")


# ---------------------------------------------------------------- entorno
def entorno() -> None:
    archivos = sorted(DATOS.glob("entorno_*.csv"))  # uno por máquina
    if not archivos:
        return
    tabla = pd.concat([pd.read_csv(a) for a in archivos]).drop_duplicates(subset=["experimento", "equipo"],
                                                                         keep="last")
    filas = [[tex(r.experimento), tex(r.equipo), tex(r.so), tex(r.cpu), f"{r.nucleos}/{r.hilos}", num(r.ram_gb, 1),
              tex(r.docker)]
             for r in tabla.itertuples()]
    escribir_tabla("entorno.tex", ["Exp.", "Equipo", "Sistema operativo", "CPU", "Núcleos/hilos", "RAM (GB)", "Docker"],
                   filas, r"Máquinas donde se midió (sale de data/entorno\_*.csv)", "tab:entorno",
                   "llp{3.2cm}p{3.6cm}rrr")


# ---------------------------------------------------------------- B1
def b1(equipo: str | None) -> None:
    ruta = DATOS / "b1_imagenes.csv"
    if not ruta.exists():
        print("B1: todavía no hay data/b1_imagenes.csv")
        return
    tabla = elegir_equipo(pd.read_csv(ruta), equipo, "B1")
    tabla["tamano_mb"] = tabla["tamano_bytes"] / 1024**2
    orden = ["una-etapa", "multi-etapa"]
    medidas = [("tamano_mb", "Tamaño (MiB)"), ("s_build_sin_cache", "Sin caché (s)"),
               ("s_build_con_cache", "Con caché (s)"), ("s_arranque_healthy", "Arranque a healthy (s)")]
    filas = []
    for variante in orden:
        grupo = tabla[tabla["variante"] == variante]
        filas.append([variante, str(len(grupo))] + [media_de(grupo[c]) for c, _ in medidas])
    escribir_tabla("b1.tex", ["Variante", "n"] + [t for _, t in medidas], filas,
                   "B1: una etapa frente a multi-stage (media $\\pm$ desviación estándar)", "tab:b1", "lrrrrr")

    figura, ejes = plt.subplots(1, 4, figsize=(12, 3.2))
    for eje, (columna, titulo) in zip(ejes, medidas):
        medias = [tabla.loc[tabla["variante"] == v, columna].mean() for v in orden]
        desvios = [tabla.loc[tabla["variante"] == v, columna].std(ddof=1) for v in orden]
        eje.bar(orden, medias, yerr=np.nan_to_num(desvios), capsize=4, color=["#9e9e9e", "#2e7d32"])
        eje.set_title(titulo, fontsize=10)
        eje.tick_params(axis="x", labelsize=8)
    guardar_figura(figura, "b1.png")


# ---------------------------------------------------------------- B2
def b2(equipo: str | None) -> None:
    ruta = DATOS / "b2_fallos.csv"
    if not ruta.exists():
        print("B2: todavía no hay data/b2_fallos.csv")
        return
    tabla = elegir_equipo(pd.read_csv(ruta), equipo, "B2")
    medidas = [("s_hasta_unhealthy", "Hasta unhealthy (s)"), ("s_hasta_reinicio", "Hasta reinicio (s)"),
               ("s_hasta_healthy", "Hasta healthy (s)"), ("s_hasta_api_200", "Hasta API 200 (s)")]
    def codigos(serie: pd.Series) -> str:
        valores = sorted(int(c) for c in serie.dropna().unique())
        return ", ".join(str(c) for c in valores) if valores else "--"

    filas = []
    for escenario, grupo in tabla.groupby("escenario", sort=False):
        # «Código auth»: qué respondió auth-service (otra base) mientras la falla duraba.
        filas.append([escenario.replace("_", " "), str(len(grupo)), codigos(grupo["codigo_api_durante"]),
                      codigos(grupo["codigo_auth_durante"])] + [media_de(grupo[c]) for c, _ in medidas])
    escribir_tabla("b2.tex", ["Escenario", "n", "Código del API", "Código auth"] + [t for _, t in medidas], filas,
                   "B2: respuesta y recuperación ante fallos (media $\\pm$ desviación estándar)", "tab:b2",
                   "lrllrrrr")

    datos, etiquetas = [], []
    for escenario, grupo in tabla.groupby("escenario", sort=False):
        datos.append(grupo["s_hasta_api_200"].dropna())
        etiquetas.append(escenario.replace("_", " "))
    figura, eje = plt.subplots(figsize=(6, 3.2))
    eje.boxplot(datos, tick_labels=etiquetas)
    eje.set_ylabel("segundos hasta que el API responde 200")
    guardar_figura(figura, "b2.png")


# ---------------------------------------------------------------- B3
def resumen_corrida(fila: pd.Series) -> dict:
    """Métricas de UNA corrida de hey, calculadas desde su CSV crudo."""
    crudo = pd.read_csv(DATOS / fila["archivo"])
    ok = crudo[(crudo["status-code"] >= 200) & (crudo["status-code"] < 300)]
    duracion = (crudo["offset"] + crudo["response-time"]).max()
    # hey solo escribe las solicitudes que recibieron respuesta: las que fallaron sin respuesta
    # también cuentan como error (solicitudes pedidas - respuestas 2xx).
    return {
        "latencia_media_ms": ok["response-time"].mean() * 1000,
        "p95_ms": ok["response-time"].quantile(0.95) * 1000,
        "rendimiento_rps": len(crudo) / duracion if duracion > 0 else np.nan,
        "errores_pct": 100 * (fila["solicitudes"] - len(ok)) / fila["solicitudes"],
    }


def b3(equipo: str | None) -> None:
    ruta = DATOS / "b3_corridas.csv"
    if not ruta.exists():
        print("B3: todavía no hay data/b3_corridas.csv")
        return
    indice = elegir_equipo(pd.read_csv(ruta), equipo, "B3")
    metricas = pd.DataFrame([resumen_corrida(f) for _, f in indice.iterrows()], index=indice.index)
    tabla = indice.join(metricas)
    tabla.to_csv(TABLAS / "b3_por_corrida.csv", index=False)  # resumen intermedio, por si lo piden

    orden = [c for c in ["1-replica-gateway", "3-replicas-gateway", "1-replica-directo"]
             if c in set(tabla["configuracion"])]
    medidas = [("latencia_media_ms", "Latencia media (ms)"), ("p95_ms", "p95 (ms)"),
               ("rendimiento_rps", "Rendimiento (sol/s)"), ("errores_pct", "Errores (\\%)")]
    filas = []
    for config in orden:
        grupo = tabla[tabla["configuracion"] == config]
        filas.append([config, str(len(grupo)), str(int(grupo["solicitudes"].iloc[0])),
                      str(int(grupo["concurrencia"].iloc[0]))] + [media_de(grupo[c]) for c, _ in medidas])
    escribir_tabla("b3.tex", ["Configuración", "n", "Solicitudes", "Clientes"] + [t for _, t in medidas], filas,
                   "B3: 1 y 3 réplicas detrás del balanceador (media $\\pm$ desviación estándar entre corridas)",
                   "tab:b3", "lrrrrrrr")

    # Latencias de todas las solicitudes de todas las corridas, por configuración
    latencias = []
    for config in orden:
        archivos = tabla.loc[tabla["configuracion"] == config, "archivo"]
        todas = pd.concat([pd.read_csv(DATOS / a)["response-time"] * 1000 for a in archivos])
        latencias.append(todas)
    figura, eje = plt.subplots(figsize=(7, 3.5))
    eje.boxplot(latencias, tick_labels=orden, showfliers=False)
    eje.set_ylabel("latencia (ms)")
    guardar_figura(figura, "b3-latencia.png")

    figura, eje = plt.subplots(figsize=(7, 3.5))
    medias = [tabla.loc[tabla["configuracion"] == c, "rendimiento_rps"].mean() for c in orden]
    desvios = [tabla.loc[tabla["configuracion"] == c, "rendimiento_rps"].std(ddof=1) for c in orden]
    eje.bar(orden, medias, yerr=np.nan_to_num(desvios), capsize=4, color="#1565c0")
    eje.set_ylabel("solicitudes por segundo")
    guardar_figura(figura, "b3-rendimiento.png")


# ---------------------------------------------------------------- Pruebas de Postman (newman)
def pruebas(equipo: str | None) -> None:
    """Tabla endpoint | método | esperado | obtenido | latencia, desde data/postman_pruebas.csv."""
    import re

    ruta = DATOS / "postman_pruebas.csv"
    if not ruta.exists():
        print("Pruebas: todavía no hay data/postman_pruebas.csv")
        return
    tabla = elegir_equipo(pd.read_csv(ruta), equipo, "Pruebas")
    # /api/v1/solicitudes/3f6c2a8e-... -> /api/v1/solicitudes/{idSolicitud} (el id cambia en cada iteración)
    tabla["ruta"] = tabla["ruta"].astype(str).map(
        lambda r: re.sub(r"/([0-9a-fA-F-]{36}|\d+)(?=/|$)", "/{idSolicitud}", r))
    filas = []
    for _, grupo in tabla.groupby("peticion", sort=False):
        obtenidos = ", ".join(str(c) for c in sorted(grupo["codigo_obtenido"].unique()))
        endpoint = grupo["ruta"].iloc[0].replace("{", "\\{").replace("}", "\\}").replace("_", "\\_")
        filas.append([f"\\texttt{{{endpoint}}}", grupo["metodo"].iloc[0], str(grupo["codigo_esperado"].iloc[0]),
                      obtenidos, str(len(grupo)), media_de(grupo["ms"], 1)])
    total = int(tabla["pruebas_ok"].sum() + tabla["pruebas_fallidas"].sum())
    print(f"  pruebas: {int(tabla['pruebas_ok'].sum())} de {total} pasaron")
    escribir_tabla("pruebas.tex", ["Endpoint", "Método", "Esperado", "Obtenido", "n", "Latencia (ms)"], filas,
                   "Pruebas de los tres flujos con Postman (newman): códigos y latencia media $\\pm$ desviación",
                   "tab:pruebas", "llccrr")


PARTES = {
    "entorno": lambda equipo: entorno(),
    "b1": b1,
    "b2": b2,
    "b3": b3,
    "pruebas": pruebas,
}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--equipo", help="nombre del equipo (COMPUTERNAME) de la medición oficial")
    parser.add_argument("--solo", nargs="+", choices=list(PARTES),
                        help="genera solo esas tablas y figuras (cada integrante, la de su experimento)")
    args = parser.parse_args()
    TABLAS.mkdir(parents=True, exist_ok=True)
    FIGURAS.mkdir(parents=True, exist_ok=True)
    for nombre in args.solo or list(PARTES):
        PARTES[nombre](args.equipo)


if __name__ == "__main__":
    main()
