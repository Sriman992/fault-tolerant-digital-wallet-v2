# Docker Hub and AWS EC2 deployment

This deployment runs the six backend services and one PostgreSQL server with
Docker Compose. The API Gateway is the only service bound to a public host
port. PostgreSQL and all application service ports remain on the private
`microservices-network` bridge. Eureka can be exposed on loopback only with
the optional Compose override described below.

The Compose file uses Docker Hub images under `sriman992`. No Docker Hub
login, image publication, AWS resource creation, or deployment was performed
as part of preparing these files.

## 1. Build the six service JARs and images

Run these commands from the repository root. Java 17 and Maven are required.
Each Spring Boot service has its own Maven project:

```bash
mvn -f api-gateway/pom.xml clean package
mvn -f auth-service/pom.xml clean package
mvn -f wallet-service/pom.xml clean package
mvn -f transaction-service/pom.xml clean package
mvn -f ledger-service/pom.xml clean package
mvn -f eureka-server/pom.xml clean package
```

Build and tag the runtime images (each Dockerfile copies only its packaged
JAR; it does not add Maven files or credentials to the runtime image):

```bash
docker build -t wallet-api-gateway:v1 -f api-gateway/Dockerfile api-gateway
docker build -t wallet-auth-service:v1 -f auth-service/Dockerfile auth-service
docker build -t wallet-wallet-service:v1 -f wallet-service/Dockerfile wallet-service
docker build -t wallet-transaction-service:v1 -f transaction-service/Dockerfile transaction-service
docker build -t wallet-ledger-service:v1 -f ledger-service/Dockerfile ledger-service
docker build -t wallet-eureka-server:v1 -f eureka-server/Dockerfile eureka-server
```

Tag the six local images for Docker Hub:

```bash
docker tag wallet-api-gateway:v1 sriman992/wallet-api-gateway:v1
docker tag wallet-auth-service:v1 sriman992/wallet-auth-service:v1
docker tag wallet-wallet-service:v1 sriman992/wallet-wallet-service:v1
docker tag wallet-transaction-service:v1 sriman992/wallet-transaction-service:v1
docker tag wallet-ledger-service:v1 sriman992/wallet-ledger-service:v1
docker tag wallet-eureka-server:v1 sriman992/wallet-eureka-server:v1
```

## 2. Push and verify Docker Hub images

Only run these commands when you are ready to publish:

```bash
docker login --username sriman992
docker push sriman992/wallet-api-gateway:v1
docker push sriman992/wallet-auth-service:v1
docker push sriman992/wallet-wallet-service:v1
docker push sriman992/wallet-transaction-service:v1
docker push sriman992/wallet-ledger-service:v1
docker push sriman992/wallet-eureka-server:v1
```

For private Docker Hub repositories, configure the EC2 Docker client with
credentials that can pull them. Do not put Docker Hub credentials into
Compose, source control, or image layers.

## 3. Create an Ubuntu EC2 instance

1. Choose a supported Ubuntu Server LTS AMI and an instance size with enough
   memory for six JVMs plus PostgreSQL. Allocate sufficient persistent EBS
   storage for the PostgreSQL data volume and backups.
2. Create or select an EC2 key pair. Keep the private key secure and set its
   local permissions so SSH accepts it.
3. Configure the instance security group with:
   - Inbound TCP 22 from **your current public IP address `/32` only**.
   - Inbound TCP 8080 from the intended client CIDRs (or `0.0.0.0/0` only if
     this API is intentionally internet-facing).
   - No inbound rules for 5432, 8081-8084, or 8761.
4. Assign an IAM role only if the instance needs AWS API access. Avoid
   embedding AWS credentials in files.

AWS EC2 compute, EBS storage, data transfer, and a public IPv4 address may
incur charges. Review current AWS pricing before creating resources.

## 4. Connect and install Docker

From your workstation, replace the key and public DNS/IP values:

```bash
ssh -i /path/to/key.pem ubuntu@EC2_PUBLIC_DNS_OR_IP
```

