package io.github.joaccog.spoticraft.infra.storage;

import java.util.List;

/**
 * One step of a database's schema, as SQL statements that run together in one transaction. A database applies the
 * steps it has not applied yet, in order, and never changes a step once it ships.
 */
public record SqlMigration(List<String> statements) {
    public SqlMigration {
        statements = List.copyOf(statements);
    }

    public static SqlMigration of(String... statements) {
        return new SqlMigration(List.of(statements));
    }
}
