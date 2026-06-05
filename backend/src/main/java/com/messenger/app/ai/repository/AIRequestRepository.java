package com.messenger.app.ai.repository;

import com.messenger.app.ai.model.AIRequest;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AIRequestRepository extends MongoRepository<AIRequest, String> {
}
