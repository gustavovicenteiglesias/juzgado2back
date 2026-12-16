# Configuración externa

Etapa 2 · Usar los .env.example de cada proyecto como inventario. No copiar credenciales existentes al repositorio ni a variables del frontend.

| Backend | Requisito |
|---|---|
| DB_URL | URL JDBC de MySQL sin usuario ni contraseña. Usar solo un origen aislado para pruebas |
| DB_USERNAME | Cuenta de aplicación con privilegios mínimos |
| DB_PASSWORD | Secreto externo de esa cuenta |
| JWT_SECRET | Base64 estándar de al menos 64 bytes aleatorios, sin saltos de línea. Exclusivo de este sistema y ambiente |

Spring recibe las variables en el entorno del proceso. Un .env en disco no se carga automáticamente con este proyecto. Configurar el entorno del IDE, servicio o gestor de secretos. No imprimir el entorno ni guardar valores en argumentos, imágenes o logs. Revisar también cualquier sobrescritura SPRING_DATASOURCE_* o de propiedades Spring de mayor precedencia. En Windows evitar persistir secretos globales de usuario o equipo.

Se mantienen BCrypt, JWT HS512, expiración de 24 h, puerto 9537 y ddl-auto=none. Una clave anterior corta o con codificación inválida impedirá arrancar. Aprovisionar una nueva clave antes de probar el servicio. Las cuentas y los hashes actuales no cambian. Una clave nueva requiere volver a iniciar sesión. Se retiró el almacén PKCS#12 del empaquetado. La terminación TLS futura debe configurarse externamente.

**Frontend** · VITE_API_URL es pública, se incorpora al ejecutar Vite y debe apuntar a la base de API con /api. El ejemplo usa /api para publicación bajo el mismo origen. En desarrollo con dos puertos debe configurarse el origen de prueba completo o un proxy local. El .env anterior sigue solo en la copia local del frontend y debe revisarse antes de iniciar la aplicación. No ejecutar el cliente contra el servicio real para probar.

## Comprobación aislada

Usar JDK 17 para reproducir el ensayo con Maven 3.6.3, Python 3 para el control de empaquetado y Node 24 con npm 11 para la interfaz. En PowerShell desde cada repositorio.

**Backend**

```powershell
.\mvnw.cmd -B clean org.apache.maven.plugins:maven-dependency-plugin:3.6.1:tree "-DoutputFile=target/tree.txt" verify
python scripts/check_jar.py
```

La suite MVC crea una clave efímera y simula usuarios, repositorios y DataSource. No necesita una base real. El verificador exige marcadores de configuración en el JAR, comprueba archivos sensibles, patrones y dependencias Log4j. Si se suministran variables al control, usar solo identificadores sintéticos únicos de prueba.

**Frontend**

```powershell
$env:VITE_API_URL = '/api'
$env:JWT_SECRET = [guid]::NewGuid().ToString()
$env:DB_PASSWORD = [guid]::NewGuid().ToString()
npm.cmd ci --ignore-scripts --no-fund --no-audit
npm.cmd audit
npm.cmd audit --omit=dev
npm.cmd run test:security
```

Ejecutar en consola de prueba separada con entorno limpio. Los dos valores aleatorios del ejemplo sirven para detectar filtraciones durante la compilación. Nunca proporcionar secretos reales a la construcción del frontend. El control ejecuta TypeScript, Vite y scripts/check-dist.mjs. ESLint se ejecuta aparte con npm run lint. Los controles por patrones no reemplazan revisión de cambios, historial y cadena de suministro.
