# IdeaBridge Frontend

React.js + Vite frontend for **IdeaBridge – A Java-Based Community-Driven Anonymous Idea Sharing and Evaluation Platform**.

---

## Technology Stack

- **React.js** (JavaScript ES6+)
- **Vite** (development server & production bundler)
- **Tailwind CSS** (utility-first styling)
- **Axios** (HTTP client for communicating with the Spring Boot REST backend)
- **React Router DOM** (client-side routing)
- **Recharts** (data visualization for upcoming dashboard phases)

---

## Environment

- **GitHub Codespaces (Recommended):** Node.js 22 LTS and npm are pre-installed automatically (see [`../docs/codespaces-setup.md`](../docs/codespaces-setup.md)).
- **Local Machine (Optional):** Node.js 18+ and npm (used strictly for frontend tooling).

---

## Folder Structure

```text
frontend/
├── public/          # Static public assets
├── src/
│   ├── assets/      # Images, icons, and static media
│   ├── components/  # Reusable UI components
│   ├── context/     # React Context providers
│   ├── hooks/       # Custom React hooks
│   ├── pages/       # Route-level pages
│   ├── services/    # Axios API client and backend service modules
│   ├── utils/       # Shared frontend utility helpers
│   ├── App.jsx      # Root router component
│   ├── main.jsx     # Application entry point
│   └── index.css    # Tailwind CSS entry stylesheet
├── index.html
├── package.json
├── vite.config.js
└── README.md
```

---

## Setup and Run Commands

Run all commands from the `frontend/` directory:

```bash
cd frontend
```

### Install Dependencies

```bash
npm install
```

### Start the Development Server

```bash
npm run dev
```

Vite binds to **`0.0.0.0:5173`** so it works seamlessly through GitHub Codespaces forwarded ports as well as `http://localhost:5173`.

### Build for Production

```bash
npm run build
```

### Preview Production Build

```bash
npm run preview
```

---

## Backend Communication (Codespaces & Local)

- `src/services/api.js` defaults `baseURL` to the relative path **`/api`** rather than a hardcoded `localhost` URL.
- `vite.config.js` proxies `/api/*` requests to `http://127.0.0.1:8080` (configurable via `VITE_BACKEND_PROXY_TARGET`).
- As a result, API calls work automatically through Codespaces forwarded browser URLs (`https://<codespace>-5173.app.github.dev/api/...`) as well as local development.
- Optionally set `VITE_API_BASE_URL` if you ever want Axios to call a separate backend URL directly.
