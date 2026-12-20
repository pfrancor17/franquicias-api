# franquicias-api

API para manejar franquicias, sus sucursales y los productos de cada sucursal.

Stack: Java 21, Spring Boot 4 con WebFlux (reactivo), MongoDB, Docker, Swagger y Terraform (AWS + MongoDB Atlas).

## Cómo está organizado

```
src/main/java/com/franquicias/api
├── domain           modelo (Franchise, Branch, Product), excepciones y el puerto del repositorio
├── application      casos de uso (FranchiseUseCase)
└── infrastructure
    ├── persistence  adaptador de MongoDB
    └── web          rutas, handler y manejo de errores
```

Algunas decisiones que tomé:

- **Reactivo de punta a punta**: WebFlux + el driver reactivo de Mongo. Los endpoints están hechos con
  `RouterFunction` en vez de `@RestController`.
- **Modelo inmutable**: las entidades son `record`. Agregar una sucursal o cambiar un stock devuelve una
  franquicia nueva, así la lógica queda en el dominio y es fácil de probar.
- **Un documento por franquicia**: las sucursales y productos van embebidos. Cada cambio se guarda en una
  sola escritura y la consulta del producto con más stock no necesita joins.
- **Concurrencia**: el documento tiene `@Version`. Si dos requests modifican la misma franquicia al mismo
  tiempo, el segundo reintenta en vez de pisar al primero.
- **Validaciones**: nombres obligatorios y únicos (sin importar mayúsculas) dentro de su nivel, y stock >= 0.
- En el producto con más stock, si hay empate se devuelve el que se agregó primero. Las sucursales sin
  productos no salen en el resultado.

## Endpoints

| Método | Ruta | Body |
|---|---|---|
| POST | `/api/franchises` | `{"name": "..."}` |
| GET | `/api/franchises` | |
| GET | `/api/franchises/{franchiseId}` | |
| PATCH | `/api/franchises/{franchiseId}/name` | `{"name": "..."}` |
| POST | `/api/franchises/{franchiseId}/branches` | `{"name": "..."}` |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/name` | `{"name": "..."}` |
| POST | `/api/franchises/{franchiseId}/branches/{branchId}/products` | `{"name": "...", "stock": 10}` |
| DELETE | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}` | |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}/stock` | `{"stock": 25}` |
| PATCH | `/api/franchises/{franchiseId}/branches/{branchId}/products/{productId}/name` | `{"name": "..."}` |
| GET | `/api/franchises/{franchiseId}/top-stock-products` | |

Respuestas: `201` al crear (con header `Location`), `200` al consultar o modificar, `204` al eliminar,
`400` si los datos no son válidos, `404` si no existe y `409` si el nombre ya está usado.

Ejemplo de `top-stock-products`:

```json
[
  { "branchId": "7c1e…", "branchName": "Centro", "productId": "a90f…", "productName": "Gaseosa", "stock": 50 },
  { "branchId": "d42b…", "branchName": "Norte", "productId": "11ce…", "productName": "Hamburguesa", "stock": 7 }
]
```

Con la app corriendo, la documentación en Swagger está en `http://localhost:8080/swagger-ui.html`
(ahí se pueden probar todos los endpoints desde el navegador). También dejé
[`requests.http`](requests.http) con todas las peticiones para IntelliJ o VS Code.

## Requisitos

| Para | Necesitas |
|---|---|
| Correr la API con Docker | Docker (con Docker Compose) |
| Correr la API sin Docker o las pruebas | Java 21 y Docker (para Mongo y Testcontainers) |
| Desplegar en la nube | Terraform >= 1.6, AWS CLI, Docker y una cuenta de MongoDB Atlas |

No hace falta instalar Maven, el proyecto trae el wrapper (`./mvnw`, o `mvnw.cmd` en Windows).

## Correrlo local

```bash
git clone https://github.com/pfrancor17/franquicias-api.git
cd franquicias-api
docker compose up -d --build
```

