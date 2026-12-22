# Independent Makers Marketplace

A Spring Boot REST API for independent makers to publish seller profiles and handmade product listings, backed by JPA and a relational database.

---

## Project Structure

Base package: `edu.sst.independentmakersmarketplace`  
Entry point: `edu.sst.independentmakersmarketplace.IndependentMakersMarketplaceApplication`

```text
src/main/java/edu/sst/independentmakersmarketplace/
├── IndependentMakersMarketplaceApplication.java
├── controller/
│   ├── SellerProfileController.java       # /api/profiles
│   └── ProductController.java             # /api/listings
├── dto/
│   ├── SellerProfileCreateRequest.java
│   ├── SellerProfileReplaceRequest.java
│   ├── SellerProfilePatchRequest.java
│   ├── SellerProfileResponse.java
│   ├── ProductCreateRequest.java
│   ├── ProductReplaceRequest.java
│   ├── ProductPatchRequest.java
│   └── ProductResponse.java
├── entity/
│   ├── SellerProfile.java                 # seller_profiles + seller_profile_categories
│   └── Product.java                       # products + product_tags (FK owner_id -> seller_profiles.id)
├── repository/
│   ├── SellerProfileRepository.java       # findByEmailIgnoreCase, findDistinctByTag
│   └── ProductRepository.java             # findDistinctByTag, findByOwner_Id
└── service/
    ├── SellerProfileService.java
    └── ProductService.java
```

---

## Setup & Database Instructions

**Prerequisites:** Java 17 (Maven is bundled via `./mvnw`).

### Option 1: Default File-Backed Relational Database (Zero Setup, Persists Across Restarts)
By default (`src/main/resources/application.yml`), the application connects to a file-backed H2 relational database in PostgreSQL compatibility mode (`./data/independent_makers_marketplace.mv.db`), so all records survive application restarts with zero external setup:

```bash
./mvnw spring-boot:run
```

### Option 2: PostgreSQL
Create a local PostgreSQL database and run with the `postgres` profile (`src/main/resources/application-postgres.yml`):

```bash
createdb independent_makers_marketplace
SPRING_PROFILES_ACTIVE=postgres \
SPRING_DATASOURCE_USERNAME=postgres \
SPRING_DATASOURCE_PASSWORD=postgres \
./mvnw spring-boot:run
```

### Run Integration Tests
```bash
./mvnw test
```

---

## DTO & Update Decisions

1. **Entities stay out of controllers:** Controllers accept `*CreateRequest`, `*ReplaceRequest`, and `*PatchRequest` DTOs and return `*Response` DTOs. All entity mapping, owner validation, ID preservation, and conflict checks happen in the service layer.
2. **Owner field naming:** `Product` models the JPA `@ManyToOne` association as `owner` (joining on `owner_id`) so `ProductRepository.findByOwner_Id(Long ownerId)` binds directly to the entity relationship, while the DTOs expose `sellerId` to match the domain model.
3. **`PUT` (`replace`) vs `PATCH` (`patch`) & explicit `null` handling:**
   - **`PUT` (`*ReplaceRequest`)** supplies the **complete editable state** while preserving the generated `id`. Required fields (`shopName`, `email`, `categories` / `name`, `tags`, `sellerId`) must be provided; an explicit `null` on optional `description` clears it.
   - **`PATCH` (`*PatchRequest`)** performs a **partial update**. Both omitted fields and **explicit `null` values are treated as "leave unchanged"**, preserving the existing persisted field value. Any non-null field supplied in a `PATCH` request is validated (e.g., blank `shopName`, blank `name`, invalid `email`, or blank tag entries return `400 Bad Request`) before updating.
