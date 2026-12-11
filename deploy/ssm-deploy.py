#!/usr/bin/env python3
"""Deliver only tracked deployment configuration via SSM, then wait for success."""
import base64
import json
import os
import re
import shlex
import subprocess
import time
from pathlib import Path

REGION = 'ap-southeast-2'
ACCOUNT = '585259126329'
INSTANCE = 'i-0a8401dde4e1ccc11'
ROOT = Path(__file__).resolve().parent.parent
TAG = os.environ['RELEASE_TAG']
if not re.fullmatch(r'[0-9a-f]{40}-[0-9]+-[0-9]+', TAG):
    raise SystemExit('Invalid release tag')


def aws(*args):
    return subprocess.run(['aws', *args, '--region', REGION, '--no-cli-pager'],
                          text=True, capture_output=True, timeout=60)


def checked(*args):
    result = aws(*args)
    if result.returncode:
        # Do not dump API responses or command payloads into public logs.
        raise SystemExit(f'AWS command failed: {args[0]} {args[1]} (exit {result.returncode})')
    return result.stdout.strip()


if checked('sts', 'get-caller-identity', '--query', 'Account', '--output', 'text') != ACCOUNT:
    raise SystemExit('Wrong AWS account')

commands = ['set -euo pipefail', 'umask 077',
            'install -d -m 0755 -o root -g root /opt/apexbank /opt/apexbank/deploy',
            'exec 9>/opt/apexbank/.deploy.lock', 'flock -w 60 9',
            'test -s /opt/apexbank/certs/global-bundle.pem', 'cd /opt/apexbank']
for name in ('compose.aws.yaml', 'deploy/prepare-env.py', 'deploy/deploy.sh'):
    data = (ROOT / name).read_bytes().replace(b'\r\n', b'\n')
    encoded = base64.b64encode(data).decode('ascii')
    # These files contain configuration/code only, not runtime credentials.
    commands += [f'printf %s {shlex.quote(encoded)} | base64 -d > {name}.incoming',
                 f'chmod 600 {name}.incoming', f'mv -f {name}.incoming {name}']
commands.append('bash deploy/deploy.sh ' + shlex.quote(TAG))
payload = {'DocumentName': 'AWS-RunShellScript', 'InstanceIds': [INSTANCE],
           'Comment': 'ApexBank scanned image deployment', 'TimeoutSeconds': 120,
           'Parameters': {'commands': ['bash -c ' + shlex.quote('\n'.join(commands))],
                          'executionTimeout': ['720']}}
command_id = checked('ssm', 'send-command', '--cli-input-json', json.dumps(payload),
                     '--query', 'Command.CommandId', '--output', 'text')
print('SSM command ID:', command_id, flush=True)
deadline = time.monotonic() + 880
while time.monotonic() < deadline:
    result = aws('ssm', 'get-command-invocation', '--command-id', command_id,
                 '--instance-id', INSTANCE, '--query', 'Status', '--output', 'text')
    if result.returncode:
        if 'InvocationDoesNotExist' in result.stderr:
            time.sleep(5)
            continue
        raise SystemExit('SSM status check failed; inspect command ID in AWS console')
    status = result.stdout.strip()
    print('SSM deployment:', status, flush=True)
    if status == 'Success':
        print('SUCCESS: EC2 deployment and cloud smoke checks passed.')
        break
    if status not in ('Pending', 'InProgress', 'Delayed', 'Cancelling'):
        raise SystemExit('Deployment did not succeed; inspect command output privately in AWS console')
    time.sleep(10)
else:
    raise SystemExit('Deployment polling timed out; inspect SSM command before retrying')
