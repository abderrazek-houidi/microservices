-- Axon creates this row on first start. With two replicas starting at the same time
-- both try to insert it and one fails, so it is created here once, before Axon starts.
INSERT IGNORE INTO token_entry (segment, processor_name, owner, timestamp, token_type, token)
VALUES (0, '__config', NULL, '2026-12-03T00:00:00Z',
        'org.axonframework.eventhandling.tokenstore.ConfigToken',
        '{"config":{"id":"7f3c2a1e-achat-product-token-store"}}');