4. **Tag storage & search:** Tags and categories are stored via `@ElementCollection` join tables, trimmed and deduplicated case-insensitively on write. Both `findDistinctByTag` repository methods use custom JPQL with bound parameter `:tag` (`LOWER(...) = LOWER(:tag)`) to match a **complete tag without regard to case** and return each matching record once (`SELECT DISTINCT`).
5. **HTTP status codes:** Services throw `ResponseStatusException` combined with `@Valid` bean validation on request DTOs:
   - `201 Created` on `POST` create
   - `200 OK` on `GET`, `PUT`, `PATCH` (empty lists and searches return `[]`)
   - `400 Bad Request` on invalid input or blank search tag
   - `404 Not Found` on missing profile, missing listing, or unknown owner (including `GET /api/listings/by-owner/{ownerId}`)
   - `409 Conflict` on duplicate contact email (case-insensitive)

---

## Endpoint Reference & Examples

### Seller Profiles (`/api/profiles`)

| Method | Path | Controller Method | Status |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201` / `400` / `409` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200` / `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` / `400` / `404` / `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` / `400` / `404` / `409` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200` / `400` |

### Product Listings (`/api/listings`)

| Method | Path | Controller Method | Status |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201` / `400` / `404` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200` / `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200` / `400` / `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` / `400` / `404` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200` / `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200` / `404` |

### Sample Walkthrough (`curl`)

```bash
# 1. Create Clay Studio (201 Created)
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "shopName": "Clay Studio",
    "email": "clay@example.test",
    "description": "Makes ceramic kitchenware",
    "categories": ["ceramics"]
  }'

# 2. Create Glazed tea mug under Clay Studio (201 Created)
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Glazed tea mug",
    "description": "Handmade blue stoneware mug",
    "tags": ["drinkware"],
    "sellerId": 1
  }'

# 3. Mixed-case tag searches (200 OK)
curl "http://localhost:8080/api/profiles/search?tag=CeRaMiCs"
curl "http://localhost:8080/api/listings/search?tag=DRINKWARE"

# 4. Retrieve listings by owner (200 OK; 404 for unknown owner)
curl "http://localhost:8080/api/listings/by-owner/1"
```

### Postman Collection
Import [`postman/Lab02-Independent-Makers-Marketplace.postman_collection.json`](postman/Lab02-Independent-Makers-Marketplace.postman_collection.json) to run the full walkthrough, `PUT`/`PATCH` update checks, and `400`/`404`/`409` verification checklist.

---

## Verification Results

### 1. Automated Integration Tests (`./mvnw clean verify`)
Executed integration test suite — **3/3 passed, 0 failures, 0 errors**:
- **Sample walkthrough & CRUD:** Verified `POST` (`201`), `GET` list & by-ID (`200` with DTO fields), mixed-case exact tag search (`CeRaMiCs`, `DRINKWARE` matched; partial substrings `ceramic` and `drink` returned `[]`), and owner lookup (`GET /api/listings/by-owner/{ownerId}`).
- **PUT & PATCH rules:** Verified `PUT` replaces full editable state while preserving generated IDs, and `PATCH` with one updated field plus explicit `null` values updates only the supplied field and preserves all other fields.
- **Lookups & error cases:** Verified empty lists return `[]` (`200`), existing owner with 0 listings returns `[]` (`200`), unknown owner returns `404`, missing profile/listing returns `404`, duplicate email (case-insensitive `CLAY@EXAMPLE.TEST`) returns `409`, and invalid inputs/blank tags return `400`.

### 2. Persistence Across Restart Verification
Verified against the packaged JAR (`independent-makers-marketplace-0.1.0.jar`) backed by the file-based relational database:
- **Run 1:** `POST /api/profiles` (`Clay Studio`) -> `201`, `POST /api/listings` (`Glazed tea mug`, `sellerId: 1`) -> `201`.
- **Restart:** Stopped JVM process completely and started a fresh JVM instance against the same database file.
- **Run 2 (after restart):**
  - `GET /api/profiles` -> `200` returning `[{"id":1,"shopName":"Clay Studio","email":"clay@example.test","description":"Makes ceramic kitchenware","categories":["ceramics"]}]`
  - `GET /api/listings` -> `200` returning `[{"id":1,"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"sellerId":1}]`
  - `GET /api/listings/by-owner/1` -> `200` returning `[{"id":1,"name":"Glazed tea mug","description":"Handmade blue stoneware mug","tags":["drinkware"],"sellerId":1}]`
