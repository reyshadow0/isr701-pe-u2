# Bitácora · PE-U2 (grupo CLQR)

Cada integrante escribe **solo en su sección**, con sus palabras, una línea por cada día que trabajó: fecha, qué
hizo, qué problema tuvo y cómo lo resolvió. Así nadie edita la parte de otro y Git no marca conflictos. Cada fila
es una sesión de trabajo; si trabajaron juntos, empieza «Qué hice» con «Presentes: …» y los nombres.

## Castro Coello Mario Sebastián

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
|10/12/2026|agregué capturas de pantalla sobre que todos los contenedores estén en healthy, otra captura de portainer, y otra captura de caída y recuperación.Tambien se corrio el experimento B2 y se genero su tabla y su grafico.|Tuve un problema al arrancar el docker compose pero fue solucionado con claves temporales puestas en .env pero que estarán en el .gitignore|


## Loor Suárez Steffanny del Rocío

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
| 07/12/2026 | Integré el código base del resource-service al repositorio de la práctica. Revisé el Dockerfile multietapa y comparé las rutas REST con el contrato OpenAPI de FORM-TL-03 (docs/api/openapi.yaml). | La imagen Docker se construyó correctamente. Queda pendiente probar la integración con los demás microservicios, la validación de JWT y los cambios de estado. |
| 08/12/2026 | Registré las actividades del día anterior en la bitácora. Incorporé el Dockerfile de una etapa y el script de medición para realizar el experimento B1. También definí las hipótesis sobre el tamaño de las imágenes, los tiempos de construcción y el arranque. | Revisé el procedimiento de medición de ambas variantes. Me quedó pendiente ejecutar el experimento para comprobar las hipótesis planteadas. |
| 09/12/2026 | Documenté los fundamentos de contenerización en 02d-contenedores.tex y la implementación del contrato REST del microservicio Solicitudes en 05a-resource-contrato.tex. | Tuve un problema al subir los cambios porque mis compañeros habían actualizado el repositorio. Hice un git pull y pude subir mis archivos. |
| 10/12/2026 | Documenté las instrucciones del Dockerfile multietapa en 06-dockerfile.tex y el escalamiento del microservicio de Solicitudes en 11d-replicas.tex. | Revisé los Dockerfiles de los otros dos microservicios para comprobar que las instrucciones coincidieran con lo documentado. |
| 11/12/2026 | Levanté los contenedores con Docker Compose y ejecuté tres corridas de B1 por cada variante. Generé los registros CSV, la tabla, el gráfico y tomé tres capturas de evidencia. Más tarde analicé los resultados y redacté las conclusiones de B1. Completé el registro de mi bitácora con las actividades realizadas durante la semana. | Tuve que configurar mi archivo .env para levantar los contenedores. Después noté que la tabla y el gráfico mostraban MB en lugar de MiB, corregí la unidad en el script y los volví a generar. |
## Quintero Rico Luis David

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
| 10/12/2026 | Integré el microservicio de usuarios y autenticación (src/auth-service) con registro, inicio de sesión usando hash BCrypt, emisión/validación de JWT de 1 hora y su Dockerfile multietapa en el puerto 8001. | Revisé que las variables de entorno de application.properties coincidieran con docker-compose.yml (DB_HOST, DB_NAME, DB_USER, DB_PASSWORD y JWT_SECRET) y que los claims del token incluyeran sub (UUID), rol, nombre y correo requeridos por resource-service. Queda pendiente integrar notification-service y ejecutar las pruebas de los tres flujos. |
| 10/12/2026 | Integré el microservicio de notificaciones (src/notification-service) en el puerto 8003 con su filtro de verificación JWT, endpoints POST/GET /api/notifications y su Dockerfile multietapa, y levanté el docker-compose completo en mi equipo. | El puerto 8080 estaba ocupado en mi máquina, así que ajusté GATEWAY_PUERTO=8090 en mi .env local y recreé el gateway; los ocho contenedores levantaron y los microservicios junto con el gateway quedaron en estado healthy. |
| 10/12/2026 | Incorporé la colección de Postman (docs/api/FORM-TL-03.postman_collection.json) con las 16 peticiones de los tres flujos y sus validaciones de código y estructura, el script de ejecución automatizada con Newman (experimentos/pruebas-postman.ps1) y las secciones de fundamento REST/JWT e implementación de mis dos servicios. | Ajusté una pausa de 750 ms entre peticiones en la corrida con Newman para evitar el código 429 del límite de 100 peticiones por minuto en Nginx, y verifiqué que el JSON temporal de Newman se elimine al finalizar para no dejar tokens ni contraseñas en disco. |
| 12/12/2026 | Ejecuté las 5 iteraciones de los tres flujos con Newman (data/postman_pruebas.csv y data/entorno_cachyos-x8125.csv), generé docs/tablas/pruebas.tex, tomé las capturas en Postman y completé el análisis de pruebas, las secciones de discusión, las conclusiones y mi declaración de apoyo. | En las 80 peticiones pasaron las 220 de 220 pruebas (0 fallos). Comprobé que los rechazos 401 sin token responden en ~4–5 ms, mientras que registro y login rondan ~71 ms una vez caliente la JVM por el costo deliberado de BCrypt. |


## Rivas Piloso Dayver Yahir

| Fecha | Qué hice | Problemas y cómo los resolví |
|---|---|---|
| 08/12/2026 | Subí el gateway Nginx (src/gateway): rutas a los tres servicios, /api/resources reescrita a /api/v1/solicitudes, límite de 100 peticiones por minuto por IP, registro de cada petición con la réplica que la atendió y el puerto 8081 sin límite para B3. Lo subo un día tarde: el lunes no alcancé. | Lo probé en Docker con servicios falsos. /api/resourcesXYZ entraba como si fuera /api/resources, así que cambié las rutas a expresiones regulares y ahora da 404. También revisé que salga 429 después de unas 20 peticiones seguidas, 503 con un servicio apagado y que con 3 réplicas reparte en orden entre las tres. |
| 09/12/2026 | Subí lo del martes con el ZIP nuevo: el script de B3 (experimentos/b3-carga.ps1), la imagen de hey, el análisis que corre en Docker (analysis/ y experimentos/analizar.ps1) y mi hipótesis H3, antes de medir. Los gráficos ahora salen en analysis/graficos. | El ZIP nuevo venía sin mis cambios y los volví a poner: el calentamiento es del mismo tamaño que una corrida (con 100 solicitudes cada una de las 3 réplicas recibía unas 33), el script se detiene si las solicitudes no son múltiplo de los clientes, porque hey bota el resto, y la tabla de entorno escapa _ y & para no romper el LaTeX. Lo probé con datos de prueba que no subí. El commit del 08/12 salió con mi nombre mal escrito (Deyver); ya lo corregí en Git. |
| 10/12/2026 | Levanté el sistema completo en mi equipo, corrí B3 (3 configuraciones, 3 corridas de 500 solicitudes con 20 clientes) y generé la tabla y los dos gráficos con analizar.ps1. Escribí los resultados, la discusión del gateway, la conclusión de B3 y mi fila de IA, y subí las secciones del miércoles. | Los resultados salieron al revés de H3: con 3 réplicas el rendimiento bajó de 946 a 784 sol/s y el gateway sumó 8,9 ms en vez de menos de 2. Lo atribuyo a que todo corre en la misma CPU y a que Nginx abre una conexión nueva por petición. También vi que la JVM siguió calentando después del descarte y lo anoté en amenazas a la validez. |

