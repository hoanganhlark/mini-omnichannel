# Task

- [x] Check existing code convention
- [x] Check reusable methods/classes
- [x] Confirm unclear requirements
- [x] Implement order-service outbox migration, entity, repository, service, and relay
- [x] Replace order-service direct Kafka publishing with transactional outbox writes
- [x] Implement stock-service outbox migration, entity, repository, service, and relay
- [x] Replace stock-service direct Kafka publishing with transactional outbox writes
- [x] Keep consumer idempotency through existing `processed_event` tables
- [x] Add relay retry and multi-instance row claiming with `FOR UPDATE SKIP LOCKED`
- [ ] Add focused tests for atomic outbox insert, relay success, relay retry, and duplicate consumer behavior
- [x] Review code quality
