# LoopLedger Backend: Code Flow aur API Guide

Ye guide un developers ke liye hai jo project ko pehli baar dekh rahe hain. Isme pehle application start hone se lekar database response aane tak ka flow, phir har package/file ka role, aur ant me API groups aur worker-hiring flow samjhaya gaya hai.

API request/response bodies ke complete examples ke liye [API_DOCUMENTATION.md](./API_DOCUMENTATION.md) bhi dekhein.

## 1. Project ko ek nazar me samjhein

LoopLedger ek Java 17 + Spring Boot REST backend hai. Is repository me API/backend code hai; `src/main/resources` me abhi sirf `application.properties` hai, alag frontend pages nahi hain. Frontend, mobile app ya Postman HTTP requests bhej kar API use kar sakte hain.

```text
Client / Postman
       |
       v
Spring Security + JWT filter
       |
       v
Controller  ->  Request DTO validation
       |
       v
Service (business rules)
       |
       v
Repository (database queries)
       |
       v
JPA Entity <-> MySQL table
       |
       v
Response DTO -> JSON response
```

Asaan shabdon me:

- **Controller** URL aur HTTP request receive karta hai.
- **Request DTO** batata hai ke client kaunsa data bhej sakta hai; validation annotations input check karte hain.
- **Service** decide karta hai ke request allowed hai ya nahi aur business logic chalata hai.
- **Repository** database se data read/write karta hai.
- **Entity** Java class aur database table ke beech mapping hai.
- **Response DTO** client ko bhejne layak result banata hai.
- **Security filter** protected API tak pahunchne se pehle bearer token check karta hai.

## 2. Code execution kahan se shuru hota hai?

Application ka Java entry point [LoopledgerApplication.java](./src/main/java/com/balawant/loopledger/LoopledgerApplication.java) hai. `main()` Spring Boot ko start karta hai. `@SpringBootApplication` is package aur uske andar ke packages me controllers, services, repositories aur configuration dhoondhta hai.

Spring app start hote waqt:

1. `application.properties` load hoti hai.
2. MySQL datasource aur JPA/Hibernate configure hote hain.
3. `@RestController`, `@Service`, `@Repository` aur `@Configuration` classes ke objects Spring banata hai.
4. `SecurityConfig` HTTP security rules set karta hai.
5. Server configured port par HTTP requests lena shuru karta hai.

Project dependencies aur Java version [pom.xml](./pom.xml) me hain. Main dependencies Spring Web MVC, Spring Security, Spring Data JPA, Validation, Jackson JSON, MySQL driver, JWT aur Lombok hain.

### Local run karne se pehle

`src/main/resources/application.properties` me database connection environment variables se banta hai:

- `MYSQLHOST`
- `MYSQLPORT`
- `MYSQLDATABASE`
- `MYSQLUSER`
- `MYSQLPASSWORD`
- `PORT` optional hai; default `8080`

In values ke bina application database se connect nahi kar payegi. Apne local MySQL ke values ya apne deployment environment ke values configure karein; asli passwords/secrets source code me commit na karein.

Windows PowerShell me module folder se:

```powershell
cd .\loopledger
.\mvnw.cmd spring-boot:run
```

JWT ke liye `jwt.secret` aur `jwt.expiration` properties [application.properties](./src/main/resources/application.properties) me hain. Token expiration milliseconds me hai; current value `86400000` yani 24 hours hai. Production secret ko secure environment/secret store me rakhna chahiye.

## 3. Ek API request ka end-to-end flow

Example: user naya work request post karta hai.

### Step 1: HTTP route match hota hai

Client `POST /api/work-requests` bhejta hai. Is route ka method [WorkController.java](./src/main/java/com/balawant/loopledger/controller/WorkController.java) me hai.

### Step 2: Token check hota hai

Route protected hai, isliye request me:

```http
Authorization: Bearer <token>
```

hona chahiye. [JwtAuthenticationFilter.java](./src/main/java/com/balawant/loopledger/config/JwtAuthenticationFilter.java) token se email nikalta hai, [JwtUtil.java](./src/main/java/com/balawant/loopledger/util/JwtUtil.java) signature/expiry verify karta hai, aur [CustomUserDetailsService.java](./src/main/java/com/balawant/loopledger/config/CustomUserDetailsService.java) user ko database me dhoondhta hai. Valid token par Spring `Authentication` object controller ko deta hai.

