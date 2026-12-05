# GitHub Codespaces Setup Guide (Beginner-Friendly)

**Official Project Title:** IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform  
**Tagline:** Connect Ideas. Discover Potential. Build Innovation.

This guide explains how to develop, run, and test **IdeaBridge** completely inside your web browser using **GitHub Codespaces**—with **zero local installation** of JDK 21, Apache Maven, MySQL Server, or MySQL Workbench.

---

## 1. What GitHub Codespaces Sets Up Automatically

When you launch a Codespace for this repository, `.devcontainer/` automatically builds and starts two connected containers:

1. **Development Container (`app` — Ubuntu 24.04):**
   - **JDK 21** (`JAVA_HOME=/usr/lib/jvm/java-21`)
   - **Apache Maven 3.9.9**
   - **Node.js 22 LTS & npm** (for React + Vite frontend tooling only)
   - **MySQL 8 CLI client** (`mysql`)
   - **Git & Make**
   - Pre-installed VS Code extensions for **Java, Spring Boot, ESLint, Prettier, Tailwind CSS, React, and SQLTools (MySQL)**
2. **MySQL 8.4 Container (`mysql` — Private Internal Service):**
   - Automatically creates the `ideabridge_db` database with UTF-8 (`utf8mb4`) support.
   - Automatically creates the dedicated application user `ideabridge_user`.
   - Stores data in a named Docker volume (`mysql-data`) so your database persists across container restarts.
   - Runs **privately** on port `3306` inside the Docker network (never exposed publicly to the internet).

---

## 2. Optional: Configure a Custom `DB_PASSWORD` Secret in GitHub

No hardcoded passwords are stored in this repository.

- **Zero-config default:** If you do not configure any secret, the Codespace automatically generates a unique random password for your personal Codespace inside a Git-ignored `.devcontainer/.env` file and passes it to both MySQL and Spring Boot.
- **Recommended for custom passwords (GitHub Codespaces Secrets):**
  1. On GitHub, click your profile picture (top-right) → **Settings**.
  2. In the left sidebar, go to **Codespaces** → **Secrets** → **New secret**.
  3. Set Name to `DB_PASSWORD` and enter a strong password of your choice.
  4. Under **Repository access**, select **`legend17-26/idea-bridge`** and click **Add secret**.

When your Codespace starts, `.devcontainer/setup.sh` automatically synchronizes the MySQL `ideabridge_user` password with your `DB_PASSWORD` secret.

---

## 3. Step-by-Step: Open IdeaBridge in GitHub Codespaces

### Step 1: Create a Codespace
1. Open the repository in your browser: https://github.com/legend17-26/idea-bridge
2. Click the green **`<> Code`** button.
3. Switch to the **Codespaces** tab.
4. Click **Create codespace on main**.

### Step 2: Wait for Automatic Environment Setup
- The first startup takes a few minutes while GitHub builds the Ubuntu container, starts MySQL 8.4, runs `.devcontainer/setup.sh`, installs frontend npm packages, and downloads Maven dependencies.
- Wait until the terminal shows **`Setup complete!`**.

### Step 3: Verify Installed Tools and Database Connection
Open a terminal in Codespaces (`Ctrl + \`` or **Terminal → New Terminal**) and check:

```bash
java -version
mvn -version
node -v
npm -v
make db-check
```

You should see Java 21, Maven 3.9.x, Node 22.x, and MySQL returning `ideabridge_db`.

---

## 4. Start the Backend (Java 21 + Spring Boot)

In **Terminal 1**, run:

```bash
cd backend
mvn spring-boot:run
```

*(Shortcut from repo root: `make backend`)*

Wait until you see:
`Started IdeaBridgeApplication in ... seconds`

### Run Backend Unit Tests
```bash
cd backend
mvn clean test
```

*(Shortcut: `make backend-test`)*

---

## 5. Start the Frontend (React + Vite)

Open a **second terminal** (`+` button in the terminal panel) and run:

```bash
cd frontend
npm install
npm run dev
```

