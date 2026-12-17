# Hotel Management API

Spring Boot 3 (Java 17) + MySQL. Runs in Docker on one EC2 instance, dev profile only.

## How deployment works

Every push to `main` runs `.github/workflows/deploy-dev.yml`:

1. Builds the Docker image (the `Dockerfile` compiles the jar itself).
2. Pushes it to GitHub Container Registry: `ghcr.io/<owner>/hotel-management:latest`.
3. SSHes into EC2 and:
   - starts MySQL in a container (`hotel-mysql`) if it isn't running; data is kept in the `hotel-mysql-data` volume
   - stops and removes the old app container (`hotel-app`)
   - runs the new image on port 8080
   - waits for `/actuator/health` to say `UP`

## GitHub secrets (Settings > Secrets and variables > Actions)

| Secret | Value |
|---|---|
| `EC2_HOST` | EC2 public IP or DNS |
| `EC2_USER` | `ubuntu` (Ubuntu) or `ec2-user` (Amazon Linux) |
| `EC2_SSH_KEY` | full contents of your `.pem` key file |
| `DB_PASSWORD` | any password; used for MySQL root |

## EC2 setup (once)

```bash
# Ubuntu
sudo apt update && sudo apt install -y docker.io curl
# Amazon Linux
# sudo yum install -y docker

sudo systemctl enable --now docker
sudo usermod -aG docker $USER   # log out and back in afterwards
```

Security group inbound rules: **22** (SSH) and **8080** (the app).

## Useful commands on EC2

```bash
docker ps                      # what is running
docker logs -f hotel-app       # app logs
docker restart hotel-app       # restart the app
```

## Run locally

```bash
docker build -t hotel-management .
docker run --rm -p 8080:8080 \
  -e DB_URL='jdbc:mysql://host.docker.internal:3306/hotel_management?useSSL=false&allowPublicKeyRetrieval=true' \
  -e DB_USERNAME=root -e DB_PASSWORD=root \
  hotel-management
```

Swagger UI: `http://<host>:8080/swagger-ui.html`
Dev login: `admin@hotel.local` / `Admin@12345`