### Step 3: Request body validate hoti hai

Controller `@Valid @RequestBody WorkRequestCreateRequest` use karta hai. Is DTO me title, description, location, workers ki ginti aur expected pay ki validation hai. Invalid data ho to service/database tak jaane ke bajay API `400 Bad Request` deti hai.

### Step 4: Controller service ko call karta hai

Controller HTTP ki responsibility rakhta hai; business rules [WorkServiceImpl.java](./src/main/java/com/balawant/loopledger/service/impl/WorkServiceImpl.java) me hain. Controller authenticated email `authentication.getName()` service ko deta hai. Isse client request body me fake owner ID bhej kar kisi aur ke naam par post nahi kar sakta.

### Step 5: Service entity bana kar save karti hai

Service owner ko `UserRepository` se load karti hai, work date aur business rules check karti hai, `WorkRequest` entity banati hai aur `WorkRequestRepository.save()` call karti hai. Write operation transaction me hota hai.

### Step 6: Database result response me badalta hai

Hibernate `WorkRequest` ko MySQL table me save karta hai. Service saved entity ko `WorkRequestResponse` DTO me map karti hai. Controller `201 Created` aur JSON response client ko deta hai.

> Yehi controller -> DTO -> service -> repository -> entity/database -> response DTO pattern finance, listings, auth aur work APIs me bhi follow hota hai.

## 4. Authentication aur security ka flow

### Register

1. `POST /api/auth/register` me `RegisterRequest` aata hai.
2. Email aur password validation hoti hai.
3. [AuthServiceImpl.java](./src/main/java/com/balawant/loopledger/service/impl/AuthServiceImpl.java) email normalize karta hai aur duplicate email ko reject karta hai.
4. `PasswordEncoder` password ka BCrypt hash banata hai; raw password store nahi hota.
5. `UserRepository` user save karta hai.
6. JWT generate hota hai aur `AuthResponse` me token + user profile milta hai.

### Login

`POST /api/auth/login` par `AuthenticationManager` email/password authenticate karta hai. Correct credentials par JWT milta hai. Har protected request me wahi token `Bearer` header me bhejna hai.

### Request par token verification

- [SecurityConfig.java](./src/main/java/com/balawant/loopledger/config/SecurityConfig.java) decide karta hai kaun se routes public hain.
- [JwtAuthenticationFilter.java](./src/main/java/com/balawant/loopledger/config/JwtAuthenticationFilter.java) protected controller se pehle token parse/verify karta hai.
- [JwtUtil.java](./src/main/java/com/balawant/loopledger/util/JwtUtil.java) token sign, parse aur expiry check karta hai.
- [CustomUserDetailsService.java](./src/main/java/com/balawant/loopledger/config/CustomUserDetailsService.java) email se account load karta hai.

Public routes ka matlab token optional hai; protected route ke liye token na ho ya invalid ho to API `401 Unauthorized` response deti hai. Kisi doosre user ke resource ko badalne ki koshish `403 Forbidden` hoti hai.

## 5. Temporary work hiring: poora business flow

Naya flow multi-worker request support karta hai. Har worker ka apna offer, negotiation, chat aur payment confirmation hota hai.

```text
Requester creates WorkRequest
        |
        +-- worker A creates WorkOffer
        +-- worker B creates WorkOffer
                    |
              chat / counter-offers
                    |
              one participant accepts
                    |
         agreedAmount becomes locked
                    |
          worker marks work complete
                    |
       requester confirms cash was paid
                    |
        worker confirms cash received
                    |
              offer becomes PAID
```

