package org.skysongdev.skysongwardrobe.storage.sql;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinStore;
import org.skysongdev.skysongwardrobe.baseskin.BaseSkinStoreContract;

import java.nio.file.Path;
import java.util.logging.Logger;

/** {@link SqlBaseSkinStore} on SQLite and on H2 in MySQL mode. */
class SqlBaseSkinStoreTest {

    private static BaseSkinStore migrated(SqlDatabase database) {
        new SchemaMigrator(database, Logger.getAnonymousLogger()).migrate(WardrobeSchema.steps());
        return new SqlBaseSkinStore(database);
    }

    @Nested
    class OnSqlite extends BaseSkinStoreContract {
        @TempDir
        Path folder;

        @Override
        protected BaseSkinStore emptyStore() {
            return migrated(TestDatabases.sqlite(folder));
        }
    }

    @Nested
    class OnMySql extends BaseSkinStoreContract {
        @Override
        protected BaseSkinStore emptyStore() {
            return migrated(TestDatabases.mysql());
        }
    }
}
