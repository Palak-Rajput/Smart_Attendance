# Smart Attendance Automation

Spring Boot + Selenium + MongoDB application that logs into your attendance portal on a schedule and automatically marks **Check-In**, **Start Break**, **End Break**, and **Check-Out**.

## Why local execution stops when your laptop is off

A Spring Boot app running only on your laptop (with `mongodb://localhost:27017`) stops whenever your laptop shuts down or goes to sleep.  
To run **24x7 even when your laptop is off**, host **MongoDB in the cloud (MongoDB Atlas)** and deploy the included [Dockerfile](Dockerfile) to an always-on cloud host.

---

## 1. Set Up Cloud MongoDB (MongoDB Atlas Free Tier)

1. Go to MongoDB Atlas and create a free **M0** cluster.
2. Under **Database Access**, create a database user (username + password).
3. Under **Network Access**, add `0.0.0.0/0` so your cloud server can connect from its dynamic IP.
4. Click **Connect -> Drivers -> Java** and copy your connection string. Add `/smart_attendance` before `?`:
   ```text
   mongodb+srv://<db_user>:<db_password>@cluster0.xxxxx.mongodb.net/smart_attendance?retryWrites=true&w=majority
   ```
   *(If your password has special characters like `@`, `#`, `:`, URL-encode them.)*

---

## 2. Configure Your Target Website

Set these environment variables in your cloud host (or in `.env` for local Docker testing; never commit `.env`):

1. `PORTAL_ENABLED=true` and `PORTAL_LOGIN_URL=<your portal login URL>`
2. `PORTAL_USERNAME` and `PORTAL_PASSWORD`
3. Inspect your website in Chrome DevTools (`Right-click -> Inspect`) and set the selectors:
   - `PORTAL_SELECTOR_USERNAME` (e.g. `id:email` or `name:username` or `css:input[type='email']`)
   - `PORTAL_SELECTOR_PASSWORD` (e.g. `id:password`)
   - `PORTAL_SELECTOR_LOGIN_BUTTON` (e.g. `css:button[type='submit']`)
   - `PORTAL_SELECTOR_POST_LOGIN` (optional element visible only after login)
   - `PORTAL_SELECTOR_CHECK_IN` (e.g. `text:Check In` or `id:checkInButton`)
   - `PORTAL_SELECTOR_START_BREAK` (e.g. `text:Start Break`)
   - `PORTAL_SELECTOR_END_BREAK` (e.g. `text:End Break`)
   - `PORTAL_SELECTOR_CHECK_OUT` (e.g. `text:Check Out`)
   - `PORTAL_SELECTOR_WORK_LOCATION` (optional radio to select before check-in, e.g. `css:input[name="WorkLocation"][value="Remote"]`)
   - `PORTAL_SELECTOR_SHIFT_SELECT` + `PORTAL_SHIFT_VALUE` (optional shift `<select>` and its value, required by some portals before check-in)
   - `PORTAL_SELECTOR_BREAK_TYPE` (optional default break-type radio for Start Break)

Selector prefixes supported: `id:`, `name:`, `xpath:`, `css:`, `text:` (plain values default to CSS selector).

> **Note:** Automated browser login cannot bypass CAPTCHAs or interactive 2FA/OTP prompts if your portal requires them on every login.

---

## 3. Deploy 24x7 in the Cloud

Push this project to a **private** GitHub repository (make sure `.env` is never committed), then deploy with either option:

### Option A: Railway (`railway.toml` included)
1. Create a new project on Railway from your GitHub repo — it automatically detects [railway.toml](railway.toml) and [Dockerfile](Dockerfile).
2. Add `MONGODB_URI`, `APP_TIMEZONE` (`Asia/Kolkata`), and all `PORTAL_*` variables in **Variables**.
3. Railway keeps the container running 24x7 with `/api/health` checks.

### Option B: Render (`render.yaml` included)
1. Create a **New Blueprint** (or Web Service using Docker) on Render from your GitHub repo — [render.yaml](render.yaml) pre-configures Docker + `/api/health` + env var placeholders.
2. Fill in `MONGODB_URI` and all `PORTAL_*` secrets in the Render dashboard.
3. **Important for Render Free Plan:** Render's free web service spins down after 15 minutes with no HTTP traffic. Either use a paid/always-on instance or configure a free external uptime ping (e.g. UptimeRobot / cron-job.org) to `GET https://<your-app>.onrender.com/api/health` every 5–10 minutes so the scheduler never sleeps.

### Option C: Any Cloud VM (Oracle Cloud Always Free / AWS EC2 / DigitalOcean)
1. Install Docker + Docker Compose on the VM.
2. Copy `.env.example` to `.env`, fill in `MONGODB_URI` and `PORTAL_*` values, and run:
   ```bash
   docker compose up -d --build
   ```

---

## 4. Save Your Schedule & Verify

Once deployed at `https://<your-cloud-url>`:

1. Check health & timezone:
   ```bash
   curl https://<your-cloud-url>/api/health
   ```
2. Save your schedule (stored permanently in MongoDB Atlas):
   ```bash
   curl -X POST https://<your-cloud-url>/api/schedule/save \
     -H "Content-Type: application/json" \
     -d '{
       "employeeId": "EMP001",
       "workingDays": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
       "checkInTime": "09:30:00",
       "checkOutTime": "18:30:00",
       "breaks": [
         {"startTime": "13:00:00", "durationMinutes": 45},
         {"startTime": "16:00:00", "durationMinutes": 15, "breakTypeSelector": "css:input[name=\"breakType\"][value=\"2\"]"}
       ],
       "enabled": true
     }'
   ```
   - Each entry in `breaks` is an optional scheduled break (multiple breaks supported, e.g. lunch + tea). `breakTypeSelector` picks the portal's break-type option for that break; omit it to use `PORTAL_SELECTOR_BREAK_TYPE`.
   - The legacy single-break fields `breakStartTime` + `breakDurationMinutes` still work when `breaks` is empty.
   - Update an existing schedule anytime with `PUT /api/schedule/{employeeId}`.
3. Test one manual action and inspect logs:
   ```bash
   curl -X POST "https://<your-cloud-url>/api/automation/trigger?employeeId=EMP001&action=CHECK_IN"
   curl "https://<your-cloud-url>/api/automation/logs?employeeId=EMP001"
   curl "https://<your-cloud-url>/api/attendance/history?employeeId=EMP001"
   ```
