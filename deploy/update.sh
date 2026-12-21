#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
image=ghcr.io/likelion-smwu-finalproject/picktori-server:main
export API_IMAGE=picktori-local:current
docker pull -q "$image"
next=$(docker image inspect -f '{{.Id}}' "$image")
old=$(docker image inspect -f '{{.Id}}' "$API_IMAGE" 2>/dev/null || true)
if [[ "$next" == "$old" ]] && docker compose ps --status running --services | grep -qx api; then
  exit 0
fi
if [[ -f rejected ]] && [[ $(cat rejected) == "$next" ]]; then exit 1; fi
docker tag "$next" "$API_IMAGE"
if docker compose up -d --wait --wait-timeout 180; then
  for attempt in {1..45}; do
    if curl -s --max-time 3 http://127.0.0.1:8080/api/rooms/invitations/TEST00 | grep -Eq '"code"[[:space:]]*:[[:space:]]*"ROOM_NOT_FOUND"|"roomId"'; then
      echo "Deployed $next"
      exit 0
    fi
    sleep 2
  done
fi
echo "Deployment failed for $next" >&2
if [[ -n "$old" && "$old" != "$next" ]]; then
  docker tag "$old" "$API_IMAGE"
  docker compose up -d --no-deps --force-recreate api
  echo "$next" > rejected
else
  docker compose stop api
fi
exit 1
