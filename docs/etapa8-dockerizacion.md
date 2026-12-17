# Etapa 8 · Dockerización y preparación para AWS

Bases de feature/aws-deployment del backend 71db9eb y del frontend 2879ef1. La integración vive en el backend. El [procedimiento de instalación](despliegue-aws.md) asocia cada release con los dos SHA completos. Consultar [migración](migracion-base-datos.md), [recursos](recursos-y-rendimiento.md) y [rollback](rollback.md). Sin cambios en src, reglas, historial, dashboard o autenticación de destino. Sin acceso a infraestructura externa municipal.

## Imágenes

* API con Maven Wrapper 3.9.14, Temurin 21.0.13.1, compilador en etapa separada y JRE Ubuntu Noble como base final. UID/GID 10001, puerto 8080, salida estándar, verificación de /api/test/all, apagado ordenado de 25 s y gracia de 40 s. JAR idéntico en dos empaquetados, SHA-256 `757ea7aa50ca931960a7b32d3e9af820b6473bfac0f2ebfb2f1d2b8a66144abc`. 116 bibliotecas. Sin LocalOnly en producción.
* Web con Node 24, npm ci, ESLint sin advertencias, controles de sesión y artefacto, TypeScript y Vite. Nginx 1.30.9 con usuario nginx en 8080, /healthz, CSP de mismo origen, SPA y rutas reservadas que no caen en index.html. Los accesos de Nginx omiten URL y query. El inicio OIDC es navegación de nivel superior. Sin configuración secreta de Vite.
* Contextos por lista permitida, bases ancladas a digest, filesystem de ejecución de sólo lectura, tmpfs y capacidades descartadas. Ambos servicios de destino usan restart unless-stopped y logs locales rotados. Una reconstrucción posterior puede variar por parches del SO, metadatos de BuildKit y repositorios. Registrar el ID completo y promover la imagen ya verificada.
* La API del laboratorio incorpora exclusivamente en el target lab un registro OIDC restringido a localhost, con proveedor simulado en red interna, nonce, claves efímeras y código de un uso. Esta imagen y tests nunca se promueven. El proveedor otorga acceso sintético automáticamente. Mantener el puerto en loopback y cerrar al terminar.

## Reproducir en Linux amd64

Tener Docker, Compose v2, OpenSSL y Python 3, con ambos repositorios como carpetas hermanas. Usar un clon de prueba limpio. Confirmar libres el puerto 18443 y la subred 192.0.2.0/24. La descarga de herramientas ocurre al construir. Las pruebas Maven se ejecutan offline.

```bash
cd juzgado2back
sh deploy/lab/prepare.sh
dc() { docker compose -f compose.integration.yaml "$@"; }
dc --profile verify config -q
docker build --target production -t juzgado8-api:local .
dc --profile verify build tests api web
dc up -d --no-build --wait --wait-timeout 200
dc run -T --no-deps --rm tests
python3 deploy/lab/check.py
python3 deploy/lab/check.py
# Opcional con Chrome instalado. Playwright se instala fuera del proyecto funcional.
npm install --prefix target/browser8 --no-save --ignore-scripts playwright-core@1.66.0
NODE_PATH="$PWD/target/browser8/node_modules" node deploy/lab/browser.cjs
dc down
```

El proyecto juzgado-lab8 usa MySQL 8.4.5 con tmpfs y dos esquemas separados para suite y navegación. Para repetir la suite volver a crear el laboratorio desde cero con dc down y dc up. Conservar únicamente evidencias sintéticas necesarias de target/lab8/results, fuera de Git. El certificado local dura tres días, se regenera con prepare.sh antes de volver a crear los servicios. Usar https://localhost:18443. El script Python valida ese certificado. Chrome usa un perfil aislado, ignora el error del certificado autofirmado sólo durante la prueba local y bloquea orígenes externos. No copiar esa excepción al destino.

## Evidencia del 16 y 17 de diciembre de 2026

* 63 pruebas Maven aprobadas en Linux, 0 fallas, errores u omisiones. Incluyen permisos, persistencia, Jasper, OIDC y dashboard. ADMIN lee y escribe, MODERATOR lee y obtiene PDF, USER y PRENSA sin expedientes. Servicios web, API y MySQL saludables. Única publicación local de Traefik en 127.0.0.1:18443.
* Chrome completó /login, autorización, emisor local, callback, navegación a infracciones, carga directa de /dashboard y descarga Excel. Cookie JSESSIONID Secure, HttpOnly y SameSite=Lax. Logout sin CSRF devolvió 403, con token tuvo éxito y el dashboard posterior devolvió 401. El callback conservó host y HTTPS al simular X-Forwarded-Host y protocolo no confiables. Se validaron los dos dominios sólo con compose config. El laboratorio utiliza proveedor de archivos para Traefik sin montar docker.sock.
* Ensayo separado de la imagen final contra otro MySQL 8.4.5 interno con transporte seguro obligatorio, nombre mysqlverify en SAN, raíz sintética PKCS12 y deploy/rds.properties. Hikari abrió conexiones, salud correcta y 302 de inicio sin seguirlo a Google. No se probaron CA real, DNS, ACME, red proxy municipal, Portainer, cuentas reales, triggers con binlog de RDS ni recuperación externa.
* Tres tandas de 28 solicitudes exitosas tras ajustar Hikari, incluidos nueve PDF y un XLSX por ronda. Ver tiempos y el fallo inicial en [recursos](recursos-y-rendimiento.md).

