#!/usr/bin/env python3
"""Prepare root-only runtime env files on EC2. Never prints secret values."""
import base64
import json
import os
import re
import subprocess
import tempfile
from pathlib import Path

REGION = "ap-southeast-2"
ACCOUNT = "585259126329"
HOST = "apexbank-postgres.cn2yaiw0wy20.ap-southeast-2.rds.amazonaws.com"
ROOT = Path(__file__).resolve().parent.parent
SERVICES = ("auth", "customer", "loan", "payment", "notification")

def aws(*args):
    return subprocess.check_output(
        ["aws", *args, "--region", REGION, "--no-cli-pager"],
        text=True
    ).strip()

def secret(name):
    return json.loads(aws("secretsmanager", "get-secret-value",
                          "--secret-id", "apexbank/demo/" + name,
                          "--query", "SecretString", "--output", "text"))

def main():
    if os.geteuid() != 0:
        raise SystemExit("Run with sudo on the ApexBank EC2 host.")
    if aws("sts", "get-caller-identity", "--query", "Account", "--output", "text") != ACCOUNT:
        raise SystemExit("Wrong AWS project account.")
    if not (ROOT / "certs/global-bundle.pem").is_file():
        raise SystemExit("RDS certificate missing.")
    jwt = secret("jwt")["JWT_SECRET"]
    if len(base64.b64decode(jwt, validate=True)) < 32:
        raise SystemExit("JWT key too short.")
    configs = {}
    for service in SERVICES:
        data = secret(service)
        if data["username"] != service + "_user" or data["database"] != "apexbank_" + service:
            raise SystemExit("Unexpected database identity: " + service)
        if not re.fullmatch(r"[0-9a-f]{48}", data["password"]):
            raise SystemExit("Unexpected database password format: " + service)
        config = {
            "DB_URL": f"jdbc:postgresql://{HOST}:5432/{data['database']}?sslmode=verify-full&sslrootcert=/opt/apexbank/certs/global-bundle.pem",
            "DB_USERNAME": data["username"],
            "DB_PASSWORD": data["password"],
            "JWT_SECRET": jwt,
            "EUREKA_URL": "http://apexbank-discovery:8761/eureka/",
            "JAVA_TOOL_OPTIONS": "-Xms64m -Xmx384m",
            "SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE": "3",
            "SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE": "1",
        }
        if service == "auth":
            config.update(DEMO_ADMIN_EMAIL=data["admin_email"],
                          DEMO_ADMIN_PASSWORD=data["admin_password"])
        if service in ("loan", "payment", "notification"):
            config.update(AWS_REGION=REGION, SQS_ENDPOINT="", SQS_QUEUE="apexbank-events")
            config["SQS_ENABLED" if service == "notification" else "OUTBOX_ENABLED"] = "true"
        if any("\n" in v or "\r" in v or "\x00" in v for v in config.values()):
            raise SystemExit("Unexpected multiline environment value.")
        configs[service] = config

    # Retrieve and validate all secrets before writing any runtime files.
    os.umask(0o077)
    folder = ROOT / ".local-secrets"
    folder.mkdir(mode=0o700, exist_ok=True)
    folder.chmod(0o700)
    folder = folder / "aws"
    folder.mkdir(mode=0o700, exist_ok=True)
    folder.chmod(0o700)
    for service, config in configs.items():
        fd, path = tempfile.mkstemp(dir=folder, prefix=".env-")
        try:
            with os.fdopen(fd, "w") as f:
                f.writelines(f"{key}={value}\n" for key, value in config.items())
            os.replace(path, folder / (service + ".env"))
        finally:
            if os.path.exists(path):
                os.unlink(path)
        print(f"{service}: runtime environment prepared")
    print("SUCCESS: five runtime environment files prepared (0600).")

if __name__ == "__main__":
    main()
