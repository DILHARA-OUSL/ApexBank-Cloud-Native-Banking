$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$path = Join-Path $root '.github\workflows\ci.yml'
$raw = [IO.File]::ReadAllText($path).Replace("`r`n", "`n")
if ($raw -match '(?m)^  deploy_aws:') { throw 'CD job already exists; no changes made.' }
$anchor = '  container_security:'
if ([regex]::Matches($raw, '(?m)^  container_security:[ \t]*$').Count -ne 1) { throw 'Expected one container_security job.' }
$start = $raw.IndexOf($anchor)
$head = $raw.Substring(0,$start)
$tail = $raw.Substring($start).TrimEnd()
if ([regex]::Matches($tail, '(?m)^  [A-Za-z0-9_-]+:[ \t]*$').Count -ne 1) { throw 'container_security must be the last job; no changes made.' }
if ($tail -match '(?m)^    permissions:' -or $raw -match '(?m)^concurrency:') { throw 'Existing permissions/concurrency need manual review.' }
if ([regex]::Matches($tail,'(?m)^      - name: Build Docker image[ \t]*$').Count -ne 1) { throw 'Expected one Docker build step; no changes made.' }
if (!$tail.Contains('image-ref: apexbank/${{ matrix.name }}:${{ github.sha }}') -or !$tail.Contains('apexbank/${{ matrix.name }}:${{ github.sha }}') -or $tail -notmatch 'exit-code:\s*[''" ]?1' -or $tail -match 'continue-on-error:\s*true') { throw 'Scan settings differ from expected; no changes made.' }
if ($tail.IndexOf('image-ref:') -lt $tail.IndexOf('- name: Build Docker image')) { throw 'Scan must follow build.' }
$tail = $tail.Replace($anchor, "$anchor`n    permissions:`n      contents: read`n      id-token: write")
$append = @'

      - name: Authenticate to AWS with OIDC
        if: success() && github.ref == 'refs/heads/main' && github.event_name != 'pull_request'
        uses: aws-actions/configure-aws-credentials@v6.3.2
        with:
          role-to-assume: arn:aws:iam::585259126329:role/apexbank-github-deploy-role
          aws-region: ap-southeast-2
          allowed-account-ids: '585259126329'
          role-session-name: ApexBankPublish-${{ github.run_id }}

      - name: Publish scanned image to ECR
        if: success() && github.ref == 'refs/heads/main' && github.event_name != 'pull_request'
        env:
          REGISTRY: 585259126329.dkr.ecr.ap-southeast-2.amazonaws.com
          RELEASE_TAG: ${{ github.sha }}-${{ github.run_id }}-${{ github.run_attempt }}
          LOCAL_IMAGE: apexbank/${{ matrix.name }}:${{ github.sha }}
          REPOSITORY: apexbank/${{ matrix.name }}
        run: |
          set -euo pipefail
          aws ecr get-login-password --region ap-southeast-2 | docker login --username AWS --password-stdin "$REGISTRY"
          trap 'docker logout "$REGISTRY" >/dev/null 2>&1 || true' EXIT
          docker tag "$LOCAL_IMAGE" "$REGISTRY/$REPOSITORY:$RELEASE_TAG"
          docker push "$REGISTRY/$REPOSITORY:$RELEASE_TAG"
          aws ecr describe-images --repository-name "$REPOSITORY" --image-ids imageTag="$RELEASE_TAG" --query 'imageDetails[0].imageDigest' --output text

  deploy_aws:
    name: Deploy scanned ApexBank release to EC2
    needs: [container_security]
    if: success() && github.ref == 'refs/heads/main' && github.event_name != 'pull_request'
    runs-on: ubuntu-latest
    timeout-minutes: 20
    permissions:
      contents: read
      id-token: write
    env:
      RELEASE_TAG: ${{ github.sha }}-${{ github.run_id }}-${{ github.run_attempt }}
    steps:
      - name: Checkout deployment configuration
        uses: actions/checkout@v5
        with:
          persist-credentials: false

      - name: Authenticate to AWS with OIDC
        uses: aws-actions/configure-aws-credentials@v6.3.2
        with:
          role-to-assume: arn:aws:iam::585259126329:role/apexbank-github-deploy-role
          aws-region: ap-southeast-2
          allowed-account-ids: '585259126329'
          role-session-name: ApexBankDeploy-${{ github.run_id }}

      - name: Verify all eight immutable release tags
        run: |
          set -euo pipefail
          for service in discovery-server api-gateway auth-service customer-service loan-service payment-service notification-service frontend; do
            digest=$(aws ecr describe-images --repository-name "apexbank/$service" --image-ids imageTag="$RELEASE_TAG" --query 'imageDetails[0].imageDigest' --output text)
            [[ "$digest" == sha256:* ]]
            echo "$service: $digest"
          done

      - name: Deploy via SSM and verify cloud smoke tests
        run: python3 deploy/ssm-deploy.py
'@
$append = $append.Replace("`r`n", "`n")
$marker = "permissions:`n  contents: read`n"
if (!$head.Contains($marker)) { throw 'Workflow permissions header differs; no changes made.' }
$concurrency = @'
concurrency:
  group: apexbank-ci-${{ github.ref }}
  cancel-in-progress: false

'@
$head = $head.Replace($marker, $concurrency.Replace("`r`n","`n") + "`n" + $marker)
$backup = Join-Path $root '.local-secrets\ci-before-cd.yml'
[IO.Directory]::CreateDirectory((Split-Path -Parent $backup)) | Out-Null
if (Test-Path $backup) { throw 'CI backup already exists; no changes made.' }
[IO.File]::Copy($path, $backup)
[IO.File]::WriteAllText($path, ($head + $tail + "`n" + $append + "`n"), (New-Object System.Text.UTF8Encoding($false)))
Write-Host 'SUCCESS: CI extended with AWS publishing and deployment. Review git diff before commit.'
