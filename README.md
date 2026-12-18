# Mini E-Commerce API

API REST Spring Boot per un mini e-commerce con catalogo prodotti, carrello per utente, coupon di sconto, checkout transazionale e autenticazione **JWT stateless**.

| | |
|---|---|
| Java | 21 |
| Spring Boot | 4.1 (Web MVC, Data JPA, Security, Validation) |
| Database | H2 in memoria, popolato da `src/main/resources/data.sql` |
| Altro | Lombok, MapStruct, jjwt 0.13 |

> La cartella `src/test` è volutamente vuota: il piano dei test da implementare è in [`TESTING_README.md`](TESTING_README.md).

---

## Avvio

```bash
mvn clean package          # compila (nessun test presente)
mvn spring-boot:run        # avvia su http://localhost:8080
```

Console H2: <http://localhost:8080/h2-console>
JDBC URL `jdbc:h2:mem:ecommerce`, utente `sa`, password vuota.

Il database viene ricreato a ogni avvio (`ddl-auto: create-drop`) e ripopolato da `data.sql`.

---

## Utenti di prova

| Username | Password | Ruolo | Note |
|---|---|---|---|
| `admin` | `admin123` | `ROLE_ADMIN` | gestione prodotti, coupon, tutti gli ordini |
| `mario` | `mario123` | `ROLE_CUSTOMER` | ha 2 ordini storici |
| `laura` | `laura123` | `ROLE_CUSTOMER` | nessun ordine |

Ogni utente ha un carrello vuoto. Le password sono salvate in BCrypt.

## Dati iniziali

**Prodotti**

| SKU | Nome | Prezzo | Giacenza | Attivo |
|---|---|---|---|---|
| ELEC-001 | Mouse wireless | 24.90 | 50 | sì |
| ELEC-002 | Tastiera meccanica | 79.00 | 20 | sì |
| ELEC-003 | Cuffie Bluetooth | 59.99 | 15 | sì |
| HOME-001 | Tazza termica | 12.50 | 100 | sì |
| BOOK-001 | Manuale Java 21 | 39.90 | **1** | sì |
| ELEC-004 | Webcam HD | 45.00 | **0** | sì |
| HOME-002 | Lampada da scrivania LED | 29.99 | 30 | sì |
| ELEC-005 | Hub USB-C | 19.90 | 8 | **no** |

**Coupon**

| Codice | Tipo | Valore | Spesa minima | Scadenza | Stato |
|---|---|---|---|---|---|
| WELCOME10 | PERCENTAGE | 10% | 20.00 | 2030-12-31 | valido |
| SAVE15 | FIXED | 15.00 € | 50.00 | 2030-12-31 | valido |
| OLD20 | PERCENTAGE | 20% | 0.00 | 2024-12-31 | **scaduto** |

**Ordini storici di `mario`**: 05/10/2026 totale 89.00 (SAVE15) e 20/11/2026 totale 28.40 (WELCOME10).

> Gli ID sono generati dal database (IDENTITY). Con i dati iniziali i prodotti hanno id 1–8 nell'ordine della tabella, ma nei test conviene cercarli per SKU.

---

## Regole di prezzo (`PricingService`)

1. **Subtotale** = Σ (prezzo × quantità), `BigDecimal` scala 2, `HALF_UP`.
2. **Coupon** applicato solo se attivo, non scaduto (la data di scadenza è inclusa) e `subtotale >= minOrderAmount`.
   - `PERCENTAGE`: `subtotale × valore / 100`
   - `FIXED`: `valore`
   - lo sconto non supera mai il subtotale → minimo `0.00`.
3. **Spedizione**: gratuita se il subtotale scontato è `>= 50.00`, altrimenti `5.99`.
4. **Totale** = subtotale scontato + spedizione.

## Checkout

`POST /api/orders/checkout` in un'unica transazione:
carrello vuoto → `400`; coupon non più valido → `400`; per ogni riga rilegge il prodotto con lock e scala la giacenza, se insufficiente → `409` e **rollback** completo; crea l'ordine congelando nome e prezzo; svuota il carrello.

---

## Endpoint

