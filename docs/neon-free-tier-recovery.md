# Parfum — consumo responsable de Neon Free

## Incidente de noviembre de 2026

- En Neon se observaron **110,2 CU-horas** consumidas frente a **100 CU-horas** incluidas.
- Render mostró `PSQLException: Your account or project has exceeded the quota`.
- Los productos **no fueron borrados**: las consultas dejaron de funcionar al quedar Neon suspendido.
- El backend es un servicio **Render Starter siempre encendido**; la base de datos puede seguir durmiendo si no recibe consultas ni mantiene conexiones activas.
- Antes de este cambio, `spring.datasource.hikari.minimum-idle=1`, a diferencia de PixBen (`0`).

## Ajustes aplicados al backend

- `minimum-idle=0` mediante `DB_MIN_IDLE` para que Hikari no reserve conexiones permanentemente.
- `idle-timeout=60000` para liberar las conexiones inactivas aproximadamente después de un minuto (Hikari no garantiza el segundo exacto).
- `keepalive-time=0` para desactivar pings periódicos de Hikari.
- No se modifican contraseñas, cadenas de conexión, tablas, productos, pedidos, imágenes ni datos históricos.
- `/api/health` es independiente de PostgreSQL. Los endpoints de productos **sí** necesitan PostgreSQL.
- El cambio no garantiza por sí solo un consumo inferior a 100 CU-h: tráfico, bots, monitores externos, otras apps o configuraciones de Neon pueden impedir la suspensión.

## Comprobaciones manuales en Neon al renovar la cuota

1. Abrir el proyecto **parfum**, rama de producción, sección **Compute / Autoscaling**.
2. Verificar que **Scale to zero / Auto-suspend esté activado**. En Free el reposo es de unos 5 minutos, según las condiciones de Neon.
3. Para la carga baja actual, evaluar **mínimo 0,25 CU** y un máximo conservador (por ejemplo 0,5 CU), si el panel lo permite. Cambiar estos límites únicamente después de verificar que las consultas normales funcionan; un máximo muy bajo puede aumentar latencia.
4. En **Monitoring / Compute** observar si la base pasa a **Idle / Suspended** aproximadamente 5–10 minutos después de terminar las visitas, dejando margen para los cierres de Hikari.
5. Revisar el consumo diariamente durante la primera semana. La métrica relevante es **CU-hours**, no tamaño de almacenamiento ni visitas.
6. Confirmar `APP_CATALOG_SYNC=false` en Render; nunca habilitar reparaciones de catálogo automáticamente.
7. Revisar si existen monitores ajenos que consulten `/api/productos`, `/api/health/catalogo` o `/api/seo/sitemap.xml` a intervalos cortos. `/api/health` NO consulta PostgreSQL; preferirlo para monitoreo del proceso.
8. Si Neon no entra en reposo, recopilar gráfica **Active time / CU-hours**, conexiones y consultas, y buscar la fuente real antes de contratar un plan. Registrar valores, no publicar secretos.

## Verificación después de restablecerse la cuota

1. Revisar en Render que el despliegue del backend esté **Live** y sin nuevos errores de conexión.
2. Consultar `https://parfum-backend-jvcw.onrender.com/api/health` — confirma el proceso, no la base.
3. Consultar **una sola vez** `https://parfum-backend-jvcw.onrender.com/api/productos?page=0&size=1` — debe responder HTTP 200 y contener `content`; no repetir compulsivamente.
4. Abrir `https://parfum.com.pe/productos.html` y comprobar fichas, precios y navegación.
5. Sin tráfico de prueba, revisar unos minutos más tarde que **Compute** se haya suspendido.
6. Verificar mensualmente el margen de CU-horas y ajustar la arquitectura si la actividad real supera el presupuesto gratuito.

**Nota:** no se crean bases de datos alternativas ni se modifican las credenciales de Neon. La cuota y los límites de capacidad requieren revisión en la consola de Neon.