1. **Post work:** requester `POST /api/work-requests` se title, description, location, date, required workers aur optional expected per-worker pay deta hai. New request `OPEN` hota hai.
2. **Browse:** users public `GET /api/work-requests` se open requests dekh sakte hain.
3. **Worker offer:** worker `POST /api/work-requests/{id}/offers` se proposed amount bhejta hai. Usi worker ka duplicate offer allowed nahi.
4. **Bargaining:** offer participants chat `GET/POST /api/work-offers/{id}/messages` use karte hain. Either person `PUT /api/work-offers/{id}/counter` se naya amount propose kar sakta hai, lekin latest proposer ko pehle doosre participant ka response chahiye.
5. **Agree and lock:** latest amount propose karne wala accept nahi kar sakta; doosra participant `POST /api/work-offers/{id}/accept` call karta hai. Latest amount `agreedAmount` me lock hota hai. Iske baad amount counter nahi ho sakta.
6. **Work complete:** hired worker `POST /api/work-offers/{id}/complete` call karta hai.
7. **Cash confirm:** requester physical cash dene ke baad `/cash-payment` confirm karta hai; worker cash milne ke baad `/cash-received` confirm karta hai. Dono confirmations ke baad offer `PAID` hota hai. API cash transfer nahi karti—sirf dono taraf ke confirmations record karti hai.
8. **Request complete:** request tab `COMPLETED` hota hai jab required workers ke contracts paid mark ho chuke hon.

`WorkRequestRepository` aur `WorkOfferRepository` ke pessimistic row locks acceptance, counter aur cash state transitions ko concurrent requests me consistent rakhne me madad karte hain.

### Work states ko samjhein

`WorkRequestStatus`:

- `OPEN`: abhi worker positions/offer acceptance available hai.
- `IN_PROGRESS`: requested worker positions fill ho chuki hain.
- `COMPLETED`: sabhi required workers ke work aur cash confirmation complete hain.
- `CANCELLED`: requester ne bina active accepted contract ke request cancel ki.

`WorkOfferStatus`:

- `NEGOTIATING`: offer aur price par baat chal rahi hai.
- `ACCEPTED`: dono ne latest amount agree kiya; amount lock hai.
- `REJECTED`: requester ne pending offer reject kiya.
- `COMPLETED`: worker ne apna kaam complete mark kiya.
- `PAID`: requester aur worker dono ne cash confirmation de di.

Calls app ke andar integrate nahi hain. Offer response me participating requester/worker ke contact phone fields milte hain; call app ke bahar ki jaati hai.

## 6. Controllers aur API route map

Saare detailed request/response JSON samples [API_DOCUMENTATION.md](./API_DOCUMENTATION.md) me hain. Yahan controller ke hisaab se route map hai.

| Controller | API group | Main routes | Access |
|---|---|---|---|
| [AuthController.java](./src/main/java/com/balawant/loopledger/controller/AuthController.java) | `/api/auth` | `POST /register`, `POST /login`, `GET /me` | Register/login public; `/me` token |
| [FinanceController.java](./src/main/java/com/balawant/loopledger/controller/FinanceController.java) | `/api/finance` | `POST/GET /expenses`, `POST/GET /goals`, `PUT /goals/{id}/progress`, `GET /summary` | Token |
| [ListingController.java](./src/main/java/com/balawant/loopledger/controller/ListingController.java) | `/api/listings` | `GET /`, `GET /{id}`, `GET /type/{type}`, `GET /search`; `POST /`, `PUT/DELETE /{id}`, `GET /my` | Browse public; management and `/my` token |
| [WorkController.java](./src/main/java/com/balawant/loopledger/controller/WorkController.java) | `/api/work-requests` | `POST /`, `GET /`, `GET /{id}`, `GET /my`, `DELETE /{id}`, `POST /{id}/offers`, `GET /{id}/offers` | Open browse public; other routes token |
| [WorkOfferController.java](./src/main/java/com/balawant/loopledger/controller/WorkOfferController.java) | `/api/work-offers` | `GET /my`, `PUT /{id}/counter`, `POST /{id}/accept`, `POST /{id}/reject`, `GET/POST /{id}/messages`, `POST /{id}/complete`, `POST /{id}/cash-payment`, `POST /{id}/cash-received` | Token; offer actions participant/role checked |

`/my` endpoints current signed-in user ke data dete hain. Har token-protected API ke liye:

```http
Authorization: Bearer <token>
```

## 7. Package aur file guide

Sab Java source ka root package `com.balawant.loopledger` hai.

### `controller/` — HTTP layer

- `AuthController`: registration, login aur current-user routes.
- `FinanceController`: expenses, goals aur summary routes.
- `ListingController`: listings create/update/deactivate, browse aur search.
- `WorkController`: work request create/browse/cancel aur offer submission/listing.
- `WorkOfferController`: offer negotiation, chat, acceptance/rejection, completion aur cash confirmation.

