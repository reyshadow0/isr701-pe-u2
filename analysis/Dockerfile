# Imagen para correr el análisis sin instalar Python en Windows.
# La usa experimentos/analizar.ps1: monta el repositorio en /repo y corre analizar.py o sumas.py.

FROM python:3.13.18-slim
WORKDIR /repo
# Primero solo las dependencias: si no cambian, Docker reutiliza esta capa.
COPY requirements.txt /tmp/requirements.txt
RUN pip install --no-cache-dir -r /tmp/requirements.txt
RUN useradd --create-home analista
USER analista
ENTRYPOINT ["python"]
