package com.testsupport;

import io.quarkus.test.common.QuarkusTestResource;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;

/**
 * Base class for integration tests running with Testcontainers PostgreSQL and clean transactional state.
 */
@Tag("integration")
@QuarkusTestResource(PostgresTestResource.class)
public abstract class AbstractIntegrationTest {

    @Inject
    protected TestDataSeeder seeder;

    @BeforeEach
    void resetDatabaseState() {
        seeder.cleanTransactionalData();
    }
}
