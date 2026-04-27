# Token Usage Tracker

Full-stack token usage tracker with a Spring Boot API, SQLite persistence, and a Vite React frontend.

## Project layout

- `server/`: Spring Boot API, SQLite schema, seed data, Dockerfile, and Render blueprint.
- `client/`: Vite React app and Vercel configuration.

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 20+
- npm

## Environment variables

Backend:

| Variable | Required | Default | Notes |
| --- | --- | --- | --- |
| `PORT` | No | `3001` | HTTP port used by Spring Boot. Render also injects this value. |
| `CLIENT_ORIGIN` | Yes in production | `http://localhost:5173` | Exact frontend origin allowed by CORS, for example `https://your-app.vercel.app`. |
| `SQLITE_DB_PATH` | No | `server/data/database.db` | SQLite file path. On Render use `/var/data/database.db` so the database lives on the persistent disk. |

Frontend:

| Variable | Required | Default | Notes |
| --- | --- | --- | --- |
| `VITE_API_URL` | Yes in production | `/api` | API base URL. For local Vite proxying this can be omitted, or set to `http://localhost:3001/api`. For Vercel set it to the Render backend URL plus `/api`. |

## Local run

Start the backend:

```bash
cd server
PORT=3001 CLIENT_ORIGIN=http://localhost:5173 SQLITE_DB_PATH=server/data/database.db mvn spring-boot:run
```

Start the frontend in a second terminal:

```bash
cd client
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite dev server proxies `/api` to `http://localhost:3001`, so `VITE_API_URL` is optional for local development.

## Local verification

Build the backend:

```bash
cd server
mvn -DskipTests package
```

Build the frontend:

```bash
cd client
npm install
npm run build
```

Verify an API endpoint:

```bash
curl -i http://localhost:3001/api/vendors
```

## Render backend deployment

The backend is configured as a Docker web service in `server/render.yaml`.

1. Create a Render Blueprint from this repository.
2. Confirm the service root directory is `server`.
3. Add a persistent disk mounted at `/var/data`. The blueprint defines a 1 GB disk named `token-tracker-sqlite`.
4. Set environment variables:
   - `CLIENT_ORIGIN`: the deployed Vercel origin, for example `https://your-app.vercel.app`.
   - `SQLITE_DB_PATH`: `/var/data/database.db`.
5. Deploy the service.

The application creates the SQLite parent directory if needed, runs `schema.sql`, and seeds data only when the vendor table is empty. Keeping the database at `/var/data/database.db` preserves data across deploys and restarts.

Render verification:

```bash
curl -i https://your-render-service.onrender.com/api/vendors
```

## Vercel frontend deployment

The frontend is configured in `client/vercel.json`.

1. Import the repository into Vercel.
2. Set the project root directory to `client`.
3. Set `VITE_API_URL` to the Render API base URL, for example `https://your-render-service.onrender.com/api`.
4. Deploy.

The `vercel.json` rewrite sends all frontend routes to `index.html`, which supports client-side routing on refresh.

Vercel verification:

```bash
curl -I https://your-app.vercel.app
curl -I https://your-app.vercel.app/sql
```

Then open the app and confirm dashboard API calls succeed in the browser network panel.
