# How we work

```bash
git checkout main && git pull
git checkout -b feature/event-seat-map
# ... code ...
mvn verify                       # must be green (needs Docker for Testcontainers)
git commit -m "event-service: add seat map endpoint"
git push -u origin feature/event-seat-map
# open a Pull Request -> one teammate reviews and approves -> merge
```

* Shared code goes ONLY to `common`: error format, event classes, security utilities. No domain logic.
* Changing an event class in `common` changes the contract for everybody: tag B (integration lead) on the PR.
* Never commit `.env` or any password / key.

## Local development

```bash
cp .env.example .env
docker compose up -d postgres kafka              # infrastructure only
export $(grep -v '^#' .env | xargs)               # JWT_SECRET, *_DB_PASSWORD ...
mvn -pl event-service -am spring-boot:run         # profile "dev" is the default
TOKEN=$(./scripts/dev-token.sh ORGANIZER)         # token without identity-service
curl -H "Authorization: Bearer $TOKEN" localhost:8083/api/v1/events
```
