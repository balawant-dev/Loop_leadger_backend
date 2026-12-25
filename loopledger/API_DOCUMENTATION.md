# LoopLedger API Documentation

This document describes the REST endpoints currently implemented in the project.

## 1. Connection details

- Base URL: `http://localhost:8080`
- Content type for JSON requests: `application/json`
- Protected endpoint header:

```http
Authorization: Bearer <token>
```

Dates use `YYYY-MM-DD`; date-times are ISO-8601 strings. Monetary amounts are JSON numbers.

## 2. Recommended request flow

1. Register a user, or log in with an existing account.
2. Copy the `token` from the authentication response.
3. Send it as `Authorization: Bearer <token>` on authenticated requests.
4. Optionally call `GET /api/auth/me` to confirm the current account.
5. Use the finance endpoints to record expenses, create goals, and retrieve the summary.
6. Browse public listings and open work requests without a token. Use work-request offers, chat, and cash-confirmation endpoints to hire and pay workers.
7. Send the token when creating, updating, deleting, or viewing your own listings and finance records.

The configured token lifetime is 24 hours.

## 3. Authentication endpoints

### 3.1 Register

`POST /api/auth/register`

Request:

```json
{
  "fullName": "Asha Sharma",
  "email": "asha@example.com",
  "password": "example-password",
  "phoneNumber": "9876543210",
  "location": "Pune"
}
```

Required: `fullName`, `email`, `password`. Password must contain at least 6 characters. `phoneNumber` and `location` are optional.

Success (`200 OK`):

```json
{
  "token": "<jwt>",
  "type": "Bearer",
  "user": {
    "id": 1,
    "fullName": "Asha Sharma",
    "email": "asha@example.com",
    "phoneNumber": "9876543210",
    "location": "Pune",
    "profileImageUrl": null,
    "createdAt": "2026-12-22T12:30:00"
  }
}
```

