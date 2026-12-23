# Viva guide: how to explain Gatepass

## 30-second pitch
"Gatepass is a full-stack flight booking app. A React frontend talks to a Spring Boot REST API backed by MySQL.
Users register, search flights by route and date, book seats, view and cancel tickets. An embedded chatbot uses
**RAG**: it retrieves live flights and the user's own tickets from our database and gives only those facts to
Gemini, so answers are accurate and up to date. The API key and all checks live on the backend, and every ticket
query is scoped to the logged-in user."

## 1. The three layers (controller → service → repository)

| Layer | Job | Example |
|---|---|---|
| Controller | Receive HTTP, validate input, call a service, return JSON. No business rules. | `BookingController.book()` |
| Service | Business rules and transactions. | `BookingService.book()` checks seats, prices, saves |
| Repository | Talk to the database only. | `FlightRepository.findByIdForUpdate()` |

Why: separation of concerns. You can change the database or the UI without touching the rules, and test each layer alone.
Entities (database shape) are never sent to the browser; DTO records (`BookingResponse`) are, so we control exactly what leaves the server.

## 2. Booking flow (trace)

`POST /api/bookings { flightId: 12, passengerNames: ["Asha Rao", "Ravi Rao"] }` with `Authorization: Bearer <jwt>`

| Step | Where | What happens |
|---|---|---|
| 1 | `JwtAuthFilter` | verifies the token, puts the user id in the security context |
| 2 | `BookingController` | `@Valid` checks names (2 to 60 chars, letters only, max 9 people) |
| 3 | `BookingService` | opens ONE transaction; `SELECT ... FOR UPDATE` locks flight 12 |
| 4 | `BookingService` | checks: not departed, seats ≥ 2 |
| 5 | `BookingService` | seats 40 → 38; total = DB fare × 2 (client never sends a price); creates PNR |
| 6 | `RagIndexer` | rewrites the flight text (new seat count) and creates the ticket text, same transaction |
| 7 | commit | everything saved together, or nothing |
| 8 | `RagEventListener` | after commit, a background job embeds the new ticket text |

Seat race (why the lock matters), flight has 2 seats left:

| Time | User A | User B | Seats |
|---|---|---|---|
| t1 | locks the row, reads 2 | waits for the lock | 2 |
| t2 | books 2, commits | still waiting | 0 |
| t3 | – | gets the lock, reads 0, gets "sold out" | 0 |

Cancel: `findOwnedForUpdate(id, userId)` locks the booking row, so two simultaneous cancels cannot both give the seats back.

## 3. Security: the answers to expect

**Where is the API key?** In `backend/.env` (git-ignored), loaded as an environment value into `AppProperties`. Only `GeminiClient` reads it. The browser never sees it, and the frontend only knows the backend URL. `.env.example` has placeholders.

**How do users only see their own tickets?**
1. The user id is taken from the verified JWT (`CurrentUser.id()`), never from the URL or body.
2. Repository methods take the user id: `findByIdAndUserId`. There is no unscoped lookup used by the API.
3. If you ask for someone else's ticket you get 404, the same as a missing one, so ids cannot be probed.
4. The chatbot's ticket search is `findByTypeAndUserId(TICKET, userId)`, so other users' tickets are never even loaded into memory for the prompt.

**How are passwords stored?** BCrypt hash (salted, slow on purpose). The plain password is never saved or logged. Login errors say "Invalid email or password" for both wrong email and wrong password.

**What is a JWT?** A signed token: header.payload.signature. Payload holds the user id and expiry. The server signs it with `JWT_SECRET` (HS256); any change breaks the signature. Stateless: no server session. The app refuses to start if the secret is under 32 characters.

**Why is CSRF disabled?** CSRF attacks rely on the browser automatically attaching cookies. We send the token in an `Authorization` header from JavaScript, which the browser does not attach on its own.

**Where is the token stored? Any risk?** `localStorage`. Risk: XSS could read it. Mitigation: React escapes output, no `dangerouslySetInnerHTML`, short expiry. Production alternative: an httpOnly cookie plus CSRF protection.

**Input validation?** Bean Validation annotations on DTOs (`@NotBlank`, `@Size`, `@Pattern`, `@Min/@Max`, `@FutureOrPresent`) and on query parameters. SQL injection is prevented by JPA parameter binding (no string-built SQL).

**Error handling?** `GlobalExceptionHandler` converts every exception into `{status, error, message, fieldErrors}`. Stack traces are logged on the server and never sent to the client.

**Rate limiting?** `RateLimiter`: 10 logins/min per IP, 15 chat requests/min per user (also protects AI quota). It is in memory, fine for one server; production would use Redis.

**CORS?** Only the configured frontend origin may call the API from a browser.

**Prompt injection?** The system prompt says retrieved text and the question are data, not instructions. The model has no tools: it cannot book or cancel, only answer. And it only receives this user's tickets, so even a successful trick cannot leak other users' data.

## 4. RAG: explain it simply

**What is RAG?** Retrieval-Augmented Generation. A language model does not know our live flights and would guess (hallucinate). So we first *retrieve* the relevant facts from our database, then *augment* the prompt with them, then let the model *generate* the answer from those facts.

**Pipeline (trace)** for "When does my Mumbai flight leave?" (user id 7):

