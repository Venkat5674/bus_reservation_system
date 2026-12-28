# BusBooker — Cloud Bus Reservation System (Spring Boot + MongoDB Atlas)

A production-ready full-stack Bus Reservation & Fleet Operations platform built with **Java 21 LTS**, **Spring Boot 3.5.10**, **Spring Security 6 (Stateless JWT)**, **MongoDB Atlas**, **OpenPDF**, **Thymeleaf**, **Three.js**, and **Leaflet.js**, tuned for **Render Free Tier (512 MB RAM)**.

---

## Core Architecture & Features

- **Database (MongoDB Atlas):** `users`, `buses`, `routes`, `schedules`, `seat_locks`, `bookings`, `payments` collections with compound unique indexes (`uniq_schedule_seat` preventing double-booking atomically).
- **5-Minute Seat Hold & Concurrency Defense:** Selecting seats acquires atomic locks in `seat_locks` (`HELD`, 5-minute TTL) swept every 30s by `SeatHoldExpirationJob`. Concurrent hold attempts return HTTP `409 Conflict`.
- **Two Roles (`ROLE_ADMIN` & `ROLE_PASSENGER`):** Salted BCrypt passwords, HMAC SHA-256 stateless JWTs, and strict IDOR ownership checks on bookings, payments, cancellations, profile updates, and ticket PDFs.
- **Booking Pipeline:** Search Schedules (with filters & Leaflet route maps) -> 3D Perspective / 2D Seat Map -> 5-Min Seat Hold -> Passenger Details -> Test-Mode Payment (supports simulated decline & retry) -> 3D Interactive Ticket Flip & In-Memory E-Ticket PDF (`OpenPDF`, zero local disk files).
- **Cancellation & Tiered Refund:** Releases locks immediately so seats become bookable again and restores schedule `availableSeats` (`>=24h`: 100%, `4-24h`: 75%, `<4h`: 50%).
- **HTTPS Email Notifications:** Uses Java `HttpClient` over HTTPS (`Resend` or `Brevo` API; never SMTP) with a clean `log` dry-run mode when no key is set.
- **Accessible 3D UI:** Lazy-loaded Three.js 3D coach on Home with automatic WebGL/2D fallback, subtle 3D result card tilt, 3D/2D coach seat deck toggle, 3D ticket flip, and full `prefers-reduced-motion` support.

---

## Local Setup

1. **Prerequisites:** Java 21 LTS + MongoDB (local MongoDB Community OR free MongoDB Atlas URI).
2. **Run Automated Tests (uses in-memory pure-Java Mongo wire server — no external DB needed):**
   ```bash
   ./mvnw clean test        # Linux / macOS
   .\mvnw.cmd clean test    # Windows
   ```
3. **Run Locally with MongoDB Atlas (or local MongoDB):**
   ```bash
   export MONGODB_URI="mongodb+srv://<user>:<password>@<cluster>.mongodb.net/busdb?retryWrites=true&w=majority"
   ./mvnw spring-boot:run
   ```
   Open `http://localhost:8080/`.

---

## MongoDB Atlas Setup (Free M0 Cluster)

1. Sign in to [MongoDB Atlas](https://cloud.mongodb.com/) and create a **Free M0 Cluster**.
2. Go to **Database Access** -> create a database user (username + password, avoid special unencoded chars or URL-encode them).
3. Go to **Network Access** -> click **Add IP Address** -> select **Allow Access from Anywhere (`0.0.0.0/0`)** so Render's dynamic IPs can connect.
4. Click **Connect -> Drivers** and copy your connection string, making sure `/busdb` is included before `?`:
   ```text
   mongodb+srv://<username>:<password>@cluster0.xxxxx.mongodb.net/busdb?retryWrites=true&w=majority
   ```

---

## Environment Variables Checklist

| Variable | Required in Prod | Default / Example | Purpose |
| :--- | :---: | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Yes | `prod` | Enables production config & probe settings |
| `PORT` | Render sets it | `10000` (local `8080`) | HTTP listen port |
| `SERVER_ADDRESS` | Yes | `0.0.0.0` | Bind all container interfaces |
| `MONGODB_URI` | **Yes** | `mongodb+srv://...` | Online MongoDB Atlas connection string |
| `JWT_SECRET` | **Yes** | 64+ char random string | HMAC SHA-256 JWT signing key |
| `ADMIN_EMAIL` | Optional | `vpamudurti@gmail.com` | Initial bootstrap admin email |
| `ADMIN_PASSWORD` | **Yes** | Strong password | Initial bootstrap admin password |
| `APP_CORS_ORIGINS` | Recommended | `https://bus-reservation-system-mxoi.onrender.com` | Allowed CORS origins |
| `EMAIL_PROVIDER` | Optional | `log` (`resend` or `brevo`) | HTTPS email dispatch mode |
| `EMAIL_API_KEY` | If Resend/Brevo | `re_...` | API key for HTTPS email provider |
| `EMAIL_FROM` | Optional | `BusBooker <no-reply@busbooker.app>` | Sender address |

---

## Render Deployment Steps

1. Push the updated repository to GitHub (`main` branch).
2. Open your service (`bus-reservation-system-mxoi`) in **Render Dashboard -> Environment**.
3. Set **Runtime = Docker**, **Health Check Path = `/actuator/health`**, and add:
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `PORT` = `10000`
   - `SERVER_ADDRESS` = `0.0.0.0`
   - `MONGODB_URI` = *(your MongoDB Atlas URI including `/busdb`)*
   - `JWT_SECRET` = *(strong 64-char secret)*
   - `ADMIN_EMAIL` = `vpamudurti@gmail.com`
   - `ADMIN_PASSWORD` = *(your chosen admin password)*
   - `APP_CORS_ORIGINS` = `https://bus-reservation-system-mxoi.onrender.com`
4. Click **Manual Deploy -> Clear build cache & deploy** (or push to `main`).

---

## Post-Deploy Verification Checklist

- [ ] `GET https://bus-reservation-system-mxoi.onrender.com/actuator/health` returns `200 {"status":"UP","groups":["liveness","readiness"]}` (confirms MongoDB Atlas connectivity too!).
- [ ] `GET https://bus-reservation-system-mxoi.onrender.com/` loads the Home page with 3D coach canvas (or 2D mode toggle).
- [ ] `GET /api/schedules/search` returns the bootstrapped sample routes (Hyderabad->Bangalore, Mumbai->Pune, etc.).
- [ ] Register a Passenger on `/register` -> select a seat on `/seat-selection` -> verify 5-minute hold timer -> enter passenger details -> process test payment -> flip 3D ticket & download E-Ticket PDF on `/confirmation`.
- [ ] Cancel the ticket on `/my-bookings` -> verify refund shown and seat returns to Available.
- [ ] Sign in at `/admin-login` -> verify `/admin-dashboard`, `/admin/buses`, `/admin/routes`, `/admin/schedules` load metrics and CRUD works.