Esto levanta Mongo y la API en `http://localhost:8080`. Si algún puerto está ocupado se puede cambiar:
`API_PORT=8085 MONGO_PORT=27018 docker compose up -d --build`.

Para ver que esté arriba:

```bash
curl http://localhost:8080/actuator/health
```

Para detenerlo: `docker compose down` (agrega `-v` si también quieres borrar los datos de Mongo).

Sin Docker para la API (solo para Mongo):

```bash
docker run -d -p 27017:27017 mongo:7
./mvnw spring-boot:run
```

Variables de entorno: `MONGODB_URI` (por defecto `mongodb://localhost:27017/franquicias`) y `PORT`
(por defecto `8080`).

### Pruebas

```bash
./mvnw test
```

- Unitarias: dominio, casos de uso (`StepVerifier`) y endpoints (`WebTestClient` con el caso de uso simulado).
- Integración: levantan la app completa contra un MongoDB real usando Testcontainers. Prueban el flujo
  completo, el índice único de nombres y que las escrituras concurrentes no se pierdan. Necesitan Docker
  abierto.

También corren en GitHub Actions en cada push.

### Prueba rápida con curl

```bash
F=$(curl -s -X POST localhost:8080/api/franchises -H 'Content-Type: application/json' -d '{"name":"Burger Co"}' | sed -E 's/.*"id":"([^"]+)".*/\1/')
B=$(curl -s -X POST localhost:8080/api/franchises/$F/branches -H 'Content-Type: application/json' -d '{"name":"Centro"}' | sed -E 's/.*"id":"([^"]+)".*/\1/')
curl -s -X POST localhost:8080/api/franchises/$F/branches/$B/products -H 'Content-Type: application/json' -d '{"name":"Papas","stock":10}'
curl -s -X POST localhost:8080/api/franchises/$F/branches/$B/products -H 'Content-Type: application/json' -d '{"name":"Gaseosa","stock":50}'
curl -s localhost:8080/api/franchises/$F/top-stock-products
```

## Despliegue en la nube (AWS + MongoDB Atlas)

No la dejé desplegada todo el tiempo para no generar costos, pero toda la infraestructura está en
Terraform, en la carpeta [`terraform/`](terraform), y se levanta con un solo comando:

- **MongoDB Atlas**: proyecto, clúster M0 (gratis) en AWS us-east-1, usuario de base de datos y lista de IPs.
- **AWS**: VPC con dos subredes públicas, ECR para la imagen, ECS Fargate (ARM64) para la API, un
  Application Load Balancer, Secrets Manager para la URI de Mongo y logs en CloudWatch.

```
Internet → ALB (puerto 80) → ECS Fargate (API :8080) → MongoDB Atlas
                                  ↑
                         imagen desde ECR, URI desde Secrets Manager
```

No usé NAT Gateway para ahorrar costos: las tareas salen por IP pública, pero solo aceptan tráfico del
balanceador. Como esas IPs cambian, Atlas queda abierto a `0.0.0.0/0` y se protege con usuario y clave.

### Pasos

1. Tener configurado el AWS CLI (`aws configure`) y una API key de organización de Atlas con rol
   *Organization Project Creator*:

   ```bash
   export MONGODB_ATLAS_PUBLIC_KEY="..."
   export MONGODB_ATLAS_PRIVATE_KEY="..."
   ```

2. Poner el id de la organización de Atlas:

   ```bash
   cp terraform/terraform.tfvars.example terraform/terraform.tfvars
   ```

3. Desplegar:

   ```bash
   ./scripts/deploy.sh
   ```

   El script crea el repositorio de ECR, construye y sube la imagen, y después aplica el resto de la
   infraestructura. Al final imprime la URL de la API.

Costo aproximado en AWS: unos USD 35 al mes (balanceador, Fargate e IPs públicas). Atlas M0 es gratis.
Para borrar todo:

```bash
cd terraform && terraform destroy
```

## Flujo de git

Trabajé con `main`, `develop` y ramas `feature/*` que se integran a `develop` con merge `--no-ff`. Cuando
`develop` está estable se pasa a `main` y se marca un tag de versión.