Controller me HTTP concerns rakhein; complex rules ya database query controller me na daalein.

### `dto/request/` aur `dto/response/` — API data shapes

DTO ka matlab *Data Transfer Object*: request DTO client se accepted fields define karta hai, response DTO API se bheje jaane wale fields. DTOs database entities se alag rakhne se internal database structure seedha expose nahi hota.

**Request DTOs**

- `RegisterRequest`, `LoginRequest`: account create/login fields.
- `ExpenseRequest`, `GoalRequest`: finance inputs.
- `ListingRequest`: listing input.
- `WorkRequestCreateRequest`: temporary work post aur worker count.
- `WorkOfferCreateRequest`: worker ka initial amount proposal.
- `WorkOfferCounterRequest`: next/counter amount.
- `WorkMessageRequest`: chat message.

**Response DTOs**

- `AuthResponse`, `UserResponse`: token aur safe user profile.
- `ExpenseResponse`, `GoalResponse`, `FinanceSummaryResponse`: finance results.
- `ListingResponse`: listing aur listing owner ki public details.
- `WorkRequestResponse`: posted work details/status.
- `WorkOfferResponse`: participants, proposed/locked price, workflow aur cash confirmation flags.
- `WorkMessageResponse`: chat message, sender aur timestamp.

`@Valid` controller par DTO annotations chalata hai, jaise `@NotBlank`, `@Email`, `@DecimalMin`, `@Min`, `@Size`. Validation fail ho to service call nahi hoti.

### `service/` aur `service/impl/` — business rules

- `AuthService`, `FinanceService`, `ListingService`, `WorkService` interfaces service operations define karte hain.
- `AuthServiceImpl`, `FinanceServiceImpl`, `ListingServiceImpl`, `WorkServiceImpl` un operations ka actual logic rakhte hain.
- `@Transactional` write operations ko transaction me chalata hai: related DB changes ek logical unit bante hain.
- Ownership checks, state transitions aur “kaun ye action kar sakta hai?” jaise rules yahin enforce hote hain.

**Naya endpoint add karte waqt aam pattern:** DTO -> service interface method -> service implementation -> repository method (agar zaroori ho) -> controller mapping -> API docs.

### `repository/` — persistence/query layer

Har repository Spring Data JPA `JpaRepository` extend karti hai, isliye basic `save`, `findById`, `findAll` jaise operations milte hain.

- `UserRepository`: email se user dhoondhna/duplicate check.
- `ExpenseRepository`: user expenses list aur date range sum.
- `GoalRepository`: user goals aur active goals.
- `ListingRepository`: active listings, type, location aur owner filters.
- `WorkRequestRepository`: open requests, requester ke requests, row-lock ke saath request read.
- `WorkOfferRepository`: worker/request offers, duplicate check/count aur row-lock ke saath offer read.
- `WorkMessageRepository`: offer ke messages chronological order me.

`findBy...` naming patterns ko Spring Data query me badalta hai. `@Query` custom JPQL query ke liye hai.

### `entity/` — database model

`@Entity` Java class ko table se map karta hai. `@Id` primary key hai, `@GeneratedValue` database ID generate karta hai, `@ManyToOne` foreign-key relationship banata hai.

- `User` -> `users`
- `Expense` -> `expenses`, har expense ek user ka
- `Goal` -> `goals`, har goal ek user ka
- `Listing` -> `listings`, har listing ek user ki
- `WorkRequest` -> `work_requests`, owner ek `User`
- `WorkOffer` -> `work_offers`, har offer ek request aur ek worker se linked; request/worker pair unique hai
- `WorkMessage` -> `work_messages`, har message ek offer aur sender se linked
- `ListingType`, `WorkRequestStatus`, `WorkOfferStatus`: allowed enum values

Hibernate table/schema ko `spring.jpa.hibernate.ddl-auto=update` setting ke mutabik update karta hai. Production deployments me schema migration strategy ko dhyan se manage karein.

### `config/`, `util/` aur `exception/`

