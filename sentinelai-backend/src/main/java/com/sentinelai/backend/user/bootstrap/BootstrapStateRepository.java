package com.sentinelai.backend.user.bootstrap;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface BootstrapStateRepository extends MongoRepository<BootstrapState, String> {
}