Use the returned token for authenticated calls. Email addresses are normalized to lowercase. If the email is already registered, the API returns `409 Conflict`; see [Errors](#8-errors).

### 3.2 Log in

`POST /api/auth/login`

Request:

```json
{
  "email": "asha@example.com",
  "password": "example-password"
}
```

Success (`200 OK`): same response shape as registration.

### 3.3 Get current user

`GET /api/auth/me`

Headers: `Authorization: Bearer <token>`

No request body.

Success (`200 OK`):

```json
{
  "id": 1,
  "fullName": "Asha Sharma",
  "email": "asha@example.com",
  "phoneNumber": "9876543210",
  "location": "Pune",
  "profileImageUrl": null,
  "createdAt": "2026-12-22T12:30:00"
}
```

## 4. Finance endpoints

All finance endpoints require a valid bearer token.

### 4.1 Add an expense

`POST /api/finance/expenses`

Request:

```json
{
  "title": "Groceries",
  "amount": 1250.50,
  "category": "Food",
  "note": "Weekly shopping",
  "expenseDate": "2026-12-22"
}
```

Required: `title`, `amount`. `category`, `note`, and `expenseDate` are optional. If `expenseDate` is omitted, the server uses the current date.

Success (`200 OK`):

```json
{
  "id": 1,
  "title": "Groceries",
  "amount": 1250.50,
  "category": "Food",
  "note": "Weekly shopping",
  "expenseDate": "2026-12-22",
  "createdAt": "2026-12-22T12:30:00"
}
```

### 4.2 List your expenses

`GET /api/finance/expenses`

No request body.

Success (`200 OK`): array of expense objects as shown above, ordered by expense date descending.

### 4.3 Create a savings goal

`POST /api/finance/goals`

Request:

```json
{
  "title": "Emergency fund",
  "targetAmount": 50000,
  "targetDate": "2027-12-31",
  "description": "Build an emergency savings fund"
}
```

Required: `title`, `targetAmount`. `targetDate` and `description` are optional. New goals start with `currentAmount` 0 and `isCompleted` false.

Success (`200 OK`):

```json
{
  "id": 1,
  "title": "Emergency fund",
  "targetAmount": 50000,
  "currentAmount": 0,
  "targetDate": "2027-12-31",
  "description": "Build an emergency savings fund",
  "isCompleted": false,
  "progressPercentage": 0.0,
  "createdAt": "2026-12-22T12:30:00"
}
```

### 4.4 List your goals

`GET /api/finance/goals`

No request body.

Success (`200 OK`): array of goal objects as shown above, newest first.

### 4.5 Add to goal progress

`PUT /api/finance/goals/{id}/progress?amount={amount}`

Example:

`PUT /api/finance/goals/1/progress?amount=2500`

Headers: `Authorization: Bearer <token>`

No JSON body. `id` is the goal ID; `amount` is a required query parameter representing the amount to add.

Success (`200 OK`): updated goal object. `progressPercentage` is calculated from current amount divided by target amount; the goal is marked complete once its current amount reaches or exceeds its target.

### 4.6 Get finance summary

`GET /api/finance/summary`

No request body.

Success (`200 OK`):

```json
{
  "totalIncome": null,
  "totalExpenseThisMonth": 1250.50,
  "totalSavings": null,
  "remainingForGoals": 47500,
  "analysisMessage": "You have active goals. Keep saving consistently to achieve them on time."
}
```

`totalExpenseThisMonth` covers the first day of the current month through today. `remainingForGoals` sums the remaining amounts of active goals. The current service does not populate `totalIncome` or `totalSavings`, so these fields are returned as `null`.

## 5. Listing endpoints

Public browse/search endpoints do not require a token. Send a bearer token for listing management and `/my`.

Listing types are case-sensitive enum values: `SELL`, `SERVICE`, `WEDDING`.

### Listing request body

Used by create and update:

```json
{
  "title": "Handmade table",
  "description": "Wooden dining table",
  "price": 7500,
  "imageUrl": "https://example.com/table.jpg",
  "listingType": "SELL",
  "category": "Furniture",
  "location": "Pune"
}
```

Required: `title`, `listingType`. Other fields are optional. On creation, if `location` is omitted, the user's profile location is used.

### Listing response

```json
{
  "id": 1,
  "title": "Handmade table",
  "description": "Wooden dining table",
  "price": 7500,
  "imageUrl": "https://example.com/table.jpg",
  "listingType": "SELL",
  "category": "Furniture",
  "location": "Pune",
  "userId": 1,
  "userName": "Asha Sharma",
  "userPhone": "9876543210",
  "createdAt": "2026-12-22T12:30:00"
}
```

### 5.1 Create a listing

`POST /api/listings`

Headers: `Authorization: Bearer <token>`

Body: listing request body above.

Success (`200 OK`): listing response.

### 5.2 Update a listing

`PUT /api/listings/{id}`

Example: `PUT /api/listings/1`

Headers: `Authorization: Bearer <token>`

Body: listing request body above. The listing owner is checked by the service.

Success (`200 OK`): updated listing response.

### 5.3 Delete (deactivate) a listing

`DELETE /api/listings/{id}`

Example: `DELETE /api/listings/1`

Headers: `Authorization: Bearer <token>`

No request body. This marks the listing inactive rather than deleting its database row.

Success: `204 No Content`.

### 5.4 Get a listing by ID

`GET /api/listings/{id}`

Example: `GET /api/listings/1`

No request body; no token required.

Success (`200 OK`): listing response.

### 5.5 Get all active listings

`GET /api/listings`

No request body; no token required.

Success (`200 OK`): array of listing responses. Inactive listings are excluded.

### 5.6 Filter listings by type

`GET /api/listings/type/{type}`

Example: `GET /api/listings/type/SELL`

Supported `type`: `SELL`, `SERVICE`, `WEDDING`. No request body; no token required.

Success (`200 OK`): array of matching active listings.

### 5.7 Get your active listings

`GET /api/listings/my`

Headers: `Authorization: Bearer <token>`

No request body.

Success (`200 OK`): array of the authenticated user's active listings.

### 5.8 Search listings by location

`GET /api/listings/search?location={location}`

Example: `GET /api/listings/search?location=Pune`

`location` is a required query parameter. No request body; no token required.

Success (`200 OK`): array of active listings whose location contains the search text (case-insensitive).

## 6. Temporary work and worker hiring

All write, offer, chat, and contract endpoints in this section require a bearer token. Public work-request browsing does not. A work request can hire more than one worker; each worker has a separate offer, chat, agreed amount, completion, and cash confirmation.

### 6.1 Post temporary work

`POST /api/work-requests`

Request:

```json
{
  "title": "Help with wheat harvest",
  "description": "Need help harvesting one acre of wheat. Lunch will be provided.",
  "category": "Farm work",
  "location": "Pune, Maharashtra",
  "workDate": "2027-01-10",
  "workersNeeded": 4,
  "expectedPayPerWorker": 800
}
```

Required: `title`, `description`, and `location`. `workersNeeded` defaults to `1` if omitted and must be at least 1. `workDate` must be today or a future date. `expectedPayPerWorker` is optional and, when supplied, must be greater than zero. All amounts are per worker.

Success (`201 Created`): a work-request response containing its `id` and `status` (`OPEN`).

### 6.2 Browse work and manage your requests

- `GET /api/work-requests` — public list of requests still accepting workers.
- `GET /api/work-requests/{id}` — public details for an open request; closed requests return `404`.
- `GET /api/work-requests/my` — your posted requests and their statuses; token required.
- `DELETE /api/work-requests/{id}` — cancel your open request; returns `204 No Content`. A request with an accepted worker cannot be cancelled.

Request statuses: `OPEN` (still has worker positions), `IN_PROGRESS` (all requested positions are filled), `COMPLETED` (all requested workers have completed work and both cash confirmations are recorded), `CANCELLED`.

### 6.3 Submit an offer and negotiate

`POST /api/work-requests/{id}/offers`

Request:

```json
{
  "proposedAmount": 750
}
```

The request owner cannot offer on their own post. A worker may submit one offer per request. Success (`201 Created`) returns the offer, including its `id`, current `proposedAmount`, `lastProposedById`, `status` (`NEGOTIATING`), and the two participants' names and phone numbers. Contact details are only returned to users participating in that offer; calls are placed outside the app using the returned phone number.

- `GET /api/work-requests/{id}/offers` — list offers on a request (request owner only).
- `GET /api/work-offers/my` — list offers submitted by the current worker.
- `PUT /api/work-offers/{offerId}/counter` — either participant proposes a new amount:

```json
{
  "amount": 700
}
```

Only the participant who did not make the latest proposal can counter. Continue negotiating with messages or phone calls until both parties agree to the latest proposed amount.

### 6.4 Chat and lock the agreed amount

- `GET /api/work-offers/{offerId}/messages` — read the offer chat.
- `POST /api/work-offers/{offerId}/messages` — send a message:

```json
{
  "message": "I can finish the harvest by 5 PM."
}
```

Only the request owner and the worker can view or send messages. Messages are limited to 2,000 characters. Chat is closed after an offer is rejected or paid.

`POST /api/work-offers/{offerId}/accept`

The participant who did not propose the latest amount accepts it. The API locks that value into `agreedAmount` and changes the offer status to `ACCEPTED`. This agreed amount cannot be changed afterward. The request changes to `IN_PROGRESS` once all requested worker positions have accepted an offer.

`POST /api/work-offers/{offerId}/reject`

Reject a pending offer (`NEGOTIATING`); only the work-request owner may do this.

Offer statuses: `NEGOTIATING`, `ACCEPTED`, `REJECTED`, `COMPLETED`, `PAID`.

### 6.5 Complete work and confirm cash

1. The hired worker calls `POST /api/work-offers/{offerId}/complete` after finishing the work. The offer changes to `COMPLETED`.
2. After handing over the agreed cash amount, the work requester calls `POST /api/work-offers/{offerId}/cash-payment`.
3. The worker calls `POST /api/work-offers/{offerId}/cash-received` after receiving the cash.
4. Once both parties confirm, the offer changes to `PAID`. The work request becomes `COMPLETED` when all its requested workers have completed and confirmed cash.

The API records the parties' confirmations; it does not process or transfer cash. The agreed amount is available as `agreedAmount` on the offer response. `ownerConfirmedCash` and `workerConfirmedCashReceived` show each confirmation.

### 6.6 Example hiring flow

Use the request ID and offer ID returned by earlier calls:

```powershell
$workBody = @{
  title = "Help with wheat harvest"
  description = "Harvest one acre of wheat"
  location = "Pune, Maharashtra"
  workDate = "2027-01-10"
  workersNeeded = 2
  expectedPayPerWorker = 800
} | ConvertTo-Json
$work = Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-requests" `
  -Headers $headers -ContentType "application/json" -Body $workBody

# A different signed-in worker submits:
$offerBody = @{ proposedAmount = 750 } | ConvertTo-Json
$offer = Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-requests/$($work.id)/offers" `
  -Headers $workerHeaders -ContentType "application/json" -Body $offerBody

# The owner can chat/counter; the worker accepts the owner's latest proposal:
$counterBody = @{ amount = 700 } | ConvertTo-Json
Invoke-RestMethod -Method Put `
  -Uri "$baseUrl/api/work-offers/$($offer.id)/counter" `
  -Headers $headers -ContentType "application/json" -Body $counterBody
Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-offers/$($offer.id)/accept" -Headers $workerHeaders

# After the work and physical cash handover:
Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-offers/$($offer.id)/complete" -Headers $workerHeaders
Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-offers/$($offer.id)/cash-payment" -Headers $headers
Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/work-offers/$($offer.id)/cash-received" -Headers $workerHeaders
```

## 7. Example finance call

The following PowerShell sequence registers, stores the returned token, and uses it to create a goal. Replace the sample values as needed.

```powershell
$baseUrl = "http://localhost:8080"
$registerBody = @{
  fullName = "Asha Sharma"
  email = "asha@example.com"
  password = "example-password"
  phoneNumber = "9876543210"
  location = "Pune"
} | ConvertTo-Json

$auth = Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/auth/register" `
  -ContentType "application/json" `
  -Body $registerBody

$headers = @{ Authorization = "Bearer $($auth.token)" }
$goalBody = @{
  title = "Emergency fund"
  targetAmount = 50000
  description = "Build an emergency savings fund"
} | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "$baseUrl/api/finance/goals" `
  -Headers $headers `
  -ContentType "application/json" `
  -Body $goalBody
```

## 8. Validation and response codes

- `200 OK`: successful reads and updates.
- `201 Created`: work request or worker offer created.
- `204 No Content`: listing deactivation or work-request cancellation.
- `400 Bad Request`: invalid request body, unsupported enum/date format, missing parameters, or field validation failures.
- `401 Unauthorized`: missing/invalid bearer token, or incorrect email/password at login.
- `403 Forbidden`: authenticated user is not allowed to access or change the requested resource.
- `404 Not Found`: requested user, goal, listing, work request, or offer was not found.
- `409 Conflict`: duplicate email/offer, full or closed request, invalid workflow transition, or a conflicting database record.
- `500 Internal Server Error`: unexpected server failure. The message does not expose internal exception details.

Validation errors have this shape:

```json
{
  "timestamp": "2026-12-22T12:30:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "Please correct the highlighted fields.",
  "validationErrors": {
    "title": "Title is required"
  }
}
```

All API errors use a consistent JSON response with the HTTP status also included in `status`. For example:

```json
{
  "timestamp": "2026-12-22T12:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "You have already submitted an offer for this request."
}
```

## 9. Implementation notes

- The application listens on port `8080` by default.
- Cash is exchanged outside the application; the API only records confirmation from both parties.
- `GET /api/listings/{id}` looks up by ID without filtering inactive listings, unlike the collection and search routes.
- The finance summary currently returns `null` for `totalIncome` and `totalSavings`; only expense total, remaining goal amount, and analysis are calculated.
