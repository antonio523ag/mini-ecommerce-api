# Piano di Test — Mini E-Commerce API

Questo documento descrive **tutti i test da implementare** con JUnit 5, Mockito e Spring Boot Test.
La cartella `src/test` è vuota: ogni sezione indica la classe di test da creare e, per ogni scenario,
**classe da testare**, **obiettivo**, **input / precondizione** e **risultato / asserzione attesa**.

## Indice

0. [Setup e convenzioni](#0-setup-e-convenzioni)
1. [Unit test puri — PricingService](#1-unit-test-puri--pricingservice)
2. [Test dei Service con Mockito](#2-test-dei-service-con-mockito)
3. [Test dei Mapper](#3-test-dei-mapper)
4. [Test dei Repository (@DataJpaTest)](#4-test-dei-repository-datajpatest)
5. [Test delle Facade](#5-test-delle-facade)
6. [Test dei Controller (@WebMvcTest + MockMvc)](#6-test-dei-controller-webmvctest--mockmvc)
7. [Test di sicurezza JWT](#7-test-di-sicurezza-jwt)
8. [Test di integrazione end-to-end](#8-test-di-integrazione-end-to-end-springboottest--h2)
9. [Checklist finale](#9-checklist-finale)

---

## 0. Setup e convenzioni

### 0.1 Struttura consigliata

```
src/test/java/org/elis/ecommerce
├── service/      PricingServiceTest, CartServiceTest, CouponServiceTest,
│                 OrderServiceTest, ProductServiceTest, UserServiceTest
├── mapper/       ProductMapperTest, CouponMapperTest, CartMapperTest, OrderMapperTest, UserMapperTest
├── repository/   ProductRepositoryTest, CouponRepositoryTest, OrderRepositoryTest,
│                 CartRepositoryTest, UserRepositoryTest
├── facade/       CartFacadeTest, OrderFacadeTest, ProductFacadeTest, CouponFacadeTest, AuthFacadeTest
├── controller/   AuthControllerTest, ProductControllerTest, CartControllerTest,
│                 OrderControllerTest, CouponControllerTest
├── security/     JwtServiceTest, JwtAuthenticationFilterTest, SecurityIntegrationTest
├── integration/  CheckoutFlowIntegrationTest
└── support/      TestDataFactory   (builder di entity e DTO riusabili)
```

Nomi dei metodi: `metodo_condizione_risultatoAtteso`, es. `addItem_quantityExceedsStock_throwsOutOfStockException`.
Usa `@DisplayName` in italiano se preferisci report più leggibili.

### 0.2 Dipendenze già presenti nel `pom.xml`

`spring-boot-starter-test` (JUnit 5, Mockito, AssertJ, JsonPath, Hamcrest) e, poiché da **Spring Boot 4** le
slice di test sono in moduli separati: `spring-boot-starter-webmvc-test`, `spring-boot-starter-data-jpa-test`,
`spring-boot-starter-security-test`.

### 0.3 Import cambiati in Spring Boot 4 (attenzione!)

| Annotazione / classe | Package in Spring Boot 4 |
|---|---|
| `@WebMvcTest`, `@AutoConfigureMockMvc` | `org.springframework.boot.webmvc.test.autoconfigure` |
| `@DataJpaTest` | `org.springframework.boot.data.jpa.test.autoconfigure` |
| `TestEntityManager` | `org.springframework.boot.jpa.test.autoconfigure` |
| `@SpringBootTest` | `org.springframework.boot.test.context` (invariato) |
| `@MockitoBean` (sostituisce `@MockBean`) | `org.springframework.test.context.bean.override.mockito` |
| `@WithMockUser` | `org.springframework.security.test.context.support` |
| `user(...)`, `jwt()` post-processor | `org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors` |
| `ObjectMapper` (Jackson 3) | `tools.jackson.databind.ObjectMapper` |

> Se un import non viene trovato, usa l'auto-import dell'IDE: i package sono cambiati rispetto agli esempi
> che trovi online per Spring Boot 3. Per i body JSON nei test puoi anche usare i **text block** Java
> (`"""{ "productId": 1, "quantity": 2 }"""`) ed evitare del tutto l'ObjectMapper.

### 0.4 Asserzioni su `BigDecimal`

`new BigDecimal("10.0").equals(new BigDecimal("10.00"))` è **false** (scala diversa). Usa sempre:

```java
assertThat(actual).isEqualByComparingTo("10.00");            // AssertJ, ignora la scala
assertEquals(0, expected.compareTo(actual));                  // JUnit puro
assertThat(actual.scale()).isEqualTo(2);                      // se vuoi verificare anche la scala
```

### 0.5 Dati di riferimento (da `data.sql`)

| Entità | Valori utili nei test |
|---|---|
| Utenti | `admin/admin123` (ADMIN), `mario/mario123` (CUSTOMER, 2 ordini), `laura/laura123` (CUSTOMER, 0 ordini) |
| Prodotti | ELEC-001 Mouse 24.90 (50) · ELEC-002 Tastiera 79.00 (20) · ELEC-003 Cuffie 59.99 (15) · HOME-001 Tazza 12.50 (100) · **BOOK-001 Manuale 39.90 (1)** · **ELEC-004 Webcam 45.00 (0)** · HOME-002 Lampada 29.99 (30) · **ELEC-005 Hub 19.90 (8, inattivo)** |
| Coupon | WELCOME10 10% min 20.00 · SAVE15 15.00€ min 50.00 · **OLD20 scaduto 2024-12-31** |

### 0.6 `TestDataFactory` suggerita

```java
public final class TestDataFactory {
    public static Product product(Long id, String sku, String price, int stock) {
        return Product.builder().id(id).sku(sku).name("Prodotto " + sku)
                .price(new BigDecimal(price)).stockQuantity(stock).active(true).build();
    }
    public static Coupon percentage(String code, String value, String min, LocalDate expiration) { ... }
    public static Coupon fixed(String code, String value, String min, LocalDate expiration) { ... }
    public static CartItem item(Product p, int qty) { return CartItem.builder().product(p).quantity(qty).build(); }
    public static Cart cartOf(String username, CartItem... items) { ... } // collega user e items
}
```

Data di riferimento fissa consigliata: `LocalDate TODAY = LocalDate.of(2026, 12, 18);`
`Clock FIXED = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC);`

---

## 1. Unit test puri — `PricingService`

**Classe di test:** `PricingServiceTest` — nessun Spring, nessun Mockito.

```java
private final PricingService pricing =
        new PricingService(Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC));
private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);
```

Metodi disponibili: `calculateLineTotal`, `calculateSubtotal`, `isCouponApplicable`, `calculateDiscount`,
`applyDiscount`, `calculateShipping`, `calculate(items, coupon[, date])`, `calculateFromSubtotal(subtotal, coupon, date)`.

### 1.1 Subtotale

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| P-01 | Lista vuota | `calculateSubtotal(List.of())` e `calculateSubtotal(null)` | `0.00` |
| P-02 | Una riga | 1 × 24.90 | `24.90` |
| P-03 | Più righe | 1 × 79.00 + 2 × 12.50 | `104.00` |
| P-04 | `@ParameterizedTest` + `@CsvSource` su `calculateLineTotal` | `"24.90,1,24.90"`, `"12.50,2,25.00"`, `"59.99,3,179.97"`, `"0.10,3,0.30"`, `"19.99,0,0.00"` | valore atteso, scala 2 |
| P-05 | Precisione decimale | 3 righe da 0.10 × 1 | `0.30` esatto (nessun errore floating point) |
| P-06 | Quantità negativa | `calculateLineTotal(10.00, -1)` | `IllegalArgumentException` (`assertThrows`) |

### 1.2 Sconto percentuale vs fisso — `@CsvSource` su `calculateFromSubtotal`

Coupon creati nel test con scadenza `2030-12-31`, attivi.
Colonne: `tipo, valore, minimo, subtotale, scontoAtteso, scontatoAtteso, spedizioneAttesa, totaleAtteso`.

```java
@ParameterizedTest(name = "[{index}] {0} {1} su {3} -> totale {7}")
@CsvSource({
  "PERCENTAGE, 10, 20.00, 100.00, 10.00, 90.00, 0.00, 90.00",
  "PERCENTAGE, 10, 20.00,  20.00,  2.00, 18.00, 5.99, 23.99",
  "PERCENTAGE, 10, 20.00,  24.90,  2.49, 22.41, 5.99, 28.40",
  "PERCENTAGE, 10, 20.00,  33.33,  3.33, 30.00, 5.99, 35.99",
  "PERCENTAGE, 10, 20.00,  55.00,  5.50, 49.50, 5.99, 55.49",
  "FIXED,      15, 50.00,  50.00, 15.00, 35.00, 5.99, 40.99",
  "FIXED,      15, 50.00,  65.00, 15.00, 50.00, 0.00, 50.00",
  "FIXED,      15, 50.00,  64.99, 15.00, 49.99, 5.99, 55.98",
  "FIXED,      15, 50.00, 119.98, 15.00,104.98, 0.00,104.98"
})
void calculate_withValidCoupon(DiscountType type, String value, String min, String subtotal,
                               String discount, String discounted, String shipping, String total) { ... }
```

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| P-07 | Percentuale con arrotondamento HALF_UP | 10% su 33.33 | sconto `3.33` (non 3.333) |
| P-08 | Fisso sopra soglia | SAVE15 su 65.00 | sconto `15.00`, scontato `50.00` |
| P-09 | Lo sconto fa scendere sotto la soglia spedizione | 10% su 55.00 | scontato `49.50`, spedizione `5.99` |
| P-10 | `couponApplied` | qualsiasi riga sopra | `breakdown.couponApplied() == true` |

### 1.3 Coupon non applicabile

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| P-11 | Coupon scaduto | OLD20 (scadenza 2024-12-31), subtotale 100.00, data 2026-12-18 | `isCouponApplicable == false`, sconto `0.00`, totale `100.00` |
| P-12 | Scadenza inclusa (bordo) | coupon con `expirationDate == TODAY` | applicabile, sconto > 0 |
| P-13 | Giorno dopo la scadenza | `expirationDate == TODAY.minusDays(1)` | non applicabile |
| P-14 | Sotto soglia minima | WELCOME10, subtotale `19.99` | sconto `0.00`, totale `25.98` |
| P-15 | Esattamente alla soglia minima | WELCOME10, subtotale `20.00` | applicabile (`>=`), sconto `2.00` |
| P-16 | SAVE15 appena sotto soglia | subtotale `49.99` | sconto `0.00`, totale `55.98` |
| P-17 | Coupon disattivo | `active=false`, subtotale 100.00 | sconto `0.00` |
| P-18 | Coupon null | `calculate(items, null)` | sconto `0.00`, `couponApplied == false` |

Suggerimento: un unico `@ParameterizedTest` con `@MethodSource` che restituisce `Stream<Arguments>` di coupon "non validi".

### 1.4 Totale mai negativo

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| P-19 | Fisso maggiore del subtotale | FIXED 30.00 min 0.00, subtotale 20.00 | sconto `20.00` (limitato), scontato `0.00`, spedizione `5.99`, totale `5.99` |
| P-20 | Percentuale 100% | PERCENTAGE 100 min 0, subtotale 40.00 | scontato `0.00`, totale `5.99` |
| P-21 | `applyDiscount` diretto | `applyDiscount(10.00, 25.00)` | `0.00` (mai `-15.00`) |
| P-22 | Proprietà generale | `@CsvSource` con vari subtotali/sconti | `assertThat(total).isGreaterThanOrEqualTo(BigDecimal.ZERO)` |

### 1.5 Soglia spedizione gratuita `50.00`

```java
@ParameterizedTest
@CsvSource({ "0.00,5.99", "49.98,5.99", "49.99,5.99", "50.00,0.00", "50.01,0.00", "120.00,0.00" })
void calculateShipping_threshold(String discounted, String expected) { ... }
```

| # | Obiettivo | Input | Risultato atteso |
|---|---|---|---|
| P-23 | Sotto soglia | 49.99 | `5.99` |
| P-24 | Soglia esatta (inclusa) | 50.00 | `0.00` |
| P-25 | La soglia si valuta sul subtotale **scontato** | subtotale 60.00 con SAVE15 → 45.00 | spedizione `5.99` |
| P-26 | Scala degli importi | qualsiasi `calculate(...)` | ogni campo di `PriceBreakdown` ha `scale() == 2` |

---

## 2. Test dei Service con Mockito

Setup comune:

```java
@ExtendWith(MockitoExtension.class)
class CartServiceTest {
    @Mock CartRepository cartRepository;
    @Mock ProductService productService;
    @Mock CouponService couponService;
    @Spy  PricingService pricingService = new PricingService(FIXED_CLOCK); // logica reale
    @InjectMocks CartService cartService;
}
```

Strumenti da usare: `when(...).thenReturn(...)`, `when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0))`,
`verify(mock).metodo(...)`, `verify(mock, never()).save(any())`, `verify(mock, times(n))`,
`verifyNoMoreInteractions`, `ArgumentCaptor<T>` e `assertThrows`.

### 2.1 `CartServiceTest`

| # | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| C-01 | Carrello trovato | `cartRepository.findByUserUsername("laura")` → cart | restituisce lo stesso cart |
| C-02 | Carrello inesistente | repository → `Optional.empty()` | `ResourceNotFoundException` |
| C-03 | Aggiunta nuovo prodotto | carrello vuoto, prodotto stock 10, qty 2 | 1 riga con qty 2; `ArgumentCaptor<Cart>` su `save` verifica riga e prodotto |
| C-04 | Aggiunta prodotto già presente | riga esistente qty 3, aggiungo 2, stock 10 | **una sola** riga con qty 5 |
| C-05 | Quantità > stock | prodotto stock 1, qty 2 | `OutOfStockException` con `requested=2`, `available=1`; `verify(cartRepository, never()).save(any())` |
| C-06 | Somma con quanto già nel carrello supera lo stock | riga qty 4, stock 5, aggiungo 2 | `OutOfStockException` (requested 6) |
| C-07 | Quantità esattamente uguale allo stock | stock 1, qty 1 | successo |
| C-08 | Prodotto esaurito | stock 0, qty 1 | `OutOfStockException` |
| C-09 | Prodotto inesistente/disattivo | `productService.findActiveById` lancia `ResourceNotFoundException` | eccezione propagata, `never().save` |
| C-10 | Quantità ≤ 0 | qty 0 | `IllegalArgumentException`, nessuna interazione con i repository (`verifyNoInteractions(cartRepository)`) |
| C-11 | Update quantità ok | riga presente, nuova qty ≤ stock | riga aggiornata, `save` chiamato una volta |
| C-12 | Update oltre lo stock | nuova qty > stock | `OutOfStockException`, quantità invariata |
| C-13 | Update su prodotto non nel carrello | carrello senza quel productId | `ResourceNotFoundException` |
| C-14 | Rimozione riga | riga presente | `cart.getItems()` non contiene più il prodotto |
| C-15 | Rimozione prodotto assente | — | `ResourceNotFoundException` |
| C-16 | Applicazione coupon valido | subtotale 119.98, `couponService.validateCoupon("SAVE15", 119.98)` → coupon | `cart.getAppliedCoupon()` = coupon; `verify(couponService).validateCoupon(eq("SAVE15"), argThat(s -> s.compareTo(new BigDecimal("119.98")) == 0))` |
| C-17 | Applicazione coupon non valido | `validateCoupon` lancia `InvalidCouponException` | eccezione propagata, `never().save`, coupon del carrello invariato |
| C-18 | Rimozione coupon | carrello con coupon | `appliedCoupon == null` |
| C-19 | Svuotamento | carrello con 2 righe + coupon | items vuoti e coupon null, `save` chiamato |
| C-20 | `calculatePricing` delega a PricingService | carrello con righe e coupon | `verify(pricingService).calculate(cart.getItems(), coupon)` |

### 2.2 `CouponServiceTest`

Mock: `CouponRepository`; `Clock` reale fisso passato al costruttore (`new CouponService(repo, FIXED_CLOCK)`).

| # | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| K-01 | Coupon valido | WELCOME10, subtotale 30.00 | restituisce il coupon |
| K-02 | Codice case-insensitive | `"welcome10"` | `verify(repo).findByCodeIgnoreCase("welcome10")`, coupon restituito |
| K-03 | Codice inesistente | repo → empty | `InvalidCouponException` con messaggio contenente "inesistente" |
| K-04 | Codice vuoto/null | `""`, `null` (`@NullAndEmptySource`) | `InvalidCouponException`, `verifyNoInteractions(repo)` |
| K-05 | Coupon disattivo | `active=false` | `InvalidCouponException` ("non e' attivo") |
| K-06 | Coupon scaduto | OLD20 | `InvalidCouponException` ("scaduto") |
| K-07 | Sotto spesa minima | SAVE15, subtotale 49.99 | `InvalidCouponException` ("spesa minima") |
| K-08 | Creazione ok | `existsByCodeIgnoreCase` → false | `ArgumentCaptor<Coupon>` su `save`: codice in maiuscolo e trimmato, `id == null` |
| K-09 | Creazione codice duplicato | `existsByCodeIgnoreCase` → true | `DuplicateResourceException`, `never().save` |
| K-10 | Percentuale > 100 | PERCENTAGE 150 | `InvalidCouponException`, `never().save` |
| K-11 | Coupon validi | — | `verify(repo).findValidCoupons(LocalDate.of(2026,12,18))` (data presa dal Clock) |
| K-12 | Disattivazione | coupon esistente | `active == false` e `save` chiamato |
| K-13 | Disattivazione id inesistente | repo → empty | `ResourceNotFoundException` |

### 2.3 `OrderServiceTest`

Mock: `CartService`, `CouponService`, `ProductRepository`, `OrderRepository`; `PricingService` come `@Spy` reale; `Clock` fisso.
Stub utile: `when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));`

| # | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| O-01 | Checkout ok senza coupon | carrello: 2 × Cuffie 59.99 (stock 15); `findByIdForUpdate` → prodotto | ordine con 1 riga, subtotal `119.98`, discount `0.00`, shipping `0.00`, total `119.98`, status `CONFIRMED`; stock prodotto `13` |
| O-02 | Prezzo congelato | come O-01 | `ArgumentCaptor<Order>`: `OrderItem.unitPrice == 59.99`, `productName == "Cuffie Bluetooth"`, `lineTotal == 119.98` |
| O-03 | Checkout con coupon | carrello 119.98 + SAVE15 | discount `15.00`, total `104.98`, `couponCode == "SAVE15"`; `verify(couponService).validateCoupon(eq("SAVE15"), any())` |
| O-04 | Carrello vuoto | carrello senza righe | `EmptyCartException`; `verifyNoInteractions(productRepository, orderRepository)`; `verify(cartService, never()).clearCart(any(Cart.class))` |
| O-05 | Stock insufficiente | riga qty 2, prodotto con stock 1 | `OutOfStockException`; `verify(orderRepository, never()).save(any())`; `never().clearCart` |
| O-06 | Stock insufficiente sulla **seconda** riga | riga 1 ok, riga 2 stock insufficiente | `OutOfStockException`; `verify(productRepository, times(1)).save(any())` (il rollback reale si verifica nel test di integrazione §8) |
| O-07 | Prodotto disattivato dopo l'aggiunta | `active=false` | `OutOfStockException` (available 0) |
| O-08 | Coupon scaduto al momento del checkout | `validateCoupon` lancia `InvalidCouponException` | eccezione propagata, nessuno stock scalato, nessun ordine salvato |
| O-09 | Carrello svuotato | checkout ok | `verify(cartService).clearCart(cart)` **dopo** `orderRepository.save` (`InOrder inOrder = inOrder(orderRepository, cartService)`) |
| O-10 | Data ordine dal Clock | Clock fisso 2026-12-18T10:00Z | `createdAt` = `LocalDateTime.now(FIXED_CLOCK)` |
| O-11 | Storico utente | `findOrderHistoryByUsername("mario")` → 2 ordini | lista di 2 elementi, delega verificata |
| O-12 | Ordine di un altro utente | `findByIdAndUsername(1L, "laura")` → empty | `ResourceNotFoundException` |
| O-13 | Admin: ordine inesistente | `findById(99L)` → empty | `ResourceNotFoundException` |

### 2.4 `ProductServiceTest`

| # | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| S-01 | Catalogo attivo | repo restituisce 7 prodotti | lista di 7, `verify(repo).findByActiveTrueOrderByNameAsc()` |
| S-02 | Prodotto attivo per id | `findByIdAndActiveTrue(1L)` → prodotto | prodotto restituito |
| S-03 | Prodotto inesistente/disattivo | → empty | `ResourceNotFoundException` |
| S-04 | Creazione ok | `existsBySku` → false | `save` chiamato; captor: `id == null` |
| S-05 | Creazione SKU duplicato | `existsBySku("ELEC-001")` → true | `DuplicateResourceException`, `never().save` |
| S-06 | SKU usato da un altro prodotto | `existsBySkuAndIdNot("ELEC-002", 1L)` → true | `ensureSkuAvailable` lancia `DuplicateResourceException` |
| S-07 | Aggiornamento giacenza | prodotto stock 0 → 12 | `stockQuantity == 12`, `save` chiamato |
| S-08 | Giacenza negativa | -1 | `IllegalArgumentException`, `verifyNoInteractions(repo)` |
| S-09 | Disattivazione | prodotto attivo | `active == false` |
| S-10 | Ricerca con nome null | `searchByName(null)` | `verify(repo).searchActiveByName("")` |

### 2.5 `UserServiceTest` (consigliato)

| # | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| U-01 | Registrazione ok | username ed email liberi; `passwordEncoder.encode("secret1")` → `"HASH"` | captor su `userRepository.save`: role `ROLE_CUSTOMER`, password `"HASH"`, email in minuscolo, `user.getCart() != null` e `cart.getUser() == user` |
| U-02 | Username duplicato | `existsByUsername` → true | `DuplicateResourceException`, `verify(passwordEncoder, never()).encode(any())` |
| U-03 | Email duplicata | `existsByEmailIgnoreCase` → true | `DuplicateResourceException` |

---

## 3. Test dei Mapper

I mapper MapStruct generati hanno un costruttore senza argomenti: si testano senza Spring.

```java
private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);
```

| # | Classe | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|---|
| M-01 | `ProductMapper` | Entity → Response senza perdite | Product con tutti i campi valorizzati | tutti i 7 campi uguali (`assertThat(response).usingRecursiveComparison().isEqualTo(product)` oppure campo per campo) |
| M-02 | `ProductMapper` | Request → Entity | ProductRequest completo | `id == null`, altri campi copiati |
| M-03 | `ProductMapper` | `active` di default | request con `active = null` | entity `active == true` |
| M-04 | `ProductMapper` | `updateEntity` ignora i null | entity esistente, request con `description = null` | descrizione originale invariata, `id` invariato |
| M-05 | `ProductMapper` | Lista e null | `toResponseList(List.of(a, b))`, `toResponse(null)` | 2 elementi; `null` |
| M-06 | `CouponMapper` | Request → Entity normalizza il codice | `code = " save20 "` | `"SAVE20"`, `id == null`, `active == true` se null |
| M-07 | `CouponMapper` | Entity → Response | coupon completo | tutti i campi copiati, incluso `discountType` e `expirationDate` |
| M-08 | `CartMapper` | CartItem → CartItemResponse | prodotto (id 3, sku, nome, 59.99), qty 2 | `productId=3`, `sku`, `productName`, `unitPrice=59.99`, `quantity=2`, `lineTotal=119.98` |
| M-09 | `CartMapper` | Cart + PriceBreakdown → CartResponse | carrello di `laura` con 2 righe (qty 2 e 1) e coupon SAVE15; breakdown fittizio | `username="laura"`, `items.size()==2`, `totalItems==3`, `couponCode="SAVE15"`, importi uguali a quelli del breakdown |
| M-10 | `CartMapper` | Carrello vuoto senza coupon | — | `items` vuota, `totalItems == 0`, `couponCode == null` |
| M-11 | `OrderMapper` | Order → OrderResponse | ordine con user `mario`, 2 righe, coupon | `username == "mario"`, 2 `OrderItemResponse` con `productId` corretto, importi e `couponCode` copiati |
| M-12 | `UserMapper` | Nessuna password esposta | User con password | `UserResponse` ha id, username, email, role; il record **non ha** un campo password (verificabile con `UserResponse.class.getRecordComponents()`) |

---

## 4. Test dei Repository (`@DataJpaTest`)

```java
@DataJpaTest
class ProductRepositoryTest {
    @Autowired ProductRepository productRepository;
    @Autowired TestEntityManager em;
}
```

> `@DataJpaTest` esegue anche `data.sql`: i dati di §0.5 sono già presenti. Ogni test è in una transazione
> annullata al termine, quindi le modifiche non si propagano agli altri test.

### 4.1 `ProductRepositoryTest`

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| R-01 | Query derivata `findBySku` | `"BOOK-001"` | presente, `stockQuantity == 1` |
| R-02 | `existsBySku` | `"ELEC-001"` / `"XXX-999"` | `true` / `false` |
| R-03 | `findByActiveTrueOrderByNameAsc` | dati iniziali | 7 prodotti, nessuno con SKU `ELEC-005`, ordinati per nome |
| R-04 | `@Query findAvailableProducts` | dati iniziali | 6 prodotti: esclusi `ELEC-004` (stock 0) e `ELEC-005` (inattivo) |
| R-05 | `@Query searchActiveByName` case-insensitive | `"MOUSE"` | 1 risultato (Mouse wireless) |
| R-06 | Ricerca esclude gli inattivi | `"hub"` | lista vuota |
| R-07 | `findByIdAndActiveTrue` | id del prodotto `ELEC-005` | `Optional.empty()` |
| R-08 | Vincolo unicità SKU | `save` + `flush` di un nuovo prodotto con sku `"ELEC-001"` | `assertThrows(DataIntegrityViolationException.class, ...)` (usa `saveAndFlush`) |
| R-09 | `existsBySkuAndIdNot` | sku `ELEC-001` con id dello stesso prodotto / di un altro | `false` / `true` |
| R-10 | `findByIdForUpdate` | id esistente | prodotto restituito (la query con lock funziona su H2) |

### 4.2 `CouponRepositoryTest`

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| R-11 | `findByCodeIgnoreCase` | `"save15"` | coupon SAVE15 |
| R-12 | `@Query findValidCoupons` | `today = 2026-12-18` | 2 coupon: WELCOME10 e SAVE15 (OLD20 escluso), in ordine di codice |
| R-13 | Data dopo tutte le scadenze | `today = 2031-01-01` | lista vuota |
| R-14 | Scadenza inclusa | nuovo coupon con scadenza `2026-12-18`, `today = 2026-12-18` | incluso |
| R-15 | Coupon disattivo escluso | WELCOME10 disattivato con `em.persistAndFlush` | non presente |
| R-16 | Vincolo unicità `code` | `saveAndFlush` di un coupon con codice `"WELCOME10"` | `DataIntegrityViolationException` |

### 4.3 `OrderRepositoryTest`

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| R-17 | `@Query findOrderHistoryByUsername` | `"mario"` | 2 ordini, il primo è quello del 2026-11-20 (ordine decrescente) |
| R-18 | Storico vuoto | `"laura"` | lista vuota |
| R-19 | `findByIdAndUsername` sul proprio ordine | id di un ordine di mario, `"mario"` | presente |
| R-20 | `findByIdAndUsername` su ordine altrui | stesso id, `"laura"` | `Optional.empty()` |
| R-21 | Righe e importi persistiti | ordine del 2026-10-05 | 2 `OrderItem`, totale `89.00`, `couponCode == "SAVE15"` |
| R-22 | Query derivata `countByUserUsername` | `"mario"` | `2` |
| R-23 | Cascade sul salvataggio | nuovo `Order` con 2 `OrderItem` aggiunti con `addItem` | dopo `saveAndFlush` + `em.clear()`, ricaricato ha 2 righe |

### 4.4 `CartRepositoryTest` e `UserRepositoryTest`

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| R-24 | `findByUserUsername` | `"laura"` | carrello presente e vuoto |
| R-25 | Un carrello per utente | secondo `Cart` per lo stesso user + `flush` | `DataIntegrityViolationException` (`user_id` unico) |
| R-26 | `orphanRemoval` | carrello con 1 riga → `cart.removeItem(item)` → flush | riga cancellata dalla tabella `cart_items` |
| R-27 | `UserRepository.findByUsername` | `"admin"` | ruolo `ROLE_ADMIN`, password che inizia con `$2a$` |
| R-28 | `existsByEmailIgnoreCase` | `"MARIO.ROSSI@EXAMPLE.COM"` | `true` |

---

## 5. Test delle Facade

Con Mockito su service e mapper (verifica dell'orchestrazione), oppure con mapper reali
(`Mappers.getMapper(...)`) passati al costruttore se vuoi verificare anche il DTO prodotto.

| # | Classe | Obiettivo | Input / precondizione | Risultato / asserzione attesa |
|---|---|---|---|---|
| F-01 | `CartFacade` | `getCart` orchestra service + pricing + mapper | `cartService.getCartForUser("laura")` → cart; `calculatePricing(cart)` → breakdown | `verify(cartMapper).toResponse(cart, breakdown)`; restituisce la response del mapper |
| F-02 | `CartFacade` | `addItem` ricalcola il prezzo sul carrello **aggiornato** | `cartService.addItem(...)` → cartAggiornato | `verify(cartService).calculatePricing(cartAggiornato)` |
| F-03 | `CartFacade` | Eccezione del service | `addItem` lancia `OutOfStockException` | eccezione propagata, `verifyNoInteractions(cartMapper)` |
| F-04 | `CartFacade` | `applyCoupon` | codice `"SAVE15"` | `verify(cartService).applyCoupon("laura", "SAVE15")`, poi pricing e mapper |
| F-05 | `OrderFacade` | `checkout` | `orderService.checkout("laura")` → order | `verify(orderMapper).toResponse(order)` |
| F-06 | `OrderFacade` | Checkout fallito | `EmptyCartException` | propagata, mapper mai chiamato |
| F-07 | `OrderFacade` | Storico | 2 ordini | `verify(orderMapper).toResponseList(lista)` |
| F-08 | `ProductFacade` | `create` | request valida | ordine delle chiamate `toEntity` → `productService.create` → `toResponse` (`InOrder`) |
| F-09 | `ProductFacade` | `update` controlla lo SKU **prima** di modificare | request con sku già usato | `ensureSkuAvailable` lancia `DuplicateResourceException`; `verify(productMapper, never()).updateEntity(any(), any())` |
| F-10 | `ProductFacade` | `getCatalog(true)` vs `getCatalog(false)` | — | chiama rispettivamente `findAvailable()` e `findAllActive()` |
| F-11 | `CouponFacade` | `create` | request | `toEntity` → `couponService.create` → `toResponse` |
| F-12 | `AuthFacade` | `login` ok | `authenticationManager.authenticate(...)` → `Authentication` con `UserDetails` | `AuthResponse.token` = valore di `jwtService.generateToken`, `tokenType == "Bearer"`, `role == "ROLE_CUSTOMER"` |
| F-13 | `AuthFacade` | `login` credenziali errate | `authenticate` lancia `BadCredentialsException` | propagata, `verify(jwtService, never()).generateToken(any())` |
| F-14 | `AuthFacade` | `register` | request valida | `verify(userService).registerCustomer(username, email, password)` e token generato |

---

## 6. Test dei Controller (`@WebMvcTest` + `MockMvc`)

```java
@WebMvcTest(CartController.class)
@Import(SecurityConfig.class)              // regole di autorizzazione reali
class CartControllerTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean CartFacade cartFacade;
    @MockitoBean JwtService jwtService;                 // richiesti da SecurityConfig
    @MockitoBean CustomUserDetailsService userDetailsService;
}
```

Utenti simulati: `@WithMockUser(username = "laura", roles = "CUSTOMER")` sul metodo, oppure
`.with(user("laura").roles("CUSTOMER"))` sulla richiesta. Nessun utente → richiesta anonima.
`GlobalExceptionHandler` è caricato automaticamente da `@WebMvcTest`.

### 6.1 Serializzazione JSON e status di successo

| # | Controller | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|---|
| W-01 | `ProductController` | Catalogo pubblico | `GET /api/products` anonimo, facade → 2 prodotti | `200`, `$.length()==2`, `$[0].sku`, `$[0].price` numerico |
| W-02 | `ProductController` | Dettaglio | `GET /api/products/1` | `200`, `$.name` |
| W-03 | `ProductController` | Creazione admin | `POST /api/products` ADMIN, body valido | `201`, `$.id` presente |
| W-04 | `ProductController` | Disattivazione | `DELETE /api/products/1` ADMIN | `204`, `verify(productFacade).deactivate(1L)` |
| W-05 | `CartController` | Il carrello usa lo username del token | `GET /api/cart` come `laura` | `200`; `verify(cartFacade).getCart("laura")` |
| W-06 | `CartController` | Aggiunta | `POST /api/cart/items` `{"productId":3,"quantity":2}` | `200`, `$.total`, `$.items[0].quantity == 2` |
| W-07 | `OrderController` | Checkout | `POST /api/orders/checkout` CUSTOMER | `201`, `$.status == "CONFIRMED"` |
| W-08 | `CouponController` | Creazione | `POST /api/coupons` ADMIN, body valido | `201`, `$.code` |
| W-09 | `AuthController` | Login | `POST /api/auth/login` anonimo | `200`, `$.token`, `$.tokenType == "Bearer"` |
| W-10 | `AuthController` | Registrazione | `POST /api/auth/register` anonimo | `201` |

### 6.2 Validazione `@Valid` → `400 Bad Request`

| # | Endpoint | Body | Risultato atteso |
|---|---|---|---|
| W-11 | `POST /api/products` | `price: 0` | `400`, `$.fieldErrors.price` presente; `verifyNoInteractions(productFacade)` |
| W-12 | `POST /api/products` | `sku: ""`, `name` mancante | `400`, `$.fieldErrors.sku` e `$.fieldErrors.name` |
| W-13 | `POST /api/products` | `stockQuantity: -1` | `400`, `$.fieldErrors.stockQuantity` |
| W-14 | `POST /api/cart/items` | `quantity: 0` | `400`, `$.fieldErrors.quantity` |
| W-15 | `POST /api/cart/items` | `productId` mancante | `400` |
| W-16 | `POST /api/cart/coupon` | `code: " "` | `400`, `$.fieldErrors.code` |
| W-17 | `POST /api/coupons` | `discountValue: -5`, `expirationDate` nel passato | `400`, entrambi i campi in `fieldErrors` |
| W-18 | `POST /api/auth/register` | email `"non-una-email"`, password `"123"` | `400`, `fieldErrors.email` e `fieldErrors.password` |
| W-19 | `POST /api/cart/items` | JSON malformato `{"productId":` | `400`, `$.message` "non leggibili" |
| W-20 | `GET /api/products/abc` | path variable non numerica | `400` |

### 6.3 Gestione errori globale

| # | Obiettivo | Precondizione (stub facade) | Risultato atteso |
|---|---|---|---|
| W-21 | 404 | `getProduct(99L)` lancia `ResourceNotFoundException` | `404`, `$.status == 404`, `$.path == "/api/products/99"` |
| W-22 | 409 stock | `addItem(...)` lancia `OutOfStockException` | `409`, `$.message` contiene "Giacenza insufficiente" |
| W-23 | 409 duplicato | `create(...)` lancia `DuplicateResourceException` | `409` |
| W-24 | 400 carrello vuoto | `checkout` lancia `EmptyCartException` | `400` |
| W-25 | 400 coupon | `applyCoupon` lancia `InvalidCouponException` | `400`, messaggio del coupon |
| W-26 | 401 login | `login` lancia `BadCredentialsException` | `401`, `$.message == "Credenziali non valide"` |
| W-27 | 500 generico | facade lancia `RuntimeException` | `500`, nessuno stack trace nel body |

### 6.4 Autorizzazioni per ruolo

| # | Richiesta | Utente | Risultato atteso |
|---|---|---|---|
| W-28 | `GET /api/cart` | anonimo | `401`, body JSON con `$.status == 401` |
| W-29 | `GET /api/cart` | ADMIN | `403` |
| W-30 | `GET /api/cart` | CUSTOMER | `200` |
| W-31 | `POST /api/products` | anonimo / CUSTOMER / ADMIN | `401` / `403` / `201` (usa `@ParameterizedTest` o tre test) |
| W-32 | `PATCH /api/products/1/stock` | CUSTOMER | `403` |
| W-33 | `GET /api/products` | anonimo | `200` (pubblico) |
| W-34 | `POST /api/coupons` | CUSTOMER | `403` |
| W-35 | `GET /api/coupons/valid` | CUSTOMER | `200` |
| W-36 | `GET /api/coupons/valid` | anonimo | `401` |
| W-37 | `GET /api/orders` | CUSTOMER | `403` |
| W-38 | `GET /api/orders` | ADMIN | `200` |
| W-39 | `GET /api/orders/my` | ADMIN | `403` |
| W-40 | `POST /api/orders/checkout` | anonimo | `401` |
| W-41 | `POST /api/auth/login` | anonimo | non `401` (endpoint pubblico) |

In tutti i casi 401/403 verifica anche `verifyNoInteractions(facade)`: la richiesta non deve raggiungere il controller.

---

## 7. Test di sicurezza JWT

### 7.1 `JwtServiceTest` (unit, senza Spring)

```java
String secret = Encoders.BASE64.encode(Jwts.SIG.HS512.key().build().getEncoded());
JwtService jwtService = new JwtService(new JwtProperties(secret, 3_600_000));
UserDetails laura = User.withUsername("laura").password("x").authorities("ROLE_CUSTOMER").build();
```

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| J-01 | Token generato | `generateToken(laura)` | stringa non vuota con 3 parti separate da `.` |
| J-02 | Subject | token di laura | `extractUsername(token) == "laura"` |
| J-03 | Scadenza | `expirationMs = 3_600_000` | `extractExpiration` tra now+59min e now+61min |
| J-04 | Token valido | token di laura, userDetails laura | `isTokenValid == true` |
| J-05 | Utente diverso | token di laura, userDetails mario | `isTokenValid == false` |
| J-06 | Token scaduto | service con `new JwtProperties(secret, -1000)` | `assertThrows(ExpiredJwtException.class, () -> extractUsername(token))`; `isTokenValid == false` |
| J-07 | Firma errata | token generato da un service con **altra** chiave | `extractUsername` lancia `SignatureException` (sottoclasse di `JwtException`); `isTokenValid == false` |
| J-08 | Token manomesso | modifica un carattere del payload | `JwtException`, `isTokenValid == false` |
| J-09 | Token malformato | `"abc.def"` / `""` | `MalformedJwtException` / `IllegalArgumentException`; `isTokenValid == false` |
| J-10 | Claim ruoli | token di laura | `Jwts.parser().verifyWith(key)...` → claim `roles` contiene `"ROLE_CUSTOMER"` |

### 7.2 `JwtAuthenticationFilterTest` (Mockito + `MockHttpServletRequest`)

Ricorda `SecurityContextHolder.clearContext()` in `@AfterEach`.

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| J-11 | Nessun header | richiesta senza `Authorization` | `chain.doFilter` chiamato, contesto vuoto, `verifyNoInteractions(jwtService)` |
| J-12 | Header senza "Bearer " | `Authorization: Basic xxx` | come J-11 |
| J-13 | Token valido | `extractUsername` → "laura", `isTokenValid` → true | `SecurityContextHolder.getContext().getAuthentication().getName() == "laura"` con authority `ROLE_CUSTOMER` |
| J-14 | Token non valido | `extractUsername` lancia `ExpiredJwtException` | contesto vuoto, attributo request `jwt_error` valorizzato, `chain.doFilter` chiamato comunque |
| J-15 | Utente cancellato | `loadUserByUsername` lancia `UsernameNotFoundException` | contesto vuoto |

### 7.3 `SecurityIntegrationTest` (`@SpringBootTest` + `@AutoConfigureMockMvc`)

| # | Obiettivo | Input / precondizione | Risultato atteso |
|---|---|---|---|
| J-16 | Login reale | `POST /api/auth/login` laura/laura123 | `200`, token non vuoto |
| J-17 | Password errata | laura/sbagliata | `401` |
| J-18 | Token valido su endpoint protetto | `GET /api/cart` con `Authorization: Bearer <token>` | `200` |
| J-19 | Token scaduto | token generato con un `JwtService` di test (stessa secret da `JwtProperties`, `expirationMs` negativo) | `401`, `$.message == "Token JWT non valido o scaduto"` |
| J-20 | Firma errata | token firmato con altra chiave | `401` |
| J-21 | Ruolo insufficiente | token di laura su `GET /api/orders` | `403` |
| J-22 | Token admin | token di admin su `GET /api/orders` | `200` |
| J-23 | Token malformato su endpoint pubblico | `GET /api/products` con `Bearer xxx` | `200` (gli endpoint pubblici ignorano un token non valido) |

---

## 8. Test di integrazione end-to-end (`@SpringBootTest` + H2)

```java
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD) // DB pulito per ogni test
class CheckoutFlowIntegrationTest {
    @Autowired MockMvc mockMvc;
    @Autowired ProductRepository productRepository;
    @Autowired OrderRepository orderRepository;
}
```

> **Non** annotare la classe con `@Transactional`: il rollback del checkout deve avvenire davvero nel
> service, e le verifiche sul DB vanno fatte dopo che la transazione della richiesta è terminata.
> In alternativa a `@DirtiesContext`, registra un utente nuovo con username casuale in ogni test.

Helper suggeriti: `String loginAndGetToken(String u, String p)` (estrae `$.token` con `JsonPath.read`),
`Long productIdBySku(String sku)`.

| # | Obiettivo | Passi / precondizione | Risultato / asserzione attesa |
|---|---|---|---|
| E-01 | Flusso completo con nuovo utente | 1. `POST /api/auth/register` (giulia) → 201 + token · 2. `GET /api/cart` → carrello vuoto · 3. `POST /api/cart/items` 2 × Cuffie (`ELEC-003`) · 4. `POST /api/cart/coupon` `SAVE15` · 5. `POST /api/orders/checkout` | carrello dopo il passo 4: subtotal `119.98`, discount `15.00`, shipping `0.00`, total `104.98`; checkout `201` con stessi importi e `couponCode == "SAVE15"`; DB: stock Cuffie `15 → 13`; `GET /api/cart` → items vuoti e `couponCode == null`; `GET /api/orders/my` → 1 ordine |
| E-02 | Login di utente esistente + coupon percentuale | laura: 1 × Mouse (24.90) + `WELCOME10` → checkout | total `28.40`, shipping `5.99`; stock Mouse `50 → 49` |
| E-03 | Aggiunta oltre lo stock | laura: 2 × `BOOK-001` (stock 1) | `409`, carrello invariato |
| E-04 | Prodotto esaurito | laura: 1 × `ELEC-004` (stock 0) | `409` |
| E-05 | Prodotto inattivo | laura: 1 × `ELEC-005` | `404` |
| E-06 | Coupon scaduto | laura con 1 riga, `OLD20` | `400`, messaggio "scaduto" |
| E-07 | Coupon sotto soglia | laura: 1 × Tazza (12.50) + `WELCOME10` | `400`, messaggio "spesa minima" |
| E-08 | Checkout su carrello vuoto | laura senza righe | `400`; nessun ordine creato (`orderRepository.countByUserUsername("laura") == 0`) |
| E-09 | **Rollback per stock insufficiente** | laura aggiunge **prima** 1 × Mouse (stock 50) e **poi** 1 × Manuale (`BOOK-001`, stock 1); l'admin imposta la giacenza del Manuale a 0 con `PATCH /api/products/{id}/stock`; laura fa checkout | `409`; stock Mouse **ancora 50** (la scalatura già fatta sulla prima riga è stata annullata); nessun ordine per laura; il carrello contiene ancora 2 righe |
| E-10 | Ultimo pezzo | laura compra 1 × `BOOK-001`; poi mario prova ad aggiungerlo | checkout laura `201`, stock `0`; aggiunta di mario `409` |
| E-11 | Prezzo congelato | laura compra 1 × Lampada (29.99); admin cambia il prezzo a 35.00 con `PUT` | `GET /api/orders/my/{id}` mostra ancora `unitPrice == 29.99` |
| E-12 | Isolamento ordini | mario chiede `GET /api/orders/my/{id}` di un ordine di laura | `404` |
| E-13 | Storico iniziale | mario: `GET /api/orders/my` | 2 ordini, totali `28.40` e `89.00` (dal più recente) |
| E-14 | Admin vede tutto | admin: `GET /api/orders` dopo E-01 | contiene gli ordini di mario e di giulia |
| E-15 | Registrazione duplicata | `POST /api/auth/register` con username `mario` | `409` |

---

## 9. Checklist finale

- [ ] `PricingServiceTest` con almeno 3 `@ParameterizedTest` (`@CsvSource`) e asserzioni con `isEqualByComparingTo`
- [ ] Ogni eccezione di dominio (`OutOfStockException`, `EmptyCartException`, `InvalidCouponException`, `ResourceNotFoundException`, `DuplicateResourceException`) ha almeno un test di service **e** uno di controller
- [ ] Almeno un uso di `ArgumentCaptor`, `never()`, `times(n)`, `InOrder` e `@Spy`
- [ ] Mapper verificati campo per campo (nessun campo perso, password mai esposta)
- [ ] Tutte le `@Query` JPQL coperte in `@DataJpaTest`, più i vincoli di unicità di `sku` e `code`
- [ ] Ogni endpoint protetto testato con anonimo (`401`), ruolo sbagliato (`403`) e ruolo giusto (`200/201`)
- [ ] Token JWT valido, scaduto, con firma errata e malformato
- [ ] Flusso end-to-end completo e test di rollback E-09 con verifica della giacenza sul DB
- [ ] `mvn test` verde; facoltativo: report di copertura con JaCoCo (`jacoco-maven-plugin`, obiettivo ≥ 80% sui package `service` e `facade`)
