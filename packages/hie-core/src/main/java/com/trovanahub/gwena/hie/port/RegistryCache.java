package com.trovanahub.gwena.hie.port;

import java.time.Duration;
import java.util.Optional;

/** Read-through cache for registry data (facilities, practitioners, ICD-11, SHA codes). */
public interface RegistryCache<V> {

  Optional<V> get(String key);

  void put(String key, V value, Duration ttl);
}
