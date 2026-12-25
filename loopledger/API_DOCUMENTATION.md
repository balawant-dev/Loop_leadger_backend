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
6. Browse public listings without a token. Send the token when creating, updating, deleting, or viewing your own listings.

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

Use the returned token for authenticated calls. Registration currently reports duplicate-email errors through the generic server-error handler; see [Errors](#8-errors).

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

## 6. Example end-to-end calls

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

## 7. Validation and response codes

- `200 OK`: successful reads and successful create/update operations.
- `204 No Content`: listing deactivation.
- `400 Bad Request`: request validation failure.
- `401 Unauthorized`: authentication is required but no valid user is authenticated.
- `404 Not Found`: requested user, goal, or listing was not found.
- `500 Internal Server Error`: unhandled errors; the current generic handler also maps some business errors (such as duplicate registration email) to this status.

Validation errors have this shape:

```json
{
  "timestamp": "2026-12-22T12:30:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input data",
  "validationErrors": {
    "title": "Title is required"
  }
}
```

Not-found and generic errors use the same fields, with `validationErrors` omitted or null:

```json
{
  "timestamp": "2026-12-22T12:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "Listing not found"
}
```

## 8. Implementation notes

- The application listens on port `8080` by default.
- The Spring Security route matchers permit all HTTP methods on `/api/listings` and `/api/listings/{id}`, while listing management code expects an authenticated user. Always send a bearer token for create, update, and delete. The security matcher should be narrowed to the intended public `GET` routes to ensure unauthenticated write requests are rejected cleanly.
- `GET /api/listings/{id}` looks up by ID without filtering inactive listings, unlike the collection and search routes.
- The finance summary currently returns `null` for `totalIncome` and `totalSavings`; only expense total, remaining goal amount, and analysis are calculated.
