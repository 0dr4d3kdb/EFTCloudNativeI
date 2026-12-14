#!/bin/bash
set -euxo pipefail

# Amazon Linux 2023 user-data
dnf update -y || true
dnf install -y docker git jq
systemctl enable docker
systemctl start docker
usermod -aG docker ec2-user || true

# SSM Agent is usually present on AL2023; ensure running
systemctl enable amazon-ssm-agent || true
systemctl start amazon-ssm-agent || true

# Helpful marker
echo "puntoya bootstrap complete" > /var/log/puntoya-bootstrap.done
