#!/usr/bin/env bash
# EC2 user data (Amazon Linux 2023). Runs once at first boot as root.
# Installs Docker, the compose plugin and Caddy-ready folders, then waits for the app files.
set -euo pipefail

dnf update -y
dnf install -y docker git
systemctl enable --now docker
usermod -aG docker ec2-user

# Docker Compose v2 as a CLI plugin
mkdir -p /usr/local/lib/docker/cli-plugins
curl -sSL "https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64" \
  -o /usr/local/lib/docker/cli-plugins/docker-compose
chmod +x /usr/local/lib/docker/cli-plugins/docker-compose

# 2 GB swap: a t3.small has 2 GB RAM and MySQL plus the JVM is tight without it.
fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab

mkdir -p /opt/hotel
chown ec2-user:ec2-user /opt/hotel

# Unattended security updates
dnf install -y dnf-automatic && sed -i 's/^apply_updates = no/apply_updates = yes/' /etc/dnf/automatic.conf
systemctl enable --now dnf-automatic.timer