*(Shortcut from repo root: `make frontend`)*

Vite starts on port **`5173`** (`0.0.0.0:5173`).

### Build Frontend for Production
```bash
cd frontend
npm run build
```

*(Shortcut: `make frontend-build`)*

---

## 6. Access Forwarded Ports in Your Browser

Look at the **Ports** tab next to the Terminal panel in VS Code:

| Service | Port | Visibility | How to Access |
| :--- | :---: | :--- | :--- |
| **React Frontend** | `5173` | Forwarded for browser access | Hover over port `5173` → click the **Globe icon (Open in Browser)** |
| **Spring Boot Backend** | `8080` | Forwarded for browser access | Hover over port `8080` → click **Open in Browser**, then add `/api/health` |
| **MySQL 8 Service** | `3306` | **Private (Internal Only)** | Accessible only inside the Codespace via hostname `mysql:3306` |

### How Frontend Talks to Backend in Codespaces
- The frontend Axios client (`frontend/src/services/api.js`) defaults to the relative path **`/api`**.
- Vite proxies all `/api/*` requests directly to the Spring Boot server inside the same container (`http://127.0.0.1:8080`).
- This means opening `https://<your-codespace>-5173.app.github.dev/api/health` in your browser routes cleanly through Vite to Spring Boot—without hardcoded `localhost` failures!

---

## 7. Test the Health Endpoint

### Inside the Codespaces Terminal
```bash
curl http://localhost:8080/api/health
```

Expected response:
```json
{"status":"UP","application":"IdeaBridge"}
```

### Through the Frontend Vite Proxy
With both backend and frontend running:
```bash
curl http://localhost:5173/api/health
```

### In Your Web Browser
1. Open the forwarded URL for port `8080` and append `/api/health` (e.g., `https://<your-codespace>-8080.app.github.dev/api/health`).
2. Or open the forwarded URL for port `5173` and append `/api/health`.

---

## 8. Inspecting MySQL Without MySQL Workbench

You can inspect `ideabridge_db` directly inside Codespaces in two ways:

1. **Terminal (MySQL CLI):**
   ```bash
   MYSQL_PWD="$DB_PASSWORD" mysql -h "$DB_HOST" -u "$DB_USERNAME" "$DB_NAME"
   ```
   Example query:
   ```sql
   SHOW DATABASES;
   SELECT DATABASE(), VERSION();
   ```
2. **SQLTools VS Code Extension (Pre-installed):**
   - Click the **SQLTools (cylinder)** icon in the left Activity Bar → **Add New Connection** → **MySQL**.
   - Server Address: `mysql`, Port: `3306`, Database: `ideabridge_db`, Username: `ideabridge_user`, Password: your `DB_PASSWORD` value.

---

## 9. Troubleshooting

- **Backend fails to start with a MySQL connection error:**
  - Verify the MySQL container is healthy by running `make db-check`.
  - Confirm environment variables are present: `env | grep -E 'DB_HOST|DB_PORT|DB_NAME|DB_USERNAME'` (never print `DB_PASSWORD` in shared logs).
  - If you changed your `DB_PASSWORD` Codespaces Secret after creating the Codespace, run `bash .devcontainer/setup.sh` or rebuild the container (**Command Palette → Codespaces: Rebuild Container**).
- **Frontend page does not open or shows `502` on `/api/health`:**
  - Make sure both servers are running in separate terminals (`mvn spring-boot:run` in `backend/` and `npm run dev` in `frontend/`).
  - Check the **Ports** tab to confirm `5173` and `8080` are listed as running.
- **Browser shows `401 Unauthorized` on other `/api/...` routes:**
  - This is expected in Phase 1. Only `GET /api/health` is publicly accessible; all other endpoints remain protected by Spring Security until Phase 2.
- **Container feels slow or dependencies look stale:**
  - Open Command Palette (`Ctrl + Shift + P`) → run **`Codespaces: Rebuild Container`**. Your `mysql-data` volume and committed workspace files are preserved.
