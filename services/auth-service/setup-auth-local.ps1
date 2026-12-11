$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$secretDir = Join-Path $root '.local-secrets'
New-Item -ItemType Directory -Path $secretDir -Force | Out-Null
$ignore = Join-Path $root '.gitignore'
if (!(Test-Path $ignore) -or !(Select-String -Path $ignore -Pattern '^/\.local-secrets/$' -Quiet)) {
    Add-Content -Path $ignore -Value "`n/.local-secrets/" -Encoding ASCII
}
function New-SecretHex {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-','').ToLowerInvariant()
}
function New-SecretBase64 {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    return [Convert]::ToBase64String($bytes)
}
$pgFile = Join-Path $secretDir 'postgres.env'
$authFile = Join-Path $secretDir 'auth.env'
$existing = @(docker ps -a --format '{{.Names}}')
if ($LASTEXITCODE -ne 0) { throw 'Docker is not available.' }
if (!(Test-Path $pgFile)) {
    if ($existing -contains 'apexbank-postgres') { throw 'Existing database container has no saved configuration. Do not reset it.' }
    @('POSTGRES_USER=postgres', "POSTGRES_PASSWORD=$(New-SecretHex)", 'POSTGRES_DB=auth_db') | Set-Content -Path $pgFile -Encoding ASCII
}
if (!(Test-Path $authFile)) {
    @('DB_URL=jdbc:postgresql://apexbank-postgres:5432/auth_db', 'DB_USERNAME=auth_user', "DB_PASSWORD=$(New-SecretHex)", "JWT_SECRET=$(New-SecretBase64)", 'EUREKA_URL=http://apexbank-discovery:8761/eureka/', 'DEMO_ADMIN_EMAIL=admin@example.test', "DEMO_ADMIN_PASSWORD=$(New-SecretHex)", 'JAVA_TOOL_OPTIONS=-Xms64m -Xmx192m') | Set-Content -Path $authFile -Encoding ASCII
}
$authPass = ((Get-Content $authFile | Where-Object { $_ -like 'DB_PASSWORD=*' }) -split '=',2)[1]
if ($authPass -notmatch '^[a-f0-9]{64}$') { throw 'Unexpected local database password format.' }
if ($existing -notcontains 'apexbank-postgres') {
    docker run -d --name apexbank-postgres --network apexbank-network --env-file $pgFile -v apexbank-postgres-data:/var/lib/postgresql/data postgres:16
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL could not start.' }
} else {
    docker start apexbank-postgres | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL could not restart.' }
}
$ready = $false
for ($i=0; $i -lt 60; $i++) {
    docker exec apexbank-postgres pg_isready -h 127.0.0.1 -U postgres -d auth_db | Out-Null
    if ($LASTEXITCODE -eq 0) { $ready = $true; break }
    Start-Sleep -Seconds 2
}
if (!$ready) { throw 'PostgreSQL did not become ready.' }
$roleExists = docker exec apexbank-postgres psql -U postgres -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname='auth_user'"
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect database roles.' }
if (($roleExists -join '').Trim() -ne '1') {
    "CREATE ROLE auth_user LOGIN PASSWORD '$authPass';" | docker exec -i apexbank-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1
    if ($LASTEXITCODE -ne 0) { throw 'Could not create auth database role.' }
}
@'
ALTER DATABASE auth_db OWNER TO auth_user;
REVOKE CONNECT ON DATABASE auth_db FROM PUBLIC;
GRANT CONNECT ON DATABASE auth_db TO auth_user;
'@ | docker exec -i apexbank-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1
if ($LASTEXITCODE -ne 0) { throw 'Could not configure auth database.' }
Write-Host 'PostgreSQL auth_db ready. Local secrets saved in .local-secrets (do not share).'
