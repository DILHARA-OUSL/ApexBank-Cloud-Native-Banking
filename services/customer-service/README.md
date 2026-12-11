# ApexBank Customer Service
Java 17 / Spring Boot 4.0.10 / Spring Cloud 2025.1.5. Uses the existing auth-service HS256 demo key, issuer apexbank-auth and audience apexbank-api. The JWT subject (auth user UUID) is the profile ID. The client cannot specify the owner. Account balances and account creation belong to the future payment service. Income is self-reported demo data, not verified underwriting information.

Extract to `G:\ApexBank\services\customer-service`. Copy the Maven wrapper (`.mvn`, `mvnw`, `mvnw.cmd`) from the working auth project. Run setup-customer-local.ps1 with the existing PostgreSQL and Eureka containers running. Build with `mvnw.cmd clean package`, then build the Docker image and run on apexbank-network using customer.env from the root .local-secrets directory. Never commit secrets.

API through http://localhost:8080:
- POST /api/customers : create own profile (CUSTOMER)
- GET /api/customers/me : read own profile
- PUT /api/customers/me : update own profile (CUSTOMER)
- GET /api/customers/{userId} : own profile or ADMIN
- GET /api/customers/admin/list : ADMIN only

Example request: {"fullName":"Demo Customer","phone":"0770000000","address":"Demo address","monthlyIncome":85000.00}

Prototype only: shared symmetric key allows holders to sign tokens. Switch to asymmetric signing for production. Source reviewed but not compiled in generation environment; validate locally.
