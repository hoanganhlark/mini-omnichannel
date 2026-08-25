# Task

- [ ] Check existing code convention
- [ ] Check reusable methods/classes
- [ ] Confirm unclear requirements
- [ ] Implement order-service outbox migration, entity, repository, service, and relay
- [ ] Replace order-service direct Kafka publishing with transactional outbox writes
- [ ] Implement stock-service outbox migration, entity, repository, service, and relay
- [ ] Replace stock-service direct Kafka publishing with transactional outbox writes
- [ ] Keep consumer idempotency through existing `processed_event` tables
- [ ] Add relay retry and multi-instance row claiming with `FOR UPDATE SKIP LOCKED`
- [ ] Add focused tests for atomic outbox insert, relay success, relay retry, and duplicate consumer behavior
- [ ] Review code quality
