# ApexBank frontend
React + Vite; responsive custom CSS. All account information comes from the existing Java APIs. No mocked balances or credentials. JWT is kept only in memory; reload/sign-out clears the session. JWT expiry is handled locally and HTTP 401 signs out. This does not revoke tokens server-side.

## Windows local development
From G:\ApexBank\frontend: `npm install`, `npm run dev`. Open http://127.0.0.1:5173. The Vite proxy forwards /api to the running gateway on 127.0.0.1:8080.

## Container deployment
Run `npm run build` and `docker build -t apexbank/frontend:1.0 .` from frontend. From G:\ApexBank: `docker compose -f compose.yaml -f frontend/compose.frontend.yaml up -d --no-deps frontend`. Open http://localhost:3000. Continue using both compose files for frontend operations. The base backend compose file remains unchanged.

## Demo workflow
Use existing customer credentials. Read balances/history first; use real demo recipient UUID from the second customer. Transfers and loan applications modify local data. For register, create a profile and have an administrator provision a simulated account. Admin credentials are already in your local secret env file; never paste them into the source. Admin view lists users, profiles, loans and notifications; no unsupported edit/approval APIs are invented.

## Limitations
Educational prototype only. No real funds, loan disbursement, repayment collection, password reset or read/unread notification API. Transfer retry key is retained only while the mounted transfer page is open; check transaction history after ambiguous errors before navigating or retrying with a new key. Loan requests have no idempotency key; check history before retrying. No production TLS or real identity verification. Frontend uses custom CSS rather than Tailwind to reduce dependencies. Run dependency audit and security scanning before deployment.
