# idempotency-lab
What happens when a consumer commits a database write but crashes before acknowledging the message? [Run the redelivery comparison](docs/01-scenarios.md) with Artemis and PostgreSQL. The two consumers are implemented; XA is a design alternative only.
