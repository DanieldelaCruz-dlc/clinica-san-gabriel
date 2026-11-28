# Despliegue en Supabase, Render/Railway y Vercel/Netlify

## 1. Crear la base de datos en Supabase

1. Crea un proyecto en Supabase y espera a que la base de datos esté disponible.
2. Abre **SQL Editor** en el panel del proyecto y crea una consulta nueva.
3. Copia el contenido completo de `database/clinica_san_gabriel_postgres.sql`, ejecútalo y confirma que finalice sin errores.
4. Comprueba en **Table Editor** que existan `especialidades`, `medicos`, `pacientes`, `citas`, `atenciones`, `roles` y `usuarios`.
5. En **Project Settings → Database**, copia los datos de conexión (host, puerto, base, usuario y contraseña). Usa el host/usuario correspondientes al modo de conexión seleccionado en Supabase; conserva SSL.

El SQL crea las tablas si no existen, agrega registros ficticios de demostración de forma condicional y sincroniza las secuencias de identidad después de insertar. No reemplaza ni migra tablas preexistentes con una estructura diferente. Para una base que ya contenga tablas, respalda los datos y verifica su esquema antes de ejecutarlo.

## 2. Desplegar el backend

1. Crea un servicio Docker en Render o Railway con la raíz del servicio configurada en `backend/`; el `Dockerfile` está allí y compila con Java 21.
2. Configura estas variables en el servicio:

| Variable | Valor |
|---|---|
| `DB_HOST` | Host de base de datos de Supabase |
| `DB_PORT` | `5432` (o el puerto provisto para el modo de conexión elegido) |
| `DB_NAME` | Nombre de la base, normalmente `postgres` |
| `DB_USER` | Usuario de la conexión de Supabase |
| `DB_PASSWORD` | Contraseña de la base de datos de Supabase |
| `JWT_SECRET` | Clave aleatoria Base64 de al menos 32 bytes |
| `CORS_ALLOWED_ORIGINS` | Uno o más orígenes frontend, separados por comas y sin `/` final |

Ejemplo de `CORS_ALLOWED_ORIGINS`:

```text
https://tu-app.vercel.app,https://tu-dominio.com
```

Genera un secreto JWT criptográficamente aleatorio (por ejemplo, con `openssl rand -base64 32`) y guárdalo únicamente como variable secreta del proveedor. No uses la clave vacía por defecto en producción. La URL JDBC requiere SSL (`sslmode=require`).

Render y Railway suelen proporcionar `PORT` para el contenedor; la aplicación lo usa automáticamente y también permite el ajuste `SERVER_PORT`. No expongas credenciales en el repositorio.

## 3. Desplegar el frontend

1. Antes de compilar, reemplaza el valor de `apiUrl` en `frontend/src/environments/environment.prod.ts` por la URL pública del backend, terminada en `/api` (por ejemplo, `https://tu-backend.onrender.com/api`). Angular incluye esta URL en el bundle de producción.
2. Crea el proyecto en Vercel o Netlify con `frontend/` como directorio raíz, `npm ci` como instalación y `npm run build` como comando de compilación.
3. Publica `dist/frontend/browser`. `frontend/vercel.json` y `frontend/public/_redirects` reescriben las rutas de la SPA a `index.html`.
4. Agrega el dominio final del frontend a `CORS_ALLOWED_ORIGINS` en el backend y vuelve a desplegar/reinicia ese servicio.

## 4. Desarrollo local

Configura las mismas variables `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD` apuntando a PostgreSQL. Como la URL predeterminada exige SSL, para una instancia local sin TLS establece `SPRING_DATASOURCE_URL` explícitamente con una URL PostgreSQL adecuada a esa instancia. En producción, conserva `sslmode=require`.

El origen local permitido por defecto es `http://localhost:4200`. Ejecuta el backend desde `backend/` con `.\mvnw.cmd spring-boot:run` y el frontend desde `frontend/` con `npm ci` y `npm start`.
