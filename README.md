

## CI/CD and deployment

Everything for the pipeline lives in the repo; nothing is clicked by hand except the first AWS setup.

```
push to main
   |
   +- CI (ci.yml)                      build + unit tests on JDK 17, jar artifact
   |    +- integration job             ReservationApiTest against MySQL 8.4 (Testcontainers)
   |
   +- Publish image (docker-publish.yml)   runs only after CI succeeds
        +- ghcr.io/nakeabbas/hotel-management:sha-<commit>, :main, :latest
             |
             +- Deploy (deploy.yml, manual + approval)   same image, now tagged in ECR
                  +- EC2: docker compose   OR   k3s: kubectl set image
                       +- health check /actuator/health
```

### Workflows

| Workflow | Trigger | What it does |
|---|---|---|
| `.github/workflows/ci.yml` | push / PR to `main` | `./mvnw verify` (unit tests), packages the jar, uploads it; a second job runs `ReservationApiTest` on a MySQL container |
| `.github/workflows/docker-publish.yml` | after CI succeeds on `main`, or a `v*` tag | builds the `Dockerfile` with layer cache, pushes to GHCR |
| `.github/workflows/deploy.yml` | manual, `production` environment approval | AWS OIDC login, copies the tested image to ECR, `kubectl set image` or `docker compose pull && up`, health check |
| `.github/dependabot.yml` | weekly | PRs for Maven, GitHub Actions and Docker base-image updates |

### Deployment files

- `Dockerfile` - two stages: Maven builds the jar, the runtime image is a JRE-alpine running as a
  non-root user with a `HEALTHCHECK`. `.dockerignore` keeps `target/` and `.git/` out of the build context.
- `deploy/ec2/` - `docker-compose.yml` (app + MySQL + Caddy for automatic HTTPS), `.env.example`,
  `Caddyfile`, `user-data.sh` (installs Docker, the compose plugin, 2 GB swap and unattended updates on first boot).
- `deploy/helm/hotel-management/` - Deployment (startup/liveness/readiness probes, rolling update,
  read-only root filesystem), Service, ConfigMap, Ingress, optional HPA. Secrets are referenced by name only.

### First-time AWS setup (once)

1. **EC2** - Ubuntu 22.04 or Amazon Linux 2023, `t3.small` (2 vCPU / 2 GB), security group inbound
   22 (your IP), 80, 443. Paste `deploy/ec2/user-data.sh` into "Advanced details > User data".
2. **ECR** - `aws ecr create-repository --repository-name hotel-management`.
3. **OIDC role** - an IAM role trusting `token.actions.githubusercontent.com` for your repo, with
   `ecr:*` on that repository. Put its ARN in the repo secret `AWS_DEPLOY_ROLE_ARN`.
4. **Repo variables / secrets** (Settings > Secrets and variables > Actions): variables `AWS_REGION`
   and `DEPLOY_TARGET` (`ec2` or `k8s`); secrets `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`,
   `PUBLIC_HEALTH_URL`; environment `production` with required reviewers.
5. **On the server** - copy `deploy/ec2/` to `/opt/hotel`, `cp .env.example .env`, fill in the values.

### Run the image locally

```bash
docker build -t hotel-management:local .
docker run --rm -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=dev \
  -e DB_URL='jdbc:mysql://host.docker.internal:3306/hotel_management?allowPublicKeyRetrieval=true&useSSL=false' \
  -e DB_USERNAME=root -e DB_PASSWORD=secret \
  -e JWT_SECRET="$(openssl rand -base64 48)" \
  hotel-management:local
```