| Metodo | Path | Accesso | Descrizione |
|---|---|---|---|
| POST | `/api/auth/register` | pubblico | registra un CUSTOMER (con carrello) → 201 + token |
| POST | `/api/auth/login` | pubblico | login → 200 + token |
| GET | `/api/products` | pubblico | catalogo attivo (`?onlyAvailable=true` esclude giacenza 0) |
| GET | `/api/products/{id}` | pubblico | dettaglio prodotto attivo |
| GET | `/api/products/search?name=` | pubblico | ricerca per nome |
| POST | `/api/products` | ADMIN | crea prodotto → 201 |
| PUT | `/api/products/{id}` | ADMIN | modifica prodotto |
| PATCH | `/api/products/{id}/stock` | ADMIN | aggiorna giacenza |
| DELETE | `/api/products/{id}` | ADMIN | disattiva prodotto → 204 |
| GET | `/api/cart` | CUSTOMER | il proprio carrello con totali |
| POST | `/api/cart/items` | CUSTOMER | aggiunge `{productId, quantity}` |
| PUT | `/api/cart/items/{productId}` | CUSTOMER | imposta `{quantity}` |
| DELETE | `/api/cart/items/{productId}` | CUSTOMER | rimuove la riga |
| POST | `/api/cart/coupon` | CUSTOMER | applica `{code}` |
| DELETE | `/api/cart/coupon` | CUSTOMER | rimuove il coupon |
| DELETE | `/api/cart` | CUSTOMER | svuota il carrello |
| POST | `/api/orders/checkout` | CUSTOMER | checkout → 201 |
| GET | `/api/orders/my` | CUSTOMER | storico dei propri ordini |
| GET | `/api/orders/my/{id}` | CUSTOMER | proprio ordine (404 se di altri) |
| GET | `/api/orders` | ADMIN | tutti gli ordini |
| GET | `/api/orders/{id}` | ADMIN | qualsiasi ordine |
| GET | `/api/coupons/valid` | autenticato | coupon attivi e non scaduti |
| GET | `/api/coupons` | ADMIN | tutti i coupon |
| GET | `/api/coupons/{code}` | ADMIN | coupon per codice |
| POST | `/api/coupons` | ADMIN | crea coupon → 201 |
| PATCH | `/api/coupons/{id}/deactivate` | ADMIN | disattiva coupon |

### Codici di errore

| Status | Quando |
|---|---|
| 400 | validazione `@Valid` fallita (con `fieldErrors`), carrello vuoto, coupon non valido, JSON illeggibile |
| 401 | token assente, scaduto o con firma errata; credenziali di login errate |
| 403 | ruolo non autorizzato (es. CUSTOMER su `/api/coupons`) |
| 404 | risorsa inesistente |
| 409 | giacenza insufficiente, SKU / codice coupon / username / email già esistenti |

Formato unico:

```json
{
  "timestamp": "2026-12-18T10:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Giacenza insufficiente per 'Manuale Java 21': richiesti 2, disponibili 1",
  "path": "/api/cart/items",
  "fieldErrors": {}
}
```

---

## Guida rapida con curl

```bash
# 1. Login come customer e salvataggio del token (richiede jq)
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"laura","password":"laura123"}' | jq -r .token)

# 2. Catalogo (pubblico, nessun token)
curl -s http://localhost:8080/api/products | jq

# 3. Aggiunta al carrello: 2 cuffie (id 3)
curl -s -X POST http://localhost:8080/api/cart/items \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"productId":3,"quantity":2}' | jq

# 4. Applicazione coupon
curl -s -X POST http://localhost:8080/api/cart/coupon \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"code":"SAVE15"}' | jq
#   subtotal 119.98, discount 15.00, shipping 0.00, total 104.98

# 5. Checkout
curl -s -X POST http://localhost:8080/api/orders/checkout \
  -H "Authorization: Bearer $TOKEN" | jq

# 6. Storico ordini
curl -s http://localhost:8080/api/orders/my -H "Authorization: Bearer $TOKEN" | jq
```

Operazioni da amministratore:

```bash
ADMIN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .token)

# Nuovo prodotto
curl -s -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"sku":"HOME-003","name":"Tappetino mouse XL","price":14.90,"stockQuantity":40}' | jq

# Aggiornamento giacenza
curl -s -X PATCH http://localhost:8080/api/products/6/stock \
  -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"stockQuantity":12}' | jq

# Nuovo coupon
curl -s -X POST http://localhost:8080/api/coupons \
  -H "Authorization: Bearer $ADMIN" -H "Content-Type: application/json" \
  -d '{"code":"XMAS25","discountType":"PERCENTAGE","discountValue":25,"minOrderAmount":40,"expirationDate":"2027-01-06"}' | jq

# Tutti gli ordini
curl -s http://localhost:8080/api/orders -H "Authorization: Bearer $ADMIN" | jq
```

---

## Struttura del progetto

```
org.elis.ecommerce
├── config/       SecurityConfig, JwtProperties, PasswordEncoderConfig,
│                 AuthenticationManagerConfig, ClockConfig
├── security/     JwtService, JwtAuthenticationFilter, CustomUserDetailsService,
│                 JsonSecurityErrorHandler (risposte JSON 401/403)
├── entity/       User, Role, Product, Cart, CartItem, Coupon, DiscountType,
│                 Order, OrderItem, OrderStatus
├── dto/          request/response validati (auth, product, cart, coupon, order) + ErrorResponse
├── mapper/       MapStruct: Product, Coupon, Cart, Order, User
├── repository/   query derivate + @Query JPQL
├── service/      ProductService, CartService, CouponService, OrderService,
│                 UserService, PricingService, PriceBreakdown
├── facade/       Auth, Product, Cart, Coupon, Order (service + mapper → DTO)
├── controller/   Auth, Product, Cart, Order, Coupon
└── exception/    eccezioni di dominio + GlobalExceptionHandler
```

Flusso di una richiesta: **Controller** (HTTP + `@Valid`) → **Facade** (transazione, orchestrazione, DTO) → **Service** (regole di business su entity) → **Repository**.

Il `Clock` è un bean: nei test si può sostituire con `Clock.fixed(...)` per rendere deterministiche scadenze coupon e date ordine.
