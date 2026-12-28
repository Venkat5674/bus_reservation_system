package com.Venkatesh.bus_reservation.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.index.IndexResolver;
import org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.data.mongodb.core.mapping.MongoPersistentEntity;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MongoIndexConfig {

    private final MongoTemplate mongoTemplate;
    private final MongoMappingContext mongoMappingContext;

    @Bean
    @Order(0)
    public CommandLineRunner ensureMongoIndexes() {
        return args -> {
            try {
                IndexResolver resolver = new MongoPersistentEntityIndexResolver(mongoMappingContext);
                for (MongoPersistentEntity<?> entity : mongoMappingContext.getPersistentEntities()) {
                    if (entity.isAnnotationPresent(Document.class)) {
                        IndexOperations indexOps = mongoTemplate.indexOps(entity.getType());
                        resolver.resolveIndexFor(entity.getType()).forEach(indexOps::createIndex);
                    }
                }
                log.info("MongoDB indexes verified successfully.");
            } catch (Exception ex) {
                log.error("Could not verify MongoDB indexes on startup ({}). If deploying on Render with MongoDB Atlas, ensure Network Access allows 0.0.0.0/0.", ex.getMessage());
            }
        };
    }
}
