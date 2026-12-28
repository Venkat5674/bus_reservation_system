package com.Venkatesh.bus_reservation;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.InetSocketAddress;

public abstract class MongoTestSupport {

    private static final MongoServer MONGO_SERVER;
    private static final String MONGO_URI;

    static {
        MONGO_SERVER = new MongoServer(new MemoryBackend());
        InetSocketAddress address = MONGO_SERVER.bind();
        MONGO_URI = "mongodb://localhost:" + address.getPort() + "/testdb";
        Runtime.getRuntime().addShutdownHook(new Thread(MONGO_SERVER::shutdownNow));
    }

    @DynamicPropertySource
    static void registerMongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> MONGO_URI);
    }
}
