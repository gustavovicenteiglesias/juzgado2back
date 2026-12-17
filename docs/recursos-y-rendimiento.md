# Presupuesto inicial y carga sintética

Linux amd64 en WSL2, Ubuntu 22.04, unos 7,8 GiB disponibles para Linux, Docker Engine 29.1.3 y Compose 2.40.3. MySQL 8.4.5 local con TLS. Estas mediciones no reproducen la latencia de RDS, el almacenamiento, la contención de los vecinos ni los créditos de CPU de EC2.

| Servicio | Límite de memoria | CPU máxima | Observado |
|---|---:|---:|---|
| API | 1 GiB | 1,25 vCPU | 274 a 282 MiB antes de carga en frío, pico 366 MiB |
| SPA | 64 MiB | 0,25 vCPU | pico 12,6 MiB |
| Total de límites de destino | 1088 MiB | 1,50 vCPU | no incluye Docker, proxy, SO ni otras aplicaciones |

La JVM detectó un heap máximo estimado de 545,25 MiB con MaxRAMPercentage=55 e InitialRAMPercentage=12. Queda margen para metaspace, hilos, buffers, JIT, fuentes, archivos temporales y Jasper. El tmpfs de 128 MiB también consume memoria del contenedor. Usar 24 hilos máximos de Tomcat, 2 procesadores visibles por JVM, mínimo de una conexión y máximo inicial de seis. No reservar dos ambientes completos sin sumar vecinos y verificar concurrencia en la máquina de 2 vCPU y 8 GB. Los límites no garantizan capacidad.

## Evidencia

Ejecutar desde el backend con el laboratorio activo. El contador CPU incluye el ingreso OIDC, lectura de métricas y posibles healthchecks. El cronómetro del script excluye el ingreso. No dividir ambos para inferir un porcentaje preciso.

```bash
dc() { docker compose -f compose.integration.yaml "$@"; }
medir() {
  for s in api web; do
    dc exec -T "$s" sh -c 'cat /sys/fs/cgroup/memory.current /sys/fs/cgroup/memory.peak /sys/fs/cgroup/memory.events /sys/fs/cgroup/cpu.stat'
  done
}
medir
python3 deploy/lab/check.py
medir
python3 deploy/lab/check.py
medir
docker stats --no-stream $(dc ps -q)
```

Cuatro sesiones concurrentes con la misma cuenta sintética, 15.802 infracciones, nueve PDF, dieciocho consultas agregadas y un XLSX por tanda. Se valida respuesta, formato y métricas, sin imprimir cookies ni contenido. Una primera configuración de cuatro conexiones y 5 s produjo un 500 por espera de Hikari en el oficio durante el arranque en frío. Se amplió a seis y 15 s sin alterar consultas. No se aisló el efecto de cada ajuste.

| Ronda tras el ajuste | Éxitos | Tiempo | CPU API / web en segundos | Pico acumulado API | Dashboard por petición | XLSX |
|---|---:|---:|---:|---:|---:|---:|
| Fría | 28/28 | 11,86 s | 15,77 / 0,108 | 350,7 MiB | 249–603 ms | 286 ms |
| Caliente | 28/28 | 3,87 s | 4,91 / 0,039 | 365,7 MiB | 245–524 ms | 278 ms |
| Nueva JVM y base recreada | 28/28 | 10,08 s | 13,45 / 0,089 | 360,9 MiB | 245–634 ms | 413 ms |

Los cuatro primeros PDF tardaron hasta 8,04 s en frío. En caliente el más lento fue el convenio con 1,063 s. Sin eventos OOM ni hits del límite de memoria en la última comprobación. Las muestras son breves. No representan un percentil de servicio ni una prueba prolongada. Repetir en ensayo con tráfico representativo, convenios simultáneos, conexiones activas y pendientes, CPU throttling, GC, memoria de vecinos, latencias p95/p99 y errores. Si hay esperas investigar duración de transacciones y conexiones adicionales de informes antes de subir el pool. No aumentar el heap ante presión nativa.

## SPA

Vite informó 736,34 kB en el bloque JS principal, 231,67 kB gzip, por encima del aviso de 500 kB. El dashboard ya se carga aparte, 24,11 kB y 8,72 kB gzip. Nginx comprime y permite caché larga de assets con hash. El HTML se revalida. Conservar funcionalidad y umbral, medir descarga y ejecución en equipos municipales y evaluar división de dependencias sólo si la carga inicial lo justifica.