On the instance, install Docker Engine and the Compose plugin from Docker's
Ubuntu package repository:

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo docker version
sudo docker compose version
```

Optionally add the `ubuntu` user to the Docker group and reconnect. Membership
in that group grants root-equivalent control of the host:

```bash
sudo usermod -aG docker "$USER"
exit
```

Reconnect over SSH before running `docker` without `sudo`.

## 5. Obtain deployment files and configure secrets

From the project repository root on the instance, make the deployment
directory available (clone your repository or securely transfer just the
`deployment` directory):

```bash
git clone https://github.com/YOUR_GITHUB_OWNER/fault-tolerant-digital-wallet.git
cd fault-tolerant-digital-wallet/deployment
cp .env.example .env
chmod 600 .env
```

Edit `.env`; do not commit it. Use a unique random password and two different
random secrets. For example, generate candidate values with:

```bash
openssl rand -hex 32
```

Set `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET`, and
`WALLET_INTERNAL_SERVICE_SECRET` to real values in `.env`. Use the same
`JWT_SECRET` for Auth and Wallet and the same internal-service secret for
Wallet and Transaction; do not reuse the database password. Leave
`DOCKERHUB_USERNAME=sriman992` unless the images are moved to another
namespace. Never copy real secrets into `.env.example`, source properties,
Compose files, or Dockerfiles.

Local development keeps localhost defaults. Compose supplies
`postgresdb` and `eureka-server` URLs plus the runtime secrets through the
container environment.

For local Eclipse runs, put the required environment variables in each
service's Run Configuration rather than restoring secrets to its properties
file. At minimum configure `DB_PASSWORD` for each database-backed service;
Auth and Wallet also need the same `JWT_SECRET`; Wallet and Transaction need
the same `WALLET_INTERNAL_SERVICE_SECRET`. Local defaults keep PostgreSQL at
`localhost:5432` and Eureka at `localhost:8761`.

## 6. Pull images and initialize the database

If the Docker Hub repositories are private, log in interactively on EC2:

```bash
sudo docker login --username sriman992
```

Pull all six application images:

```bash
sudo docker compose pull
```

Start PostgreSQL first. On its **first** initialization, the mounted
`init/00-init.sql` creates the four databases and entity tables; the script
uses `CREATE TABLE IF NOT EXISTS` and does not delete or alter an existing
`ledger_entries` table. The application containers use Hibernate `validate`,
not `create` or `update`, so a schema mismatch stops startup instead of
silently changing data:

```bash
sudo docker compose up -d postgresdb
sudo docker compose ps
```

The named `postgres_data` volume persists database files when containers are
recreated. PostgreSQL's initialization scripts run only when that volume is
empty. Editing the SQL later does not modify an initialized volume.

### Migrating existing local PostgreSQL data

Stop writes to the source services before taking backups. On a machine with
`pg_dump`, export each database in custom format:

```bash
pg_dump -Fc -h SOURCE_HOST -U SOURCE_USER auth_db > auth_db.dump
pg_dump -Fc -h SOURCE_HOST -U SOURCE_USER wallet_db > wallet_db.dump
pg_dump -Fc -h SOURCE_HOST -U SOURCE_USER transaction_db > transaction_db.dump
pg_dump -Fc -h SOURCE_HOST -U SOURCE_USER ledger_db > ledger_db.dump
```

Transfer the dump files securely to EC2. After starting `postgresdb` above,
restore into this **new deployment only**, before starting application
containers. `--clean --if-exists` replaces only objects in the target
database being restored; do not use it against a database containing data
you intend to retain:

```bash
sudo docker compose exec -T postgresdb pg_restore -U "$POSTGRES_USER" -d auth_db --clean --if-exists --no-owner --no-acl < auth_db.dump
sudo docker compose exec -T postgresdb pg_restore -U "$POSTGRES_USER" -d wallet_db --clean --if-exists --no-owner --no-acl < wallet_db.dump
sudo docker compose exec -T postgresdb pg_restore -U "$POSTGRES_USER" -d transaction_db --clean --if-exists --no-owner --no-acl < transaction_db.dump
sudo docker compose exec -T postgresdb pg_restore -U "$POSTGRES_USER" -d ledger_db --clean --if-exists --no-owner --no-acl < ledger_db.dump
```

These commands assume `POSTGRES_USER` is exported in the shell. To load it
for this session without printing it, run `set -a; . ./.env; set +a` first.
Keep the dump files encrypted at rest and remove workstation/EC2 copies only
after verifying the restored databases and retaining a separate backup.

The Ledger mapping in the application and the initialization DDL both model
`ledger_entries` and its unique `(transaction_id, wallet_id, entry_type)`
constraint. Validate the existing Ledger schema and take a backup before
migration; the repository does not include an authoritative historical
migration or dump.

## 7. Start the services

Once schemas are present and validated, start the complete deployment:

```bash
sudo docker compose up -d
sudo docker compose ps
```

Only Gateway port 8080 is published. To inspect the Eureka dashboard
temporarily, use the loopback-only override and an SSH tunnel:

```bash
sudo docker compose -f docker-compose.yml -f docker-compose.admin.yml up -d
```

On your workstation, in a separate terminal:

```bash
ssh -i /path/to/key.pem -L 8761:127.0.0.1:8761 ubuntu@EC2_PUBLIC_DNS_OR_IP
```

Open `http://localhost:8761`. Do not add a public security-group rule for
8761. Stop using the override when administration is complete:

