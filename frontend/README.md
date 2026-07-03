# Frontend

React + TypeScript + Vite frontend for the combinatorial test suite generator.

## Local Development

1. Install dependencies:

```bash
npm install
```

2. Start the development server:

```bash
npm run dev
```

The app expects the backend API at `http://localhost:8080` by default.

To change it, create a `.env.local` file in `frontend/`:

```bash
VITE_API_BASE_URL=http://localhost:8080
```
