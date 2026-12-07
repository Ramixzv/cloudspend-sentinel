# CloudSpend Sentinel

Plataforma web para supervisar, analizar y optimizar los costos de servicios en la nube (AWS simulado):
panel financiero, importación de gastos desde CSV, presupuestos, detección de anomalías y recomendaciones de ahorro.
Cada cuenta de usuario ve únicamente sus propios datos.

Proyecto académico del curso **Gestión de Servicios TI** (UTP). Los datos de ejemplo son **simulados**.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Interfaz | HTML, CSS, JavaScript y Chart.js (se sirve desde el backend) |
| Backend | Java 21, Spring Boot, Spring Security, Flyway |
| Motor analítico | Python 3.11+, Pandas, FastAPI |
| Base de datos | PostgreSQL |

## Requisitos previos

- **Java 21** (JDK). No hace falta instalar Maven: el proyecto trae `mvnw`.
- **PostgreSQL 14 o superior**, encendido.
- **Python 3.11 o superior**.
- Un navegador moderno **con internet** (Chart.js se carga desde un CDN).

## Estructura de carpetas

```
Proyecto_Final_GestionTI/
├── backend/            Spring Boot: API REST y páginas web (src/main/resources/static)
├── motor-analitico/    Motor de análisis en Python (FastAPI + Pandas)
├── datos/              CSV de ejemplo para importar
├── LEEME.md
└── INICIAR.bat         Atajo para encender todo en Windows
```

## 1. Configuración inicial (solo la primera vez)

### 1.1 Base de datos
Crea una base vacía (por ejemplo desde pgAdmin o `psql`):

```sql
CREATE DATABASE cloudspend;
```

Las tablas se crean solas al arrancar el backend (migraciones Flyway).

### 1.2 Conexión del backend
Edita `backend/src/main/resources/application.properties` con tus datos de PostgreSQL:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/cloudspend
spring.datasource.username=postgres
spring.datasource.password=TU_CONTRASEÑA
```

### 1.3 Motor analítico (entorno de Python)

```powershell
cd motor-analitico
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

> Si PowerShell bloquea `Activate.ps1`, ejecuta antes:
> `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass`

## 2. Cómo ejecutar el proyecto

Se necesitan **dos terminales abiertas al mismo tiempo**.

**Terminal 1 — Motor analítico (puerto 8000)**

```powershell
cd motor-analitico
.\.venv\Scripts\Activate.ps1
uvicorn app.main:app --port 8000 --reload
```

**Terminal 2 — Backend en Java (puerto 8080)**

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Espera a que aparezca en la consola un mensaje como `Started ... in X seconds`.

**Atajo:** en Windows basta con hacer doble clic en `INICIAR.bat`. Abre las dos terminales y, cuando el servidor
está listo, abre el navegador automáticamente.

## 3. Abrir la aplicación

Entra a **http://localhost:8080**

> **Importante:** la aplicación se sirve desde el backend, por eso debe abrirse siempre desde esa dirección.
> No hace falta Live Server. Si alguien abre los archivos HTML con Live Server (puerto 55xx) o con doble clic,
> las páginas redirigen solas a `http://localhost:8080`; para que funcione, el backend debe estar encendido.

## 4. Guía rápida de prueba (para el evaluador)

1. En la página de inicio pulsa **Crear cuenta** (cualquier correo; contraseña de al menos 8 caracteres).
   Una cuenta nueva empieza **vacía**.
2. Ve a **Importar datos** y sube, en este orden:
   1. `datos/presupuestos.csv`
   2. `datos/consumo_diario.csv` (con la casilla de análisis automático marcada)
3. Revisa el **Dashboard**, **Gastos**, **Presupuestos**, **Alertas** y **Recomendaciones**.

Resultados esperados con los datos de ejemplo: 4 015 filas importadas, 11 recursos, 14 alertas y 3 recomendaciones
(ahorro potencial estimado de unos USD 218 al mes).

4. Para comprobar el aislamiento: cierra sesión, crea una **segunda cuenta** y verifica que su panel está vacío.
   Al volver a ingresar con la primera cuenta, sus informes siguen ahí.

## Puertos

| Servicio | Puerto | Dirección |
|---|---|---|
| Aplicación (backend + páginas) | 8080 | http://localhost:8080 |
| Motor analítico | 8000 | http://localhost:8000/docs |

## Solución de problemas

| Síntoma | Causa y solución |
|---|---|
| «No se pudo conectar con el servidor» al iniciar sesión | El backend no está encendido, o abriste la página desde otro puerto. Enciende el backend y entra a `http://localhost:8080`. |
| Error 503 al ejecutar el análisis | El motor de Python está apagado. Enciende la Terminal 1. |
| El backend no arranca y menciona la base de datos | PostgreSQL apagado, base inexistente o datos incorrectos en `application.properties`. |
| «Port 8080 was already in use» | Cierra el programa que usa el puerto, o agrega `server.port=8081` en `application.properties` y entra por ese puerto. |
| Error de Flyway («checksum mismatch») | Se modificó una migración ya aplicada. No edites los archivos de `db/migration`; si es necesario, recrea la base de datos. |
| Los gráficos no aparecen | Falta internet (Chart.js se descarga de un CDN). |
| `Activate.ps1` bloqueado | `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` |

## Archivos de datos de ejemplo

- `datos/consumo_diario.csv`: consumo diario de 11 recursos (EC2, RDS, S3 y CloudFront) durante 365 días.
- `datos/presupuestos.csv`: presupuesto mensual por servicio.
- `datos/generar_dataset.py`: regenera los datos con una semilla fija (`python generar_dataset.py`).

El formato de las columnas está documentado en `docs/modelo-de-datos.md` y la API en `docs/api-endpoints.md`.

## Verificación opcional del aislamiento entre cuentas

Con el backend (y el motor) encendidos:

```powershell
python probar_aislamiento.py --datos datos      # crea dos cuentas de prueba y comprueba que no se ven entre sí
python auditar_filtros.py backend\src\main\java\com\cloudspend\backend   # revisa el código en busca de consultas sin filtro por usuario
```