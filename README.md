# API de Franquicias

API REST **reactiva** para gestionar franquicias, sus sucursales y los productos de cada sucursal.

- **Spring Boot 4 + WebFlux** con endpoints funcionales (`RouterFunction`) y Project Reactor.
- **MongoDB** (reactivo) como persistencia; en la nube, **MongoDB Atlas** aprovisionado con **Terraform**.
- Empaquetado con **Docker** (imagen multi-stage) y **docker-compose** para desarrollo local.
- Modelo de dominio **inmutable** (records de Java) y estilo **funcional**: cada operación es una
  transformación pura `Franchise -> Franchise`.

## Arquitectura

```
src/main/java/com/franquicias/api
├── domain                 # Núcleo del negocio, sin dependencias de Spring
│   ├── model              # Franchise, Branch, Product, BranchTopProduct (records inmutables)
│   ├── exception          # NotFound (404), Conflict (409), InvalidData (400)
│   └── port               # FranchiseRepository (puerto de salida)
├── application            # FranchiseUseCase: orquesta los casos de uso con Mono/Flux
└── infrastructure
    ├── persistence        # Adaptador MongoDB reactivo (documentos + mapper)
    └── web                # Router funcional, handler, DTOs y manejo de errores
```

Arquitectura hexagonal (puertos y adaptadores): el dominio no conoce Mongo ni HTTP.

**Decisiones de diseño**

- Las sucursales y productos se **embeben** en el documento de la franquicia. Así cada operación
  se guarda de forma atómica en un solo documento y la consulta de "producto con más stock" no
  necesita joins.
- Concurrencia: **bloqueo optimista** (`@Version`) con reintentos (backoff) si dos peticiones
  modifican la misma franquicia a la vez.
- Nombres únicos (sin distinguir mayúsculas): franquicias a nivel global (índice único en Mongo),
  sucursales dentro de su franquicia y productos dentro de su sucursal.
- El stock debe ser un entero `>= 0`.
- En "producto con más stock por sucursal", si hay empate se devuelve el primero que se agregó, y
  las sucursales sin productos no aparecen en la respuesta.

## Endpoints

Base: `http://localhost:8080/api/franchises`

| Método | Ruta | Descripción | Cuerpo |
|---|---|---|---|
| POST | `/api/franchises` | Crear franquicia | `{"name": "..."}` |
| GET | `/api/franchises` | Listar franquicias | – |
| GET | `/api/franchises/{franchiseId}` | Consultar una franquicia | – |
| PATCH | `/api/franchises/{franchiseId}/name` | Actualizar nombre de franquicia *(extra)* | `{"name": "..."}` |
| POST | `/api/franchises/{franchiseId}/branches` | Agregar sucursal | `{"name": "..."}` |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/name` | Actualizar nombre de sucursal *(extra)* | `{"name": "..."}` |
| POST | `/api/franchises/{franchiseId}/branches/{branchId}/products` | Agregar producto | `{"name": "...", "stock": 10}` |
| DELETE | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}` | Eliminar producto | – |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}/stock` | Modificar stock | `{"stock": 25}` |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}/name` | Actualizar nombre de producto *(extra)* | `{"name": "..."}` |
| GET | `/api/franchises/{franchiseId}/top-stock-products` | Producto con más stock por sucursal | – |

Códigos de respuesta: `201` al crear (con cabecera `Location`), `200` al consultar/modificar, `204` al
eliminar, `400` datos inválidos, `404` recurso inexistente, `409` nombre duplicado.

Ejemplo de respuesta de `top-stock-products`:

```json
[
  { "branchId": "7c1e…", "branchName": "Centro", "productId": "a90f…", "productName": "Gaseosa", "stock": 50 },
  { "branchId": "d42b…", "branchName": "Norte",  "productId": "11ce…", "productName": "Hamburguesa", "stock": 7 }
]
```

Errores:

