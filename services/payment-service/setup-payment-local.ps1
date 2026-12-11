$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$secretDir = Join-Path $root '.local-secrets'
$authFile = Join-Path $secretDir 'auth.env'
$paymentFile = Join-Path $secretDir 'payment.env'
if (!(Test-Path $authFile)) { throw 'Auth setup is required first.' }
$jwt = ((Get-Content $authFile | Where-Object { $_ -like 'JWT_SECRET=*' }) -split '=',2)[1]
if ([string]::IsNullOrWhiteSpace($jwt)) { throw 'Missing shared demo JWT key.' }
docker exec apexbank-postgres pg_isready -U postgres -d postgres | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Start the existing PostgreSQL container first.' }
if (!(Test-Path $paymentFile)) {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $pass = [BitConverter]::ToString($bytes).Replace('-','').ToLowerInvariant()
    @('DB_URL=jdbc:postgresql://apexbank-postgres:5432/payment_db','DB_USERNAME=payment_user',"DB_PASSWORD=$pass","JWT_SECRET=$jwt",'EUREKA_URL=http://apexbank-discovery:8761/eureka/','JAVA_TOOL_OPTIONS=-Xms64m -Xmx192m') | Set-Content -Path $paymentFile -Encoding ASCII
}
$pass = ((Get-Content $paymentFile | Where-Object { $_ -like 'DB_PASSWORD=*' }) -split '=',2)[1]
if ($pass -notmatch '^[a-f0-9]{64}$') { throw 'Unexpected password format.' }
$role = docker exec apexbank-postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname='payment_user'"
if ($LASTEXITCODE -ne 0) { throw 'Role check failed.' }
if (($role -join '').Trim() -ne '1') {
  "CREATE ROLE payment_user LOGIN PASSWORD '$pass';" | docker exec -i apexbank-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1
  if ($LASTEXITCODE -ne 0) { throw 'Role creation failed.' }
}
$db = docker exec apexbank-postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='payment_db'"
if ($LASTEXITCODE -ne 0) { throw 'Database check failed.' }
if (($db -join '').Trim() -ne '1') {
  docker exec apexbank-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c 'CREATE DATABASE payment_db OWNER payment_user;'
  if ($LASTEXITCODE -ne 0) { throw 'Database creation failed.' }
}
@'
REVOKE CONNECT ON DATABASE payment_db FROM PUBLIC;
GRANT CONNECT ON DATABASE payment_db TO payment_user;
'@ | docker exec -i apexbank-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1
if ($LASTEXITCODE -ne 0) { throw 'Database permissions failed.' }
Write-Host 'payment_db ready. Local secrets saved; do not share.'
