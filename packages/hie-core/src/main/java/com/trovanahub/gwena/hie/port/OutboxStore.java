package com.trovanahub.gwena.hie.port;

import java.time.Instant;

/** Durable store for outbound HIE work that must survive restarts and connectivity loss. */
public interface OutboxStore {

  record Message(
      String idempotencyKey, String tenantId, String operation, byte[] payload, int attempts, Instant nextAttemptAt) {}

  /**
   * Must be idempotent: enqueueing an existing key is a no-op that returns the existing message.
   * Must join the caller's transaction so the business change and the message commit together.
   */
  Message enqueue(String idempotencyKey, String tenantId, String operation, byte[] payload);
}
