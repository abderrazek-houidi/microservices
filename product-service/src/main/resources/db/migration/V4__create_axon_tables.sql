-- Axon Framework infrastructure tables (schema generated from Axon's JPA entities).
-- token_entry stores the position of each event processor, so that with two replicas
-- every event is projected exactly once. Sagas and dead letters are not used but their
-- tables are expected by Axon's JPA auto-configuration.

CREATE TABLE token_entry (
    segment INTEGER NOT NULL,
    owner VARCHAR(255),
    processor_name VARCHAR(255) NOT NULL,
    timestamp VARCHAR(255) NOT NULL,
    token_type VARCHAR(255),
    token BLOB,
    PRIMARY KEY (segment, processor_name)
) ENGINE = InnoDB;

CREATE TABLE saga_entry (
    revision VARCHAR(255),
    saga_id VARCHAR(255) NOT NULL,
    saga_type VARCHAR(255),
    serialized_saga BLOB,
    PRIMARY KEY (saga_id)
) ENGINE = InnoDB;

CREATE TABLE association_value_entry_seq (next_val BIGINT) ENGINE = InnoDB;
INSERT INTO association_value_entry_seq VALUES (1);

CREATE TABLE association_value_entry (
    id BIGINT NOT NULL,
    association_key VARCHAR(255) NOT NULL,
    association_value VARCHAR(255),
    saga_id VARCHAR(255) NOT NULL,
    saga_type VARCHAR(255),
    PRIMARY KEY (id)
) ENGINE = InnoDB;
CREATE INDEX idx_ave_type_key_value ON association_value_entry (saga_type, association_key, association_value);
CREATE INDEX idx_ave_saga ON association_value_entry (saga_id, saga_type);

CREATE TABLE dead_letter_entry (
    enqueued_at DATETIME(6) NOT NULL,
    last_touched DATETIME(6),
    processing_started DATETIME(6),
    sequence_index BIGINT NOT NULL,
    sequence_number BIGINT,
    cause_message VARCHAR(1023),
    aggregate_identifier VARCHAR(255),
    cause_type VARCHAR(255),
    dead_letter_id VARCHAR(255) NOT NULL,
    event_identifier VARCHAR(255) NOT NULL,
    message_type VARCHAR(255) NOT NULL,
    payload_revision VARCHAR(255),
    payload_type VARCHAR(255) NOT NULL,
    processing_group VARCHAR(255) NOT NULL,
    sequence_identifier VARCHAR(255) NOT NULL,
    time_stamp VARCHAR(255) NOT NULL,
    token_type VARCHAR(255),
    type VARCHAR(255),
    diagnostics BLOB,
    meta_data BLOB,
    payload BLOB NOT NULL,
    token BLOB,
    PRIMARY KEY (dead_letter_id),
    CONSTRAINT uk_dead_letter_sequence UNIQUE (processing_group, sequence_identifier, sequence_index)
) ENGINE = InnoDB;
CREATE INDEX idx_dle_group ON dead_letter_entry (processing_group);
CREATE INDEX idx_dle_group_sequence ON dead_letter_entry (processing_group, sequence_identifier);
