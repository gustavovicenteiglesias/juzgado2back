# Etapa 2 · Seguridad crítica

16/12/2026 · Rama feature/aws-deployment en ambos proyectos. Bases verificadas juzgado2back a030c9d y juzgadoFront2026 0982686. Se tomaron como referencia la auditoría técnica, las propuestas de seguridad y dashboard y el plan de migración AWS.

**Resultado** · Se cerró el registro y la selección pública de roles, se aplicó autorización de servidor y se retiraron secretos y Log4j del paquete actual. Falta rotar los secretos expuestos antes de publicar. La revisión cubre código, dependencias y artefactos locales. No certifica el estado de producción.

## Cambios y trazabilidad

| Repositorio | Commit | Objetivo |
|---|---|---|
| Backend | c4b622d | Variables externas, validación de clave, exclusiones y retiro del log y PKCS#12 |
| Backend | bbb6f9b | Retirar starter Log4j, configuración y proveedor vulnerable |
| Backend | 4a30cac | Eliminar registro público y DTO que recibía roles |
| Backend | 2559c30 | Controles por método y rol, denegación por defecto, CORS centralizado y pertenencia de objetos |
| Backend | 009962b | Excluir hash de usuario de JSON y toString |
| Backend | 33913e0 | Pruebas MVC aisladas y verificación del paquete |
| Frontend | aeafdc3 | Dejar .env fuera de Git y documentar variable pública |
| Frontend | 28c0f95 | Resolver avisos dentro de los rangos del lockfile |
| Frontend | 46b1b83 | Corregir tres símbolos sin usar y agregar verificación de tipos, build y dist |

**Identidad** · Se mantiene signin, BCrypt, token Bearer y carga de permisos desde usuarios existentes. La única escritura de usuarios expuesta por los controladores era signup. No se agregó alta alternativa ni actualización de roles. En la etapa OIDC el vínculo con una identidad verificada deberá resolverse en servidor contra usuarios previamente habilitados y mantener esta misma matriz. Ver [permisos](matriz-endpoints-permisos.md).

**Backend** · spring-boot-starter-log4j2 era dependencia directa. log4j-core 2.12.1 llegaba transitivamente y se empaquetaba. El código usa SLF4J, sin API nativa Log4j requerida. Se reemplazó el proveedor por slf4j-jdk14 1.7.30 administrado por el BOM actual, sobre java.util.logging. Árbol Maven completo revisado antes y después. El árbol final y las bibliotecas del JAR no contienen Log4j. Se eliminó así el componente afectado por [CVE-2021-44228](https://logging.apache.org/security.html). Verificar formato y encaminamiento de logs en ensayo. Spring Boot permanece en 2.2.6.RELEASE. No se actualizaron Jasper ni plantillas.

**Frontend** · npm audit inicial con 23 paquetes afectados, 1 crítico, 16 altos, 5 moderados y 1 bajo. Dos pasadas compatibles de npm audit fix --package-lock-only --ignore-scripts, sin --force. La primera dejó siete moderados de la cadena typescript-eslint y minimatch, resueltos en la segunda. Axios 1.13.2 → 1.22.0, Router DOM 7.11.0 → 7.18.7, Vite 7.3.0 → 7.3.8, cross-spawn 7.0.6 → 7.1.2 y typescript-eslint 8.52.0 → 8.76.0. React sigue en 19.2.3. Sin cambio de versión mayor del framework. No quedan avisos npm que requieran una migración mayor a la fecha del control.

## Evidencia de pruebas

| Comprobación | Resultado |
|---|---|
| Maven 3.6.3, JDK 17, clean, dependency:tree y verify | Compilación y empaquetado correctos. 25 pruebas, 0 fallas, 0 errores, 0 omitidas |
| Spring MVC con filtros reales y repositorios simulados | Registro cerrado, login con BCrypt, roles del servidor, JWT, 401, 403, lectura autorizada, alta de convenio y PUT válidos, rechazo de IDs y recibos cruzados, contenido público y privacidad de hash |
| scripts/check_jar.py | Marcadores externos presentes, sin archivos privados ni Log4j detectados en paquete |
| npm ci y npm audit completo y --omit=dev | Instalación reproducible, 0 avisos en ambos controles |
| npm run test:security | tsc -b, Vite y control de dist correctos con datos sintéticos. Aviso de tamaño del JS principal de 734,97 kB |
| npm run lint | Pendiente, 11 errores y 2 advertencias, entre ellos uso de any. No se desactivaron reglas |
| Revisión de secretos | Se contrastaron archivos versionados y recursos generados con los valores retirados sin imprimirlos. Las coincidencias genéricas de URL JDBC de los verificadores son patrones de detección |

Los pasos de reproducción figuran en [configuración externa](configuracion-externa.md). El test anterior de carga de contexto se sustituyó por pruebas web aisladas para evitar inicializar un datasource externo.

## Limitaciones y orden de cierre

1. Completar [rotación](rotacion-credenciales.md) y revisión de cuentas. Los objetos históricos conservan información sensible.
2. Confirmar si se necesita segmentación por oficina o jurisdicción. La lectura y descarga de PDF por MODERATOR, incluidos los recibos, ya están aprobadas. Solo ADMIN puede escribir datos de negocio. Las únicas operaciones públicas de la API son POST /api/auth/signin y GET /api/test/all.
3. Ensayar en entorno aislado el arranque con MySQL, persistencia de cuotas, concurrencia, PDF y flujos del navegador. No se abrieron conexiones a bases reales, no se renderizaron reportes ni se desplegó. No se modificó el dashboard ni se implementó OIDC.
4. Mantener como pendientes la revisión integral de vulnerabilidades Maven, modernización de Spring y JJWT, migración de localStorage a sesión con CSRF, revisión de CORS por ambiente y saneamiento de lint. El alcance de esta etapa no incluye cambiar reglas contables, borrado histórico ni modelos financieros.
