# Cuentas Claras

Aplicación web para llevar el control de gastos personales: registra ingresos y gastos, fija presupuestos por categoría con alertas cuando se acerca el límite y define metas de ahorro. Proyecto del ACA de Ingeniería Web (CUN).

**Autor:** Jonatan Albenio Medina Sandoval

## Qué hace

- Registro e inicio de sesión (contraseñas cifradas con BCrypt, token JWT).
- Movimientos de gasto e ingreso con filtro por mes.
- Presupuestos mensuales por categoría con tres niveles de alerta: dentro del límite, cerca del límite (desde el 80 %) y superado.
- Metas de ahorro con aportes y porcentaje de avance.
- Panel con ingresos, gastos, balance y gasto por categoría.
- Cada usuario solo ve y modifica sus propios datos.

## Tecnologías

| Parte | Tecnología |
|---|---|
| Front | Angular 22 (componentes independientes, signals, formularios reactivos) |
| Back | Spring Boot 4.2, Java 21, Spring Security, JDBC |
| Base de datos | PostgreSQL 17 con migraciones Flyway (5 tablas) |
| Pruebas | JUnit 5 + MockMvc (back, 14 pruebas), Vitest (front, 12 pruebas), JaCoCo |
| Contenedores | Docker Compose para la base de datos local; `Dockerfile` de la API listo para empaquetarla |

## Cómo ejecutarlo en local

Todo el proyecto corre en el equipo, sin servicios en la nube.

Requisitos: Java 21 o superior, Node 22 o superior y Docker (con Docker Desktop abierto).

Abre tres terminales en la carpeta del repositorio:

```bash
# 1. Base de datos PostgreSQL (puerto 5433)
docker compose up -d db

# 2. API (puerto 8080)
cd gastos-api
./mvnw spring-boot:run          # en PowerShell: .\mvnw spring-boot:run

# 3. Front (puerto 4200)
cd gastos-web
npm install
npm start
```

Abre http://localhost:4200, crea una cuenta y empieza a registrar movimientos. Las migraciones de Flyway crean las tablas al arrancar la API por primera vez, y cada usuario nuevo recibe sus categorías iniciales al registrarse.

Para comprobar que la API está viva: http://localhost:8080/actuator/health debe responder con `"status":"UP"`.

### Configuración

La API trae valores por defecto pensados solo para desarrollo local (la base `gastos` con usuario `gastos`). Se pueden cambiar con variables de entorno: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGIN` y `PORT`.

El perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`) no tiene valores por defecto: si falta alguna de esas variables, la API no arranca. Así el secreto de ejemplo nunca queda en un entorno real.

### Si algo falla

| Síntoma | Causa probable y solución |
|---|---|
| `docker compose` no conecta | Docker Desktop está apagado; ábrelo y espera a que diga que está en ejecución. |
| La API dice que no puede conectar a la base | La base usa el puerto **5433**, no el 5432. Si ya tienes un PostgreSQL instalado en el 5432, no hay conflicto. Revisa que el contenedor `gastos-db` esté arriba con `docker ps`. |
| Puerto 8080 u 4200 ocupado | Cierra el programa que lo usa o cambia el puerto de la API con la variable `PORT`. |
| Error PKIX al descargar dependencias de Maven (Windows con proxy o antivirus) | Ejecuta antes `set MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` (PowerShell: `$env:MAVEN_OPTS="-Djavax.net.ssl.trustStoreType=Windows-ROOT"`). |
| El front carga pero no muestra datos | La API no está corriendo en el puerto 8080; el front la busca en `gastos-web/src/app/core/config.ts`. |

## Pruebas

```bash
cd gastos-api && ./mvnw verify                 # 14 pruebas del back + cobertura (target/site/jacoco/index.html)
cd gastos-web && npx ng test --watch=false     # 12 pruebas del front
```

### Pruebas de la API con Postman

En `gastos-api/postman/cuentas-claras.postman_collection.json` hay una colección con 12 peticiones y sus pruebas automáticas. Con la API y la base arriba:

1. En Postman: **Import** y elige ese archivo.
2. Deja la variable `baseUrl` en `http://localhost:8080`.
3. Ejecuta la colección completa con **Run collection**. Las peticiones van en orden: la primera registra un usuario nuevo con un correo distinto en cada corrida y guarda el token para las siguientes.

Cubre registro, login con clave incorrecta (se rechaza), categorías, movimientos, un monto en cero (devuelve 400), presupuesto con alerta, metas con aporte, resumen y una petición sin token (devuelve 401).

## Modelo de datos

`users` 1—N `categories` 1—N `transactions`; `budgets` (usuario, categoría de gasto y mes) y `goals` (metas de ahorro) también pertenecen a un usuario.

## Endpoints principales

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Crear cuenta e ingresar (devuelven el token) |
| GET/POST/PUT/DELETE | `/api/categories` | Categorías del usuario |
| GET/POST/PUT/DELETE | `/api/transactions` | Movimientos (filtros `month`, `categoryId`, `type`) |
| GET/POST/DELETE | `/api/budgets` | Presupuestos del mes con su nivel de alerta |
| GET/POST/DELETE | `/api/goals`, POST `/api/goals/{id}/contributions` | Metas de ahorro y aportes |
| GET | `/api/summary?month=aaaa-mm` | Resumen del mes |
