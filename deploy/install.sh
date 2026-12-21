#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
apt-get update
apt-get install -y docker.io docker-compose-v2 curl openssl
systemctl enable --now docker
install -d -m 700 /opt/picktori
install -m 600 compose.yaml update.sh /opt/picktori/
cd /opt/picktori
if [[ ! -e .env ]]; then
  (umask 077
   printf 'DB_PASSWORD=%s\nROOT_PASSWORD=%s\nKAKAO_KEY=\nAPI_IMAGE=picktori-local:current\n' "$(openssl rand -hex 24)" "$(openssl rand -hex 24)" > .env)
fi
cat >/etc/systemd/system/picktori.service <<'UNIT'
[Unit]
Description=Update Picktori API
After=docker.service network-online.target
Requires=docker.service
[Service]
Type=oneshot
ExecStart=/bin/bash /opt/picktori/update.sh
TimeoutStartSec=10min
UNIT
cat >/etc/systemd/system/picktori.timer <<'UNIT'
[Unit]
Description=Check for Picktori releases
[Timer]
OnBootSec=1min
OnUnitInactiveSec=60s
AccuracySec=5s
[Install]
WantedBy=timers.target
UNIT
systemctl daemon-reload
systemctl enable --now picktori.timer
systemctl start picktori.service
