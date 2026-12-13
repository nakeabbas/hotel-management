#!/usr/bin/env bash
# Registers this EC2 instance as a self-hosted GitHub Actions runner, so the deploy job
# runs on the machine itself: no SSH from GitHub, no private key in a secret.
#
# Run once on the instance, as the user that will own the runner (ubuntu, no sudo here —
# the script asks for sudo only for the service install):
#
#   TOKEN=<token from the "New self-hosted runner" page> bash register-runner.sh
#
# Get the token at:
#   https://github.com/<owner>/<repo>/settings/actions/runners/new
#
# After this, .github/workflows/image-to-ec2.yml deploys on every push to main.
set -euo pipefail

OWNER_REPO="${OWNER_REPO:-nakeabbas/hotel-management}"
RUNNER_NAME="${RUNNER_NAME:-ec2-hotel}"
LABELS="${LABELS:-self-hosted,ec2}"
RUNNER_VERSION="${RUNNER_VERSION:-2.321.0}"

if [ -z "${TOKEN:-}" ]; then
  echo "TOKEN is not set."
  echo "Open https://github.com/${OWNER_REPO}/settings/actions/runners/new, copy the token"
  echo "from the ./config.sh line, then run:"
  echo "  TOKEN=<that token> bash $0"
  exit 1
fi

command -v docker >/dev/null || { echo "Docker is not installed on this instance"; exit 1; }
if ! id -nG | grep -qw docker; then
  echo "Adding $(whoami) to the docker group (the runner needs it to restart the app)"
  sudo usermod -aG docker "$(whoami)"
  echo "Group added. Log out and back in (or run 'newgrp docker'), then run this script again."
  exit 0
fi

mkdir -p "$HOME/actions-runner"
cd "$HOME/actions-runner"

if [ ! -x ./config.sh ]; then
  echo "Downloading the runner $RUNNER_VERSION"
  curl -fLo runner.tar.gz \
    "https://github.com/actions/runner/releases/download/v${RUNNER_VERSION}/actions-runner-linux-x64-${RUNNER_VERSION}.tar.gz"
  tar xzf runner.tar.gz
  rm -f runner.tar.gz
fi

if [ -f .runner ]; then
  echo "This directory is already configured as a runner. Reinstalling the service only."
else
  ./config.sh --url "https://github.com/${OWNER_REPO}" --token "$TOKEN" \
    --name "$RUNNER_NAME" --labels "$LABELS" --unattended --replace
fi

sudo ./svc.sh install "$(whoami)"
sudo ./svc.sh start
sudo ./svc.sh status || true

echo
echo "Runner '${RUNNER_NAME}' is installed and started as a service."
echo "Check it at https://github.com/${OWNER_REPO}/settings/actions/runners"
echo "The deploy job uses labels: ${LABELS}"
