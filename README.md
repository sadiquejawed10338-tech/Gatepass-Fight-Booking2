# Gatepass: AI-Powered Flight Booking with a RAG Chatbot

Full-stack GenAI hackathon project. Users search flights, book seats, view and cancel tickets, and ask an
embedded **RAG chatbot** about flights, schedules and *their own* tickets.

| Layer | Technology |
|---|---|
| Frontend | React 18, React Router, Vite, plain CSS (no UI kit) |
| Backend | Java 17, Spring Boot 3.3, Spring Security (JWT), Spring Data JPA, Bean Validation |
| Database | MySQL 8 |
| GenAI | Google Gemini API: `gemini-embedding-001` (embeddings) and `gemini-2.5-flash` (answers) |

---

## How it works (one picture)

```
 React app ──(JWT)──►  Controllers  ──►  Services  ──►  Repositories ──► MySQL
 (Vite)                (HTTP only)       (all logic)     (SQL only)        users, flights, bookings,
    ▲                                         │                            rag_document (text + vector)
    │                                         ▼
    │                                   RAG pipeline
    │        question ─► embed ─► hybrid search (user-scoped) ─► grounded prompt ─► Gemini ─► answer
    └───────────────────────────── answer + sources ◄────────────────────────────────────────────┘
```

**RAG pipeline (backend/src/main/java/com/gatepass/rag)**

1. **Index.** `RagDocumentFactory` writes every flight and ticket as a plain sentence. `RagIndexer` keeps these
   sentences in the `rag_document` table. They are rewritten *inside the booking transaction*, so seats and
   ticket status are never stale. Vectors are computed right after commit, in the background.
2. **Retrieve.** `RagRetriever` embeds the question, then ranks documents with `HybridScorer`
   (55% cosine similarity + 45% keyword match on cities, codes, dates, PNRs). Two pools are searched:
   upcoming public flights, and **only the signed-in user's tickets** (filtered in SQL by the id from the JWT).
3. **Generate.** `ChatService` builds a prompt that contains the retrieved facts and strict rules
   ("answer only from CONTEXT"), then calls Gemini via `GeminiClient`. The UI also shows which records the
   answer was based on.

## Folder structure

```
gatepass/
├── backend/
│   ├── pom.xml
│   ├── .env.example                 # copy to .env (git-ignored)
│   └── src/main/java/com/gatepass/
│       ├── GatepassApplication.java
│       ├── config/       AppProperties, AppConfig (IST clock), SecurityConfig (JWT, CORS, 401/403 JSON)
│       ├── security/     JwtService, JwtAuthFilter, CurrentUser, RateLimiter
│       ├── controller/   AuthController, FlightController, BookingController, ChatController   (HTTP only)
│       ├── service/      AuthService, FlightService, BookingService                           (business rules)
│       ├── repository/   User/Flight/Booking/RagDocument repositories                          (database access)
│       ├── entity/       User, Flight, Booking, RagDocument, enums
│       ├── dto/          request/response records with validation rules (entities are never exposed)
│       ├── exception/    ApiException, ErrorResponse, GlobalExceptionHandler
│       ├── rag/          GeminiClient, RagDocumentFactory, RagIndexer, RagRetriever, HybridScorer, ChatService ...
│       ├── catalog/      AirportCatalog
│       └── seed/         DataSeeder (creates a week of flights on first start)
│   └── src/test/         HybridScorerTest
├── frontend/
│   ├── .env.example
│   └── src/
│       ├── api/          client.js (the only file that calls fetch)
│       ├── context/      AuthContext, ToastContext
│       ├── components/   Navbar, FlightRow, BoardingPass, ChatWidget, ConfirmDialog, ...
│       ├── pages/        Home, Results, Book, Confirmation, MyTrips, Auth
│       ├── utils/        format.js
│       └── styles/       index.css
├── docs/VIVA_GUIDE.md               # questions an invigilator may ask, with answers
├── docker-compose.yml               # optional MySQL
└── README.md
```

## Setup

**Prerequisites:** Java 17+, Maven 3.9+, Node 18+, MySQL 8 (or Docker), and a free Gemini API key from
<https://aistudio.google.com/apikey>.

### 1. Database
Either use your own MySQL, or run `docker compose up -d` in the project root (user `root`, password `change-me`).
The `gatepass` database is created automatically.

### 2. Backend
```bash
cd backend
cp .env.example .env        # then edit .env: DB_PASS, JWT_SECRET (32+ chars), GEMINI_API_KEY
mvn spring-boot:run
```
On first start the app creates the tables, seeds about 780 flights for the next 7 days (8 airports, every route,
2 departures a day), and starts embedding them in the background (watch the log for "Embedded 50 documents").
The chatbot works with keyword search straight away and gets better as embeddings finish (a minute or so).

Generate a secret: `openssl rand -base64 48`.

