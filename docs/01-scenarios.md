# One event, two deliveries

A producer sends one event to Artemis. The consumer writes to PostgreSQL and exits before its JMS listener completes. The database write survives; Artemis can deliver the outstanding message again. Two `POST /events` requests would **not** reproduce this: the producer assigns a fresh `messageId` on every request.

| Consumer | After first commit: effects / markers | After one healthy redelivery: effects / markers |
|---|---:|---:|
| Naive | 1 / 0 | 2 / 0 |
| Idempotent | 1 / 1 | 1 / 1 |

These are **expected counts for the returned ID**, not measured results. Maven verified the JSON conversion tests for both broker profiles and packaged the apps. Docker was unavailable; neither Compose run nor its row counts were observed.

## Reproduce with Artemis

Use Bash, curl, jq and Docker Compose v2 from the repository root. Reserve the lab's ports and container names. Use a fresh, disposable project; do not run other consumers. Run the block once with `kind=naive`, then again with `kind=idempotent` after cleanup. Each trial has its own broker and database. IDs differ between trials but stay the same across deliveries within a trial.

```bash
kind=naive  # change to idempotent for the second trial
svc=consumer-$kind-1
dc() { docker compose -p "redelivery-$kind" -f infra/compose/docker-compose.base.yml -f infra/compose/docker-compose.artemis.yml --profile "$kind" "$@"; }
dc build producer-api "$svc"
dc up -d postgres artemis producer-api
# Wait for the producer to start before sending the only POST.
until curl -fsS http://localhost:8080/actuator/info >/dev/null; do sleep 1; done
id=$(curl -fsS -H 'Content-Type: application/json' -d '{"customerId":"CUST-1","amount":19.90}' http://localhost:8080/events | jq -er .messageId)
printf 'Tracking %s\n' "$id"
counts() { dc exec -T postgres psql -U lab -d lab -v id="$id" <<'SQL'
SELECT (SELECT count(*) FROM side_effects WHERE message_id = :'id'::uuid) AS effects,
       (SELECT count(*) FROM processed_messages WHERE message_id = :'id'::uuid) AS markers;
SQL
}
# A one-off worker targets only this ID. Expect the injected crash and exit 2.
dc run --rm --no-deps -e LAB_FAIL_MODE=CRASH_AFTER_DB_BEFORE_ACK -e LAB_FAIL_ON_MESSAGE_IDS="$id" "$svc"
counts
# Start only one healthy worker; do not send another event.
dc up -d --no-deps "$svc"
counts
```

Poll `counts` until the naive second row appears. For the idempotent run the counts do not change: check `dc logs "$svc"` for `Skipping duplicate messageId=` followed by the captured UUID before taking the final reading. If the first worker never reports the injected failure, the trial did not demonstrate the crash window. After recording the results, `dc down -v` deletes this disposable project's broker and database volume. Do not use it on a stack whose data you need.

## What the guard covers

`side_effects.message_id` is not unique. The naive handler inserts on every delivery. The idempotent handler first inserts the ID into `processed_messages`, whose primary key rejects a second insert; on conflict it returns without writing another effect. The marker and effect are **separate database commits** here. A crash between them can leave a marker with no effect, causing a retry to skip needed work. A production inbox would commit both in one local transaction. Neither approach prevents redelivery or makes external calls exactly once.

**XA (design only):** A transaction manager could enlist an XA-capable database and JMS broker and coordinate their commit and recovery. This project does not configure such a coordinator, run an XA consumer, or benchmark its cost.
