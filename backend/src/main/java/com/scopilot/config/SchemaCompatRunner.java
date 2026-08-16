package com.scopilot.config;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs against the DataSource before Hibernate schema update.
 * Existing project rows cannot receive a new NOT NULL boolean column in one step.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SchemaCompatRunner implements BeanPostProcessor {

    private final AtomicBoolean applied = new AtomicBoolean(false);

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof DataSource dataSource && applied.compareAndSet(false, true)) {
            apply(dataSource);
        }
        return bean;
    }

    static void apply(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            ensureBooleanNotNull(statement, "projects", "unlimited_revisions");
            ensureBooleanNotNull(statement, "scope_versions", "unlimited_revisions");
            statement.execute("ALTER TABLE IF EXISTS projects ALTER COLUMN revision_limit DROP NOT NULL");
            statement.execute("ALTER TABLE IF EXISTS scope_versions ALTER COLUMN revision_limit DROP NOT NULL");
        } catch (Exception ignored) {
            // Table may not exist yet on a fresh database; Hibernate will create it.
        }
    }

    private static void ensureBooleanNotNull(Statement statement, String table, String column) {
        try {
            statement.execute("ALTER TABLE IF EXISTS " + table + " ADD COLUMN IF NOT EXISTS " + column + " boolean");
            statement.execute("UPDATE " + table + " SET " + column + " = false WHERE " + column + " IS NULL");
            statement.execute("ALTER TABLE IF EXISTS " + table + " ALTER COLUMN " + column + " SET DEFAULT false");
            statement.execute("ALTER TABLE IF EXISTS " + table + " ALTER COLUMN " + column + " SET NOT NULL");
        } catch (Exception ignored) {
            // Ignore dialect/table differences; Hibernate update remains the fallback.
        }
    }
}