```bash
sudo docker compose -f docker-compose.yml -f docker-compose.admin.yml down
sudo docker compose up -d
```

For local testing on a host where port 8080 is unavailable, set
`GATEWAY_BIND_ADDRESS=127.0.0.1` and `GATEWAY_HOST_PORT=18080` in `.env`, then
use `http://localhost:18080`. The container still listens on 8080. The
optional Eureka override remains loopback-only; set
`EUREKA_ADMIN_HOST_PORT` in `.env` if host port 8761 is unavailable.

## 8. Check health, logs, service discovery, and API routes

```bash
sudo docker compose ps
sudo docker compose logs --tail=200 postgresdb
sudo docker compose logs --tail=200 eureka-server auth-service wallet-service transaction-service ledger-service api-gateway
sudo docker compose exec postgresdb pg_isready -U "$POSTGRES_USER" -d postgres
```

The current applications do not define Docker health checks for every JVM
service. Confirm they registered in Eureka (through the temporary SSH tunnel,
if needed) and check their logs for datasource validation, registration, and
load-balancer errors. All service-to-service traffic should use Eureka IDs;
the containers themselves must resolve `postgresdb` and `eureka-server` on
the private bridge.

From EC2, test the Gateway routing layer (an unauthorized/validation response
can still confirm the request reached the application):

```bash
curl -i http://localhost:8080/auth/profile
curl -i http://localhost:8080/wallet
curl -i http://localhost:8080/transactions
curl -i http://localhost:8080/ledger/wallet/1
```

Use the application's existing API authentication and request contracts for
functional tests; these sample GET requests do not create data.

## 9. Update images

Build and publish a new version tag (for example `v2`) using the build/push
commands in section 1 and 2, then update each image tag in
`docker-compose.yml`. Back up PostgreSQL before a release that changes schema.

```bash
sudo docker compose pull
sudo docker compose up -d --remove-orphans
sudo docker compose ps
sudo docker compose logs --tail=200
```

The Compose file deliberately does not use mutable `latest` tags. For
rollback, restore the previous image tags and redeploy; database rollback
requires an independently verified backup/restore plan.

## 10. Back up PostgreSQL

Create one custom-format dump for each database. This writes files on the EC2
host and does not publish PostgreSQL's port:

```bash
sudo docker compose exec -T postgresdb pg_dump -U "$POSTGRES_USER" -Fc auth_db > auth_db-$(date +%F).dump
sudo docker compose exec -T postgresdb pg_dump -U "$POSTGRES_USER" -Fc wallet_db > wallet_db-$(date +%F).dump
sudo docker compose exec -T postgresdb pg_dump -U "$POSTGRES_USER" -Fc transaction_db > transaction_db-$(date +%F).dump
sudo docker compose exec -T postgresdb pg_dump -U "$POSTGRES_USER" -Fc ledger_db > ledger_db-$(date +%F).dump
```

Use encrypted off-instance storage, restrict access to backup files, and
regularly test restore procedures. The Docker volume is persistence, not a
backup.

## 11. Troubleshooting

- **Compose reports a missing/empty variable:** verify `.env` is in the
  `deployment` directory and the required values were replaced.
- **Image pull is denied:** check image names/tags, Docker Hub visibility,
  and whether EC2 is logged into the right Docker Hub account.
- **JVM restarts with a datasource error:** inspect `docker compose logs`;
  confirm the database container is healthy, credentials match, and each
  service uses its intended database.
- **Hibernate validation reports a missing or mismatched column:** stop app
  rollout and compare the schema with its entity and verified source dump.
  Do not switch production to `ddl-auto=create` or `update` to suppress the
  error.
- **Gateway returns 503/service unavailable:** check Eureka client
  registration, application names, `EUREKA_SERVER_URL`, and whether
  PostgreSQL/schema validation prevented services from starting.
- **Transaction calls fail:** check Wallet and Ledger registrations; confirm
  both service IDs and the shared `WALLET_INTERNAL_SERVICE_SECRET` are
  identical between Wallet and Transaction.
- **Public API is unreachable:** verify EC2 security-group TCP 8080, host
  firewall, `docker compose ps`, and Gateway logs. Do not open database or
  internal-service ports as a workaround.
- **Disk fills up:** inspect EBS capacity, container logs, backups, and
  PostgreSQL volume size before removing data. Do not delete `postgres_data`
  to recover space.
- **Need more diagnostics:** `sudo docker compose logs -f SERVICE_NAME` and
  `sudo docker compose config` are useful; treat their output as sensitive
  because resolved environment variables can appear in configuration output.