### 3. Frontend
```bash
cd frontend
cp .env.example .env        # VITE_API_URL=http://localhost:8080/api
npm install
npm run dev                 # http://localhost:5173
```

### 4. Run the tests
```bash
cd backend && mvn test
```

## API

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | no | create account, returns JWT |
| POST | `/api/auth/login` | no | sign in, returns JWT (rate limited) |
| GET | `/api/auth/me` | yes | current user |
| GET | `/api/flights/airports` | no | airport list |
| GET | `/api/flights/search?from=DEL&to=BOM&date=2026-12-25&passengers=2` | no | search flights with enough free seats |
| GET | `/api/flights/upcoming?limit=8` | no | next departures |
| GET | `/api/flights/{id}` | no | one flight |
| POST | `/api/bookings` | yes | book `{ flightId, passengerNames[] }` |
| GET | `/api/bookings` | yes | my tickets |
| GET | `/api/bookings/{id}` | yes | one of my tickets (404 if not mine) |
| DELETE | `/api/bookings/{id}` | yes | cancel my ticket, seats are released |
| POST | `/api/chat` | yes | `{ message, history[] }` → `{ reply, sources[] }` (15/min per user) |

Every error has the same shape: `{ status, error, message, fieldErrors, timestamp }`.

## Security checklist (what the judges look for)

| Requirement | Where |
|---|---|
| API keys stay on the backend | `GEMINI_API_KEY` is read from the environment in `AppProperties`; only `GeminiClient` uses it; sent in a header, never logged, never sent to the browser. `.env` is git-ignored, `.env.example` is committed. |
| Input validation | Bean Validation on every DTO and on query parameters (`@Valid`, `@Validated`): lengths, patterns, ranges, future dates. Unknown airports rejected. |
| Authentication | BCrypt password hashes; stateless JWT (HS256, 2h expiry); app refuses to start with a weak `JWT_SECRET`. |
| Users only see their own tickets | The user id comes only from the verified JWT (`CurrentUser`). Every ticket query filters by it (`findByIdAndUserId`). Another user's id returns 404. The chatbot's ticket pool is filtered in SQL by the same id. |
| Price and seats cannot be tampered with | Client sends only `flightId` and names. The server reads the fare and recomputes the total. |
| No overselling | `SELECT ... FOR UPDATE` row lock on the flight inside one transaction. |
| Clean errors | `GlobalExceptionHandler` returns uniform JSON, logs details server-side, never returns stack traces. |
| Abuse protection | Login/register and chat are rate limited. CORS allows only the configured frontend origin. |
| Prompt injection | Retrieved text is labelled as data in the system prompt; the model can only read, it has no tools to book or cancel. |

## Demo script

1. Register, sign in, search **Delhi → Mumbai** for tomorrow, select a flight, enter names, confirm. Note the PNR.
2. Open the chat: *"Which flights go from Delhi to Mumbai tomorrow?"* then *"What is the status of my ticket?"*.
3. In **My trips**, cancel the ticket. Ask the chat again: it now says **Cancelled** (live data).
4. Register a second user. Ask the chat about the first user's PNR: it has no such information.
5. In a REST client, call `GET /api/bookings/<first user's id>` with the second user's token: 404.
6. Show `.env.example`, the folder structure and `GlobalExceptionHandler`.

## Deploying the frontend to Vercel (optional)

Vercel hosts only the React app. The Spring Boot API and MySQL need a separate host (Render, Railway, Aiven...).

1. Push the whole project to GitHub with git (not drag and drop on the website, which can silently skip folders).
   Check on GitHub that `frontend/src/main.jsx` exists.
2. In Vercel: **Add New Project**, import the repo, then either
   * set **Root Directory** to `frontend` (uses `frontend/vercel.json`), or
   * leave Root Directory empty (uses the `vercel.json` in the repo root, which builds inside `frontend`).
3. Add the environment variable `VITE_API_URL` = `https://<your-backend-host>/api`, then redeploy.
4. On the backend host set `CORS_ORIGIN` to your Vercel URL, plus `DB_URL`, `DB_USER`, `DB_PASS`, `JWT_SECRET`, `GEMINI_API_KEY`.

Both `vercel.json` files also rewrite every path to `index.html`, so refreshing on `/trips` works.

## Troubleshooting

* **"JWT_SECRET must be set"**: create `backend/.env` from `.env.example` (run the backend from the `backend` folder).
* **MySQL access denied**: check `DB_USER` / `DB_PASS` in `.env`.
* **Chat says the AI service is unavailable**: check `GEMINI_API_KEY`; free keys have rate limits, wait a minute.
  Model names can be changed with `GEMINI_CHAT_MODEL` / `GEMINI_EMBED_MODEL` in `.env`.
* **CORS error in the browser**: set `CORS_ORIGIN` to the exact URL of the frontend (comma separate several).
* **No flights found after a week**: restart the backend; it reseeds when no upcoming flights remain.
