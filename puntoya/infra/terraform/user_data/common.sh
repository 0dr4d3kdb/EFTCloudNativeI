#!/bin/bash
set -euxo pipefail

# Amazon Linux 2023 user-data
dnf update -y || true
dnf install -y docker git jq
systemctl enable docker
systemctl start docker
usermod -aG docker ec2-user || true

# Docker Compose v2 plugin (AL2023 no lo trae)
mkdir -p /usr/local/lib/docker/cli-plugins
curl -fsSL "https://github.com/docker/compose/releases/download/v2.29.7/docker-compose-linux-x86_64" \
  -o /usr/local/lib/docker/cli-plugins/docker-compose || true
chmod +x /usr/local/lib/docker/cli-plugins/docker-compose || true

# SSM Agent is usually present on AL2023; ensure running
systemctl enable amazon-ssm-agent || true
systemctl start amazon-ssm-agent || true

# Helpful marker
echo "puntoya bootstrap complete" > /var/log/puntoya-bootstrap.done
