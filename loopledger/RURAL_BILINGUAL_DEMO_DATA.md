# Rural Hindi-English Demo Data

Ye guide sample rural data aur live API upload karne ke safe tareeqe ko samjhati hai. API ko har text field me English, Hindi (Devanagari), ya dono ek saath accept karne ke liye banaya gaya hai. Sample records me dono languages hain.

## Files

- [`scripts/rural-demo-data.json`](./scripts/rural-demo-data.json): 5 expenses, 5 savings goals, 5 listings, 5 work requests, 5 offers aur 5 chat messages ka fictional bilingual sample dataset.
- [`scripts/upload-rural-demo-data.ps1`](./scripts/upload-rural-demo-data.ps1): JSON sample ko API endpoints par bhejne wala PowerShell script.
- [`API_DOCUMENTATION.md`](./API_DOCUMENTATION.md): har endpoint ki request/response shape aur status codes.
- [`PROJECT_CODE_FLOW_GUIDE.md`](./PROJECT_CODE_FLOW_GUIDE.md): backend layers, files aur request flow ka beginner guide.

Samples fictional hain: gaon, prices, work descriptions aur people kisi real vyakti ya transaction ka claim nahi karte.

## Hindi/English content kaise save hota hai?

DTO ke user-facing text fields `String` hain. JSON request UTF-8 encoding ke saath bheji jaati hai aur active JDBC connection URL me `characterEncoding=UTF-8` set hai. Isse Hindi text Java/JSON/database connection ke beech sahi tarah ja sakta hai.

Database/schema ko bhi Unicode-compatible charset (MySQL me `utf8mb4`) par hona chahiye. JDBC setting existing tables ki charset/collation ko migrate nahi karti. Agar Hindi text garbled ho ya insert fail ho, database aur table collation check/migrate karne se pehle backup lein.

API fields aur enum values machine-readable hi rehte hain, jaise `status: "OPEN"` aur JSON key `workDate`. User ke titles/descriptions/messages Hindi ya English ho sakte hain. Error messages abhi English me hain; ye sample-data change API error translation add nahi karta.

## Upload se pehle zaroori baat

Work offer sirf us vyakti se ban sakta hai jo request ka owner nahi hai. Isliye upload script do **pehle se maujood** accounts se login karta hai:

1. **Owner account**: expenses, goals, listings, work requests banata hai.
2. **Worker account**: alag account hona zaroori hai; isi se har work request par ek offer banta hai.

Script kisi account ko register nahi karta, fake worker identity nahi banata, aur password ko file me save nahi karta. Run karte waqt dono passwords PowerShell secure prompt se liye jaate hain. Password API login request ke liye runtime me use hota hai; bearer tokens sirf process memory me rehte hain.

Live production API me records permanently create ho sakte hain. Script ko pehle preview karein, aur upload se pehle ensure karein ki owner/worker account aur target deployment sahi hain. Script duplicate-check/idempotency provide nahi karta; dobara run karne se duplicate expenses, goals, listings ya requests ban sakte hain. API workflow me sab endpoints ke liye ek shared database transaction nahi hai; beech me failure ho to kuch records pehle se create ho sakte hain.

## Run karna

Windows PowerShell me:

```powershell
cd .\loopledger
.\scripts\upload-rural-demo-data.ps1 -PreviewOnly
.\scripts\upload-rural-demo-data.ps1
```

Default API root:

```text
https://loopleadgerbackend-production.up.railway.app
```

Kisi aur environment par `-BaseUrl` de sakte hain:

```powershell
.\scripts\upload-rural-demo-data.ps1 `
  -BaseUrl "https://your-api-host.example" `
  -PreviewOnly
```

`-PreviewOnly` sirf planned record counts dikhata hai; network request ya login nahi hota. Normal run me pehle owner login aur phir worker login hota hai. Agar login fail ho ya dono accounts same hon, upload shuru hone se pehle script ruk jaata hai.

## Kya create hota hai?

| Section | Count | API route | Ownership |
|---|---:|---|---|
| Expenses | 5 | `POST /api/finance/expenses` | Owner |
| Savings goals | 5 | `POST /api/finance/goals` | Owner |
| Listings | 5 | `POST /api/listings` | Owner |
| Work requests | 5 | `POST /api/work-requests` | Owner |
| Work offers | 5 | `POST /api/work-requests/{id}/offers` | Worker |
| Chat messages | 5 | `POST /api/work-offers/{id}/messages` | Owner |

Har offer ek alag work request par hai. Offers negotiation (`NEGOTIATING`) state me chhode jaate hain, taaki owner aur worker chat/counter APIs ke through demo flow aage chala saken. Script cash payment confirm nahi karta aur koi real cash transfer nahi hota.
