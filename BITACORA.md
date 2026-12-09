# Bitácora · PE-U2 (grupo CLQR)

Cada integrante escribe **solo en su sección**, con sus palabras, una línea por cada día que trabajó: fecha, qué
hizo, qué problema tuvo y cómo lo resolvió. Así nadie edita la parte de otro y Git no marca conflictos. Cada fila
es una sesión de trabajo; si trabajaron juntos, empieza «Qué hice» con «Presentes: …» y los nombres.

## Castro Coello Mario Sebastián

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|


## Loor Suárez Steffanny del Rocío

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
| 07/12/2026 | Integré el código base del resource-service al repositorio de la práctica. Revisé el Dockerfile multietapa y comparé las rutas REST con el contrato OpenAPI de FORM-TL-03 (docs/api/openapi.yaml). | La imagen Docker se construyó correctamente. Queda pendiente probar la integración con los demás microservicios, la validación de JWT y los cambios de estado. |
## Quintero Rico Luis David

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|


## Rivas Piloso Dayver Yahir

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
| 08/12/2026 | Subí el gateway Nginx (src/gateway): rutas a los tres servicios, /api/resources reescrita a /api/v1/solicitudes, límite de 100 peticiones por minuto por IP, registro de cada petición con la réplica que la atendió y el puerto 8081 sin límite para B3. Lo subo un día tarde: el lunes no alcancé. | Lo probé en Docker con servicios falsos. /api/resourcesXYZ entraba como si fuera /api/resources, así que cambié las rutas a expresiones regulares y ahora da 404. También revisé que salga 429 después de unas 20 peticiones seguidas, 503 con un servicio apagado y que con 3 réplicas reparte en orden entre las tres. |