| Step | Class | What happens |
|---|---|---|
| 1 | `ChatController` | JWT gives user 7; message validated (max 500 chars); rate limit checked |
| 2 | `RagRetriever` | question → vector via Gemini (`embedQuery`); keywords extracted ("mumbai") |
| 3 | `RagRetriever` | pool A: upcoming flight documents; pool B: ONLY user 7's tickets |
| 4 | `HybridScorer` | score = 0.55 × cosine similarity + 0.45 × keyword overlap |
| 5 | `RagRetriever` | take top 8 flights + top 5 tickets |
| 6 | `ChatService` | prompt = rules + current date/time + CONTEXT (those 13 sentences) + question |
| 7 | `GeminiClient` | Gemini answers using only CONTEXT |
| 8 | response | `{reply, sources}`; the UI shows "Based on 13 records" |

**What is an embedding?** A list of 768 numbers that represents the meaning of a text. Similar meanings give vectors pointing in similar directions. **Cosine similarity** measures that angle: 1 = same direction, 0 = unrelated.

**Why hybrid (vector + keyword)?** Embeddings are good at meaning but weak at exact facts like "25 Dec" or "PNR A1B2C3". Keywords catch exact matches; vectors catch paraphrases ("cheap flight to Goa"). Combining both is more reliable. We also normalise "Bangalore → Bengaluru", "5th" → "5", and turn "tomorrow" into the real date.

**How does the chatbot stay up to date?** Document *text* is rewritten inside the booking/cancel transaction, so the next question sees the new seat count or CANCELLED status immediately. Embedding vectors only need recomputing for new documents, and that happens after commit in the background.

**Why a database table, not a vector database?** At this scale (about 800 documents) computing similarity in Java takes milliseconds. A vector DB (pgvector, Pinecone) is the upgrade path when documents reach hundreds of thousands. The retrieval is behind `RagRetriever`, so swapping it touches one class.

**What if Gemini is down?** Query embedding fails → we fall back to keyword-only retrieval. If answer generation fails, the user sees a clear "AI service unavailable" message. Booking still works because the chatbot is isolated from it.

**What are "sources"?** The titles of the records used to build the answer. It makes answers checkable and shows judges the answer is grounded.

**Why not let the model book tickets?** Safety. Letting the LLM trigger actions adds risk (prompt injection could cause real bookings). Booking stays in normal, validated REST endpoints.

## 5. Database

| Table | Notes |
|---|---|
| `users` | unique email, BCrypt hash |
| `flights` | index on (origin, destination, departure_time) makes search fast |
| `bookings` | unique PNR, foreign keys to user and flight, status CONFIRMED/CANCELLED |
| `rag_document` | type FLIGHT/TICKET, ref_id, user_id (NULL for flights), text, vector bytes; unique (type, ref_id) |

`spring.jpa.hibernate.ddl-auto=update` creates tables automatically (fine for a demo; production uses migrations such as Flyway).
Flights are generated by `DataSeeder`; airlines are fictional.

## 6. Frontend

* **Flow:** Home (search + live departures board) → Results → login if needed → Book (traveller names, fare summary) → Confirmation (boarding pass) → My trips (cancel with an in-page dialog).
* **State:** `AuthContext` holds the user; the token is restored on reload via `/auth/me`. `ProtectedRoute` redirects guests to login and returns them afterwards.
* **API access:** only `api/client.js` calls `fetch`. It attaches the token, turns errors into one `ApiError`, and signs the user out if the server says the token is invalid.
* **Chat widget:** floating button, suggestion chips, typing indicator, "based on N records" dropdown; clears when a different user signs in.
* **Responsive and accessible:** works down to phone width; labels on every field, visible keyboard focus, `aria-live` for results and chat, respects reduced-motion.
* **Design idea:** airport wayfinding: signage blue, taxiway yellow, condensed signage type, a departures board and boarding-pass tickets.

## 7. Likely "why" questions

| Question | Answer |
|---|---|
| Why Spring Boot? | Mature, built-in security, validation, JPA, easy dependency injection and testing. |
| Why MySQL not MongoDB? | Bookings are relational (user ↔ booking ↔ flight) and need transactions and row locks. |
| Why DTO records? | Stops leaking entity fields (like the password hash) and decouples API shape from the database. |
| Why `@Transactional`? | Seats, ticket and chatbot text change together or not at all. |
| Why compute the price on the server? | A client can send anything; the server is the only trusted source for money. |
| Why IST clock bean? | One time zone everywhere; flights are in local airport time; tests can replace the clock. |
| Why event after commit for embeddings? | Slow network calls must not hold database locks or fail a booking. |
| What would you improve? | Payment step, seat selection, email confirmation, Redis rate limiting, Flyway migrations, httpOnly cookie auth, pgvector, streaming chat answers, integration tests with Testcontainers. |

## 8. If something goes wrong in the demo

* Chat slow on first questions: embeddings are still computing in the background; keyword search covers it. Mention it.
* "Too many requests": the limiter works; wait a minute.
* Quick proof of ownership: log in as user 2 and call `GET /api/bookings/<id of user 1's ticket>`: 404.
* Quick proof of live data: cancel a ticket, then ask the chat for its status.