## Fuentes y PDF

Se verificaron Liberation Sans Regular, Bold, Italic y Bold Italic mediante fc-list. Se sustituyen en la copia de compilación las referencias Arial y SansSerif y se configura la fuente predeterminada de Jasper. Sustituir sólo Arial perdía 11 palabras en el convenio. No se alteraron los JRXML en Git. El PDF sigue declarando Helvetica como en las referencias. La fuente de composición Java afecta el ajuste de líneas aun cuando el PDF declara otra fuente.

Comparación de target/lab8/results/pdf-samples con docs/pdf-sinteticos/despues mediante extracción de palabras ordenadas y rasterización a 144 dpi. El día 16 coincidieron dimensiones, una página y texto completo en los nueve. No se exige igualdad binaria del PDF.

| Documento | Resultado en la misma fecha |
|---|---|
| Cédula, cédula de titular y oficio | 0 píxeles distintos |
| Portada | 293 píxeles, variación vertical de hasta 0,65 pt |
| Convenio | 192 palabras conservadas, 76.344 píxeles y hasta 2,08 pt |
| Recibo, anticipo, cuota individual y cuotas | 46 palabras cada uno, 20.748 a 21.540 píxeles y hasta 1 pt |

El día 17 cambió la fecha de emisión. El oficio de referencia y el Linux del 16 muestran «miércoles 16 diciembre» sin año y el del 17 «jueves 17 diciembre 2026». Validar anchos de fechas largas y firmar conformidad de impresión antes del pase. Sin corrección de diseño en esta etapa.

Si la comparación impresa exige Arial, verificar licencia para servidor y las cuatro variantes fuera de Git. Construir un release independiente con --build-arg REPORT_FONT=Arial y etiqueta distinta que identifique la variante, por ejemplo SHA-arial, conservando en el manifiesto el SHA de origen. Extraer también deploy/arial.yaml del mismo commit. Definir ARIAL_DIR absoluto con el directorio autorizado de sólo lectura y usar `docker compose --env-file release.env -f compose.yaml -f deploy/arial.yaml` para todas las operaciones de ese release con BACKEND_SHA ajustado a la etiqueta. Comprobar con fc-list que las cuatro variantes son Arial en el contenedor y repetir los nueve PDF en un ensayo con ese montaje antes de aprobar. El overlay se validó sintácticamente. No se instalaron ni redistribuyeron archivos propietarios.

## Auditoría

OSV sin avisos para 157 referencias del árbol Maven y herramientas de empaquetado, cubriendo las 116 bibliotecas del JAR. npm audit completo y --omit=dev sin vulnerabilidades. Trivy sobre archivos docker save de las dos imágenes finales linux/amd64 con bases de vulnerabilidades y Java descargadas para la revisión. Se analizaron vulnerabilidades y secretos sin conectar el escáner al socket Docker.

| Imagen de ejecución | Críticas | Altas | Medias | Bajas | Secretos detectados por Trivy |
|---|---:|---:|---:|---:|---:|
| API | 0 | 0 | 50 | 13 | 0 |
| Web | 0 | 0 | 0 | 0 | 0 |

El primer análisis marcó CVE-2026-140044 en tres paquetes de BusyBox. Se actualizaron a 1.37.0-r32 y zlib a 1.4-r0. Los 63 hallazgos restantes son entradas de paquetes Ubuntu sin versión corregida informada, entre ellos GnuTLS, bibliotecas GCC, curl y OpenSSL. Mantener seguimiento, reconstruir al publicarse parches y repetir antes de promoción. No se presume que todos sean explotables ni que estén mitigados.

Se revisaron además las ocho capas API y once web por nombres de archivos sensibles y bloques PEM. El único patrón apareció en el binario libgnutls.so.30.37.1, idéntico por SHA-256 al de la base oficial anterior a copiar el proyecto. No se identificaron credenciales de aplicación. No publicar cachés, capas intermedias, informes crudos o imágenes del laboratorio. La auditoría de imágenes se limita a los dos entregables de ejecución. Revalidar también la infraestructura compartida con sus responsables.
