#!/usr/bin/env bash
set -euo pipefail
ROLE=${1:-CUSTOMER}
SUB=${2:-22222222-2222-2222-2222-222222222222}
if [ -z "${JWT_SECRET:-}" ] && [ -f .env ]; then
  JWT_SECRET=$(grep '^JWT_SECRET=' .env | cut -d= -f2-)
fi
: "${JWT_SECRET:?set JWT_SECRET or create .env}"

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
NOW=$(date +%s); EXP=$((NOW + 3600))
HEADER=$(printf '{"alg":"HS256","typ":"JWT"}' | b64url)
PAYLOAD=$(printf '{"sub":"%s","roles":["%s"],"iat":%d,"exp":%d}' "$SUB" "$ROLE" "$NOW" "$EXP" | b64url)
SIG=$(printf '%s.%s' "$HEADER" "$PAYLOAD" | openssl dgst -sha256 -hmac "$JWT_SECRET" -binary | b64url)
echo "$HEADER.$PAYLOAD.$SIG"
