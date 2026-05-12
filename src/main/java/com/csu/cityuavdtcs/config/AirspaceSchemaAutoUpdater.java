package com.csu.cityuavdtcs.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

@Component
public class AirspaceSchemaAutoUpdater implements ApplicationRunner {

    private final DataSource dataSource;

    public AirspaceSchemaAutoUpdater(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ensureNoFlyColumns(connection);
        }
    }

    private void ensureNoFlyColumns(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        boolean hasNoFlyReason = hasColumn(meta, "airspace", "no_fly_reason");
        boolean hasNoFlyStart = hasColumn(meta, "airspace", "no_fly_start_time");
        boolean hasNoFlyEnd = hasColumn(meta, "airspace", "no_fly_end_time");

        if (hasNoFlyReason && hasNoFlyStart && hasNoFlyEnd) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            if (!hasNoFlyReason) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN no_fly_reason VARCHAR(255) NULL");
            }
            if (!hasNoFlyStart) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN no_fly_start_time DATETIME NULL");
            }
            if (!hasNoFlyEnd) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN no_fly_end_time DATETIME NULL");
            }
        }
    }

    private boolean hasColumn(DatabaseMetaData meta, String tableName, String columnName) throws Exception {
        try (ResultSet rs = meta.getColumns(null, null, tableName, columnName)) {
            if (rs.next()) {
                return true;
            }
        }
        try (ResultSet rs = meta.getColumns(null, null, tableName.toUpperCase(), columnName.toUpperCase())) {
            return rs.next();
        }
    }
}