```json
{ "timestamp": "2026-12-18T15:00:00Z", "status": 404, "error": "Not Found",
  "message": "No existe la franquicia con id 123", "path": "/api/franchises/123" }
```

## Ejecución local

### Requisitos

- Docker y Docker Compose **o** Java 21 + una instancia de MongoDB.
- No hace falta instalar Maven: el proyecto incluye el wrapper `./mvnw`.

### Opción 1: Docker Compose (recomendada)

Levanta MongoDB y la API:

```bash
docker compose up -d --build
```

La API queda en `http://localhost:8080`. Si ese puerto está ocupado, elige otro con
`API_PORT=8085 docker compose up -d --build`. Para comprobar que está arriba:

```bash
curl http://localhost:8080/actuator/health
```

Para detener todo:

```bash
docker compose down
```

### Opción 2: Maven + MongoDB local

```bash
docker run -d --name mongo -p 27017:27017 mongo:7
```

```bash
./mvnw spring-boot:run
```

Por defecto se conecta a `mongodb://localhost:27017/franquicias`. Para otra base de datos, define la
variable de entorno `MONGODB_URI`. El puerto se cambia con `PORT` (por defecto `8080`).

### Pruebas

```bash
./mvnw test
```

Incluye pruebas del dominio, de los casos de uso (con `StepVerifier`) y de los endpoints (con
`WebTestClient`). No requieren MongoDB.

### Flujo de ejemplo con curl

```bash
F=$(curl -s -X POST localhost:8080/api/franchises -H 'Content-Type: application/json' -d '{"name":"Burger Co"}' | sed -E 's/.*"id":"([^"]+)".*/\1/')
B=$(curl -s -X POST localhost:8080/api/franchises/$F/branches -H 'Content-Type: application/json' -d '{"name":"Centro"}' | sed -E 's/.*"id":"([^"]+)".*/\1/')
curl -s -X POST localhost:8080/api/franchises/$F/branches/$B/products -H 'Content-Type: application/json' -d '{"name":"Papas","stock":10}'
curl -s -X POST localhost:8080/api/franchises/$F/branches/$B/products -H 'Content-Type: application/json' -d '{"name":"Gaseosa","stock":50}'
curl -s localhost:8080/api/franchises/$F/top-stock-products
```

El archivo [`requests.http`](requests.http) tiene todas las peticiones, listas para usar desde IntelliJ
o VS Code (extensión REST Client).

## Persistencia en la nube con Terraform (MongoDB Atlas)

La carpeta [`terraform/`](terraform) crea en MongoDB Atlas: un proyecto, un clúster (M0 gratuito por
defecto, sobre AWS `US_EAST_1`), un usuario de base de datos con permiso `readWrite` y la lista de IPs
permitidas.

1. Crea una API key de organización en Atlas (rol *Organization Project Creator*) y expórtala:

   ```bash
   export MONGODB_ATLAS_PUBLIC_KEY="<public-key>"
   export MONGODB_ATLAS_PRIVATE_KEY="<private-key>"
   ```

2. Configura las variables:

   ```bash
   cd terraform && cp terraform.tfvars.example terraform.tfvars
   ```

   Edita `terraform.tfvars` con tu `atlas_org_id` y tu IP pública en `allowed_cidr_blocks`.

3. Aprovisiona:

   ```bash
   terraform init && terraform apply
   ```

4. Conecta la API al clúster:

   ```bash
   export MONGODB_URI="$(terraform output -raw mongodb_uri)"
   ```

   ```bash
   cd .. && docker compose up -d --build api
   ```

Para eliminar la infraestructura: `terraform destroy`.

## Flujo de trabajo con Git

Se usó un flujo tipo *Git Flow*: `main` (estable), `develop` (integración) y ramas `feature/*`
integradas en `develop` con merges `--no-ff`, usando mensajes de commit convencionales
(`feat:`, `test:`, `build:`, `infra:`, `docs:`).