- `SecurityConfig`: public/protected URL rules, stateless session, password encoder aur JSON `401/403` responses.
- `JwtAuthenticationFilter`: har request par bearer token parse karke authenticated user context set karta hai.
- `CustomUserDetailsService`: email se Spring Security user details load karta hai.
- `JwtUtil`: token generate, signature verify, username aur expiry handling.
- `ApiException`: business error ke saath HTTP status carry karta hai, jaise `400`, `403`, `409`.
- `ResourceNotFoundException`: missing record ke liye; `404` banta hai.
- `ErrorResponse`: standard error body (`timestamp`, `status`, `error`, `message`, optional `validationErrors`).
- `GlobalExceptionHandler`: validation, malformed JSON, auth, access, missing resource aur unexpected errors ko consistent JSON response me map karta hai.

### `resources/`, tests aur docs

- `src/main/resources/application.properties`: port, DB, JPA aur JWT properties.
- `src/test/.../LoopledgerApplicationTests.java`: Spring context load test; is test ko database configuration chahiye.
- `src/test/.../WorkServiceImplTest.java`: worker offer acceptance aur two-party cash confirmation ke focused unit tests.
- [API_DOCUMENTATION.md](./API_DOCUMENTATION.md): HTTP endpoints, bodies, status codes aur PowerShell examples.
- `pom.xml`: dependencies, Java version aur Maven build configuration.

## 8. API errors ko kaise padhein?

Error response me HTTP status aur JSON ka `status` same hote hain. `message` insaan ke samajhne layak hota hai; validation errors field name ke saath milte hain.

| HTTP status | Aam matlab |
|---|---|
| `400` | JSON/field/query value invalid, ya business input rule fail |
| `401` | Token missing/invalid, ya login credentials incorrect |
| `403` | User authenticated hai, lekin resource/action uska nahi |
| `404` | User, request, offer, listing ya goal nahi mila |
| `409` | Duplicate record ya current workflow state me action allowed nahi |
| `500` | Unexpected backend failure; response internal stack trace expose nahi karta |

Example: agar worker ne already us request par offer bhej diya ho, duplicate offer conflict ke roop me aata hai—client ko duplicate create samajh aa jata hai.

## 9. Beginner ke liye pehla code-reading path

Code padhne ke liye ye order follow karein:

1. [LoopledgerApplication.java](./src/main/java/com/balawant/loopledger/LoopledgerApplication.java) — app ka start point.
2. [SecurityConfig.java](./src/main/java/com/balawant/loopledger/config/SecurityConfig.java) — kaun se routes public/protected.
3. [AuthController.java](./src/main/java/com/balawant/loopledger/controller/AuthController.java) — controller pattern aur auth routes.
4. [RegisterRequest.java](./src/main/java/com/balawant/loopledger/dto/request/RegisterRequest.java) — incoming request validation.
5. [AuthServiceImpl.java](./src/main/java/com/balawant/loopledger/service/impl/AuthServiceImpl.java) — service/business logic.
6. [UserRepository.java](./src/main/java/com/balawant/loopledger/repository/UserRepository.java) aur [User.java](./src/main/java/com/balawant/loopledger/entity/User.java) — database access/model.
7. [GlobalExceptionHandler.java](./src/main/java/com/balawant/loopledger/exception/GlobalExceptionHandler.java) — failure client tak kaise pahunchti hai.
8. Us pattern ke baad [WorkController.java](./src/main/java/com/balawant/loopledger/controller/WorkController.java), [WorkServiceImpl.java](./src/main/java/com/balawant/loopledger/service/impl/WorkServiceImpl.java), aur `WorkRequest`/`WorkOffer` entities follow karke naya feature samjhein.

## 10. Existing API details aur caveats

- API ka full endpoint inventory aur copy/paste request examples [API_DOCUMENTATION.md](./API_DOCUMENTATION.md) me rakhe gaye hain; us file ko exact wire format ke liye source of truth samjhein.
- Current finance summary expenses aur active savings-goal remainder calculate karta hai; income/savings fields abhi populate nahi hote.
- Work API cash ko process nahi karti, sirf dono users ki confirmation store karti hai. Chat REST-based hai; live phone call app ke bahar hoti hai.
- Full Spring context test ke liye reachable MySQL aur required `MYSQL*` environment variables chahiye. Focused work lifecycle unit tests service behavior ko database ke bina test karte hain.
