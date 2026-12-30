# PE-U2 · Contenerización y despliegue de microservicios (grupo CLQR)

Aplicaciones Distribuidas (ISR-701), UTEQ · Práctica Experimental de la Unidad 2 (GA-SUM-03) · Paralelo B, 2026–2027.

Integrantes: Castro Coello Mario Sebastián · Loor Suárez Steffanny del Rocío · Quintero Rico Luis David ·
Rivas Piloso Dayver Yahir.

Parte del Proyecto Fin de Curso (sistema de gestión de pre-sustentaciones de la UTEQ) llevada a tres
microservicios Spring Boot, cada uno con su base PostgreSQL, detrás de un API Gateway Nginx y con Portainer.
El PFC que eligió CLQR es el de [`reyshadow0/isr701-pfc`](https://github.com/reyshadow0/isr701-pfc); su diseño
de microservicios está en [`isr701-form-tl-02`](https://github.com/reyshadow0/isr701-form-tl-02) y el contrato del
servicio principal en [`isr701-form-tl-03`](https://github.com/reyshadow0/isr701-form-tl-03) (copiado en
`docs/api/openapi.yaml`).

| Contenedor | Qué hace | Puerto |
|---|---|---|
| `gateway` | Nginx 1.30: única entrada, rate limit de 100/min por IP, logging | **8080** (host) |
| `auth-service` | registro, login (JWT de 1 h) y validación | 8001 (interno) |
| `resource-service` | solicitudes de pre-sustentación (contrato `docs/api/openapi.yaml`) | 8002 (interno) |
| `notification-service` | avisos cuando se crea o modifica una solicitud | 8003 (interno) |
| `db-usuarios`, `db-solicitudes`, `db-notificaciones` | PostgreSQL 17, una por servicio | internos |
| `portainer` | ver y manejar los contenedores | **9443** (host, HTTPS) |

## Video

Video de la práctica (5–7 min, los cuatro integrantes): <https://youtu.be/AyalrLSsHwc>

## Requisitos

- Docker Desktop 4.x con WSL2 (o Docker Engine con el plugin Compose v2).
- Para el análisis: Python 3.11 o superior (`pip install -r analysis/requirements.txt`).
- Para el informe: MiKTeX o TeX Live con `biber`.

## Cómo levantar el sistema (desde un clon limpio)

```powershell
git clone https://github.com/reyshadow0/isr701-pe-u2.git
cd isr701-pe-u2
Copy-Item .env.example .env
notepad .env          # cambia TODAS las claves; JWT_SECRET con 32 caracteres o más
docker compose up -d --build
docker compose ps     # esperar a que todo diga (healthy)
```

La primera vez tarda unos minutos (descarga imágenes y dependencias de Maven). Luego:

- API: `http://localhost:8080` (por ejemplo `POST /api/auth/register`, `POST /api/auth/login`,
  `GET /api/v1/solicitudes` con `Authorization: Bearer <token>`).
- Portainer: `https://localhost:9443` (la primera vez pide crear un usuario administrador).
- Registro del gateway: `docker compose logs -f gateway`.

Para apagar: `docker compose down` (conserva los datos) o `docker compose down -v` (borra también los volúmenes).

## Pruebas con Postman

Importar `docs/api/FORM-TL-03.postman_collection.json` en Postman y correr la colección completa (*Run collection*).
Tiene los tres flujos de la guía con pruebas de código de estado y de estructura de la respuesta.
Sin Postman, con Docker: `.\experimentos\pruebas-postman.ps1`.

## Experimentos

Con el sistema levantado y en PowerShell, desde la raíz del repositorio:

| Experimento | Comando | Escribe en |
|---|---|---|
| B1 · una etapa frente a multi-stage | `.\experimentos\b1-imagenes.ps1` | `data/b1_imagenes.csv` |
| B2 · BD detenida y servicio caído (5 repeticiones) | `.\experimentos\b2-fallos.ps1` | `data/b2_fallos.csv` |
| B3 · 1 y 3 réplicas, 500 solicitudes, 20 clientes | `.\experimentos\b3-carga.ps1` | `data/b3/*.csv`, `data/b3_corridas.csv` |
| Pruebas de los flujos con newman | `.\experimentos\pruebas-postman.ps1` | `data/postman_pruebas.csv` |

Si PowerShell no deja correr scripts: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` (una sola vez).

Cada script anota la máquina (SO, CPU, RAM, versión de Docker) en `data/entorno_<EQUIPO>.csv` (uno por máquina) y solo **agrega** filas: los
CSV de `data/` no se editan nunca a mano. Después de medir:

```powershell
python analysis/sumas.py       # escribe data/SHA256SUMS
python analysis/analizar.py    # genera docs/tablas/*.tex y analysis/graficos/*.png
```

Para comprobar que los datos no cambiaron (Git Bash): `cd data && sha256sum -c SHA256SUMS`.

## Informe (LaTeX)

- Archivo principal: `docs/main.tex` (cada sección en `docs/secciones/`). Bibliografía: `docs/referencias.bib`,
  `biblatex` con estilo `ieee` y `biber`.
- Orden de compilación, desde `docs/`:

```powershell
cd docs
pdflatex main
biber main
pdflatex main
pdflatex main
```

- Paquetes: `babel` (spanish), `booktabs`, `xltabular`, `adjustbox`, `listings`, `tikz`, `biblatex`, `hyperref`,
  `xurl`. MiKTeX los instala solo la primera vez.
- Las tablas y figuras de resultados salen de `analysis/analizar.py`; si faltan, el PDF compila igual y lo avisa
  en rojo.

## Estructura

```
/src/auth-service/          Spring Boot + Dockerfile multi-stage
/src/resource-service/      Spring Boot + Dockerfile multi-stage (+ Dockerfile.una-etapa para B1)
/src/notification-service/  Spring Boot + Dockerfile multi-stage
/src/gateway/               nginx.conf y rutas.conf
/experimentos/              scripts de B1, B2, B3 y pruebas (PowerShell) y la imagen de hey
/data/                      CSV crudos y SHA256SUMS
/analysis/                  analizar.py, sumas.py, Dockerfile y graficos/ (los gráficos que genera el script)
/docs/api/                  openapi.yaml (contrato de FORM-TL-03) y colección de Postman
/docs/                      main.tex, secciones, referencias.bib, PDF
/docs/tl04/                 taller GA-TL-04: fragmentación y replicación de la base (tiene su propio README)
docker-compose.yml · .env.example · .gitignore · BITACORA.md
```

## Seguridad

El `.env` real nunca se sube (está en `.gitignore`). Ningún secreto está en el código, en los Dockerfile ni en el
compose: todos llegan por variables de entorno.
