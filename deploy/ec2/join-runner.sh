#!/usr/bin/env bash
# Make this instance a permanent GitHub Actions runner, in one command.
#
#   TOKEN=<registration token> bash join-runner.sh
#
# The token comes from:
#   https://github.com/<owner>/<repo>/settings/actions/runners/new
# or:  gh api -X POST /repos/<owner>/<repo>/actions/runners/registration-token --jq .token
#
# What it does: starts the official actions-runner image as a container named github-runner
# with --restart unless-stopped, so the runner comes back after a reboot and does not depend
# on any terminal staying open. After it registers, the workflow
# .github/workflows/install-runner.yml runs on it and reports the setup.
set -euo pipefail

OWNER_REPO="${OWNER_REPO:-nakeabbas/hotel-management}"
RUNNER_NAME="${RUNNER_NAME:-ec2-hotel}"
LABELS="${LABELS:-self-hosted,ec2}"

if [ -z "${TOKEN:-}" ]; then
  echo "TOKEN is not set."
  echo "  TOKEN=<registration token> bash $0"
  exit 1
fi

command -v docker >/dev/null || { echo "Docker is not installed on this instance"; exit 1; }

# The runner needs the docker socket to restart the app; mounting the socket is enough,
# but the process must also be able to write to it, so run as the docker group's gid.
DOCKER_GID=$(stat -c '%g' /var/run/docker.sock)

docker rm -f github-runner >/dev/null 2>&1 || true

docker run -d --name github-runner --restart unless-stopped \
  --group-add "$DOCKER_GID" \
  -e REPO_URL="https://github.com/${OWNER_REPO}" \
  -e RUNNER_NAME="$RUNNER_NAME" \
  -e RUNNER_TOKEN="$TOKEN" \
  -e LABELS="$LABELS" \
  -e RUNNER_WORKDIR=/tmp/runner/work \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v /opt/hotel:/opt/hotel:ro \
  -v github-runner-work:/tmp/runner/work \
  myoung34/github-runner:latest

echo "runner container started; waiting for it to register"
for i in $(seq 1 30); do
  sleep 5
  if docker logs github-runner 2>&1 | grep -qiE "Listening for Jobs|Runner successfully added"; then
    echo "registered: $RUNNER_NAME (labels: $LABELS)"
    docker ps --filter name=github-runner --format 'table {{.Names}}\t{{.Status}}'
    echo
    echo "The runner is now a container with --restart unless-stopped: it survives reboots"
    echo "and does not need a terminal. Check it in the repository settings under Actions > Runners."
    exit 0
  fi
  echo "  attempt $i: still starting"
done

echo "the runner did not report 'Listening for Jobs'; last 40 log lines:"
docker logs --tail 40 github-runner
exit 1
