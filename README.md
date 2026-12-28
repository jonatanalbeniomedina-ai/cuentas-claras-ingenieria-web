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
| Contenedores | Docker Compose para la base de datos local |

## Cómo ejecutarlo en local

Requisitos: Java 21 o superior, Node 22 o superior, Docker.

```bash
# 1. Base de datos (puerto 5433)
docker compose up -d db

# 2. API (puerto 8080)
cd gastos-api
./mvnw spring-boot:run

# 3. Front (puerto 4200)
cd gastos-web
npm install
npx ng serve
```

Abre http://localhost:4200 y crea una cuenta.

Variables de entorno de la API (todas tienen un valor para desarrollo local): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGIN`, `PORT`. En producción hay que definir `JWT_SECRET` con un valor propio.

## Pruebas

```bash
cd gastos-api && ./mvnw verify      # pruebas del back + informe de cobertura (target/site/jacoco)
cd gastos-web && npx ng test --watch=false
```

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
