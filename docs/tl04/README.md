# GA-TL-04: esquema de fragmentación y replicación de BDD (grupo CLQR)

Diseño de cómo se repartirían las tablas `solicitudes` y `notificaciones` del PFC entre tres nodos. Es una propuesta:
el código de este repositorio sigue usando un PostgreSQL por servicio.

- Compilador: `pdflatex`, con `biber` para las referencias (`biblatex`, estilo `ieee`).
- Archivo principal: `main.tex`. Cada sección está en `secciones/`.
- Orden de comandos, desde `docs/tl04/`:

```powershell
pdflatex main
biber main
pdflatex main
pdflatex main
```

- Dependencias: MiKTeX o TeX Live con `babel` (spanish), `booktabs`, `tabularx`, `float`, `tikz`, `microtype`,
  `csquotes`, `biblatex` y `hyperref`.

| Archivo | Integrante |
|---|---|
| `main.tex`, `referencias.bib`, `secciones/00-alcance.tex`, `05-diagrama.tex`, `06-aportes-ia.tex` | Mario Castro |
| `secciones/01-consultas.tex`, `secciones/04-cap-pacelc.tex` | Steffanny Loor |
| `secciones/02-fragmentacion.tex` | Luis Quintero |
| `secciones/03-asignacion.tex` | Dayver Rivas |
