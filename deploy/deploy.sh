#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ $EUID -ne 0 ]]; then
  echo "Run with sudo on the ApexBank EC2 host."
  exit 1
fi
export AWS_DEFAULT_REGION=ap-southeast-2 AWS_PAGER=""
export ECR_REGISTRY=585259126329.dkr.ecr.ap-southeast-2.amazonaws.com
export IMAGE_TAG="${1:?Usage: deploy.sh RELEASE_TAG}"
if [[ ! "$IMAGE_TAG" =~ ^[0-9a-f]{40}(-[0-9]+-[0-9]+)?$ ]]; then
  echo "Expected a Git SHA or SHA-run-id-attempt tag."
  exit 1
fi
python3 deploy/prepare-env.py
docker compose -f compose.aws.yaml config --quiet
trap 'docker logout "$ECR_REGISTRY" >/dev/null 2>&1 || true' EXIT
aws ecr get-login-password | docker login --username AWS --password-stdin "$ECR_REGISTRY"
docker compose -f compose.aws.yaml pull
docker compose -f compose.aws.yaml up -d --no-build
docker compose -f compose.aws.yaml ps
echo "Containers started. Verify application readiness and business operations separately."
python3 - <<'PY'
import json, time, urllib.request, urllib.error

expected = {'API-GATEWAY', 'AUTH-SERVICE', 'CUSTOMER-SERVICE',
            'LOAN-SERVICE', 'PAYMENT-SERVICE', 'NOTIFICATION-SERVICE'}
paths = ('/api/auth/me', '/api/customers/me', '/api/payments/me/account',
         '/api/loans/me', '/api/notifications/me')

def get(url, accept=None):
    request = urllib.request.Request(url, headers={'Accept': accept} if accept else {})
    try:
        with urllib.request.urlopen(request, timeout=5) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as e:
        return e.code, b''

deadline = time.monotonic() + 300
while time.monotonic() < deadline:
    try:
        for port in (8761, 8080):
            status, body = get(f'http://127.0.0.1:{port}/actuator/health')
            if status != 200 or json.loads(body).get('status') != 'UP':
                raise ValueError('Health not ready')
        status, body = get('http://127.0.0.1:8761/eureka/apps', 'application/json')
        if status != 200:
            raise ValueError('Registry not ready')
        apps = json.loads(body)['applications']['application']
        if isinstance(apps, dict):
            apps = [apps]
        up = set()
        for app in apps:
            instances = app.get('instance', [])
            if isinstance(instances, dict):
                instances = [instances]
            if any(i.get('status') == 'UP' for i in instances):
                up.add(app['name'])
        if not expected.issubset(up):
            raise ValueError('Service registration pending')
        status, body = get('http://127.0.0.1:3000/')
        if status != 200 or b'apexbank' not in body.lower():
            raise ValueError('Frontend not ready')
        if any(get('http://127.0.0.1:3000' + path)[0] != 401 for path in paths):
            raise ValueError('Protected API smoke check pending')
        print('PASS: Eureka and Gateway health, six registered applications, frontend, five unauthenticated API checks.')
        break
    except (OSError, ValueError, KeyError, TypeError):
        time.sleep(8)
else:
    raise SystemExit('Cloud smoke tests timed out; inspect EC2 service health privately.')
PY
echo "SUCCESS: Cloud deployment and smoke checks completed for $IMAGE_TAG"
