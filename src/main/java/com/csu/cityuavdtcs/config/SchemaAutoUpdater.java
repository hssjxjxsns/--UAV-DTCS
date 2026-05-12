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
public class SchemaAutoUpdater implements ApplicationRunner {

    private final DataSource dataSource;

    public SchemaAutoUpdater(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            ensureAirspaceCircleFields(connection);
            ensureSysOperationLogTable(connection);
            ensureSysUserProvinceField(connection);
            ensureProvinceColumns(connection);
            ensureWeatherDataTable(connection);
            ensureSystemNotificationTargetUserField(connection);
            ensureViolationPenaltyNoticeTable(connection);
        ensurePenaltyAppealFields(connection);
        ensureSysUserNoFlyUntilField(connection);
        ensureAircraftNoFlyUntilField(connection);
        }
    }

    private void ensureAirspaceCircleFields(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        boolean hasShapeType = hasColumn(meta, "airspace", "shape_type");
        boolean hasCircleCenter = hasColumn(meta, "airspace", "circle_center");
        boolean hasCircleRadius = hasColumn(meta, "airspace", "circle_radius");

        if (hasShapeType && hasCircleCenter && hasCircleRadius) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            if (!hasShapeType) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN shape_type VARCHAR(20) DEFAULT 'POLYGON'");
            }
            if (!hasCircleCenter) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN circle_center VARCHAR(100) NULL");
            }
            if (!hasCircleRadius) {
                stmt.executeUpdate("ALTER TABLE airspace ADD COLUMN circle_radius DOUBLE NULL");
            }
        }
    }

    private void ensureSysOperationLogTable(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (hasTable(meta, "sys_operation_log")) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS sys_operation_log (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id BIGINT NOT NULL," +
                    "username VARCHAR(50) NULL," +
                    "action VARCHAR(50) NOT NULL," +
                    "module VARCHAR(50) NOT NULL," +
                    "description VARCHAR(255) NULL," +
                    "target_id BIGINT NULL," +
                    "target_type VARCHAR(50) NULL," +
                    "create_time DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX idx_sys_op_log_user ON sys_operation_log(user_id)");
            stmt.executeUpdate("CREATE INDEX idx_sys_op_log_time ON sys_operation_log(create_time)");
        }
    }

    private boolean hasTable(DatabaseMetaData meta, String tableName) throws Exception {
        try (ResultSet rs = meta.getTables(null, null, tableName, new String[]{"TABLE"})) {
            if (rs.next()) {
                return true;
            }
        }
        try (ResultSet rs = meta.getTables(null, null, tableName.toUpperCase(), new String[]{"TABLE"})) {
            return rs.next();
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

    private void ensureSysUserProvinceField(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (hasColumn(meta, "sys_user", "province")) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("ALTER TABLE sys_user ADD COLUMN province VARCHAR(50) NULL");
        }
    }

    private void ensureProvinceColumns(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        try (Statement stmt = connection.createStatement()) {
            ensureProvinceColumn(meta, stmt, "uav_task");
            ensureProvinceColumn(meta, stmt, "uav_aircraft");
            ensureProvinceColumn(meta, stmt, "landing_point");
            ensureProvinceColumn(meta, stmt, "airspace_application");
            ensureProvinceColumn(meta, stmt, "airspace");
            ensureProvinceColumn(meta, stmt, "airway");
        }
    }

    private void ensureProvinceColumn(DatabaseMetaData meta, Statement stmt, String table) throws Exception {
        if (!hasTable(meta, table)) {
            return;
        }
        if (hasColumn(meta, table, "province")) {
            return;
        }
        stmt.executeUpdate("ALTER TABLE " + table + " ADD COLUMN province VARCHAR(50) NULL");
    }

    private void ensureWeatherDataTable(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (hasTable(meta, "weather_data")) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS weather_data (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "station_name VARCHAR(50) NOT NULL COMMENT '气象站名称'," +
                    "latitude DECIMAL(10,6) NULL COMMENT '纬度'," +
                    "longitude DECIMAL(10,6) NULL COMMENT '经度'," +
                    "temperature DECIMAL(5,1) NULL COMMENT '温度(°C)'," +
                    "humidity DECIMAL(5,1) NULL COMMENT '湿度(%)'," +
                    "wind_speed DECIMAL(5,1) NULL COMMENT '风速(m/s)'," +
                    "wind_direction INT NULL COMMENT '风向(0-360度)'," +
                    "precipitation DECIMAL(5,1) NULL COMMENT '降水量(mm)'," +
                    "visibility DECIMAL(5,1) NULL COMMENT '可见度(km)'," +
                    "pressure DECIMAL(7,1) NULL COMMENT '气压(hPa)'," +
                    "weather_condition VARCHAR(20) NULL COMMENT '天气状况'," +
                    "uv_index DECIMAL(3,1) NULL COMMENT '紫外线指数'," +
                    "aqi DECIMAL(5,1) NULL COMMENT '空气质量指数'," +
                    "record_time DATETIME NULL COMMENT '记录时间'," +
                    "create_time DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX idx_weather_station ON weather_data(station_name)");
            stmt.executeUpdate("CREATE INDEX idx_weather_time ON weather_data(record_time)");

            // 初始数据请手动执行 src/main/resources/sql/weather_data.sql
        }
    }

    private void ensureSystemNotificationTargetUserField(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (!hasTable(meta, "system_notification")) {
            return;
        }
        if (hasColumn(meta, "system_notification", "target_user_id")) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("ALTER TABLE system_notification ADD COLUMN target_user_id BIGINT NULL COMMENT '目标用户ID'");
        }
    }

    private void ensureViolationPenaltyNoticeTable(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (hasTable(meta, "violation_penalty_notice")) {
            return;
        }

        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS violation_penalty_notice (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID'," +
                    "violation_record_id BIGINT NOT NULL COMMENT '关联违规记录ID'," +
                    "aircraft_id BIGINT NULL COMMENT '关联飞行器ID'," +
                    "penalty_type VARCHAR(32) NOT NULL COMMENT '处罚类型'," +
                    "penalty_title VARCHAR(100) NOT NULL COMMENT '处罚展示词'," +
                    "penalty_content VARCHAR(500) NOT NULL COMMENT '处罚公告正文'," +
                    "penalty_status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '处罚状态'," +
                    "duration_hours INT NULL COMMENT '临时禁飞时长（小时）'," +
                    "decision_time DATETIME NOT NULL COMMENT '处罚决定时间'," +
                    "publish_time DATETIME NOT NULL COMMENT '处罚公告发布时间'," +
                    "operator_id BIGINT NULL COMMENT '处罚操作人ID'," +
                    "notification_id BIGINT NULL COMMENT '关联系统公告ID'," +
                    "create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                    "update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'" +
                ") COMMENT='违规处罚公告表'"
            );
            stmt.executeUpdate("CREATE INDEX idx_penalty_violation_record ON violation_penalty_notice(violation_record_id)");
            stmt.executeUpdate("CREATE INDEX idx_penalty_type ON violation_penalty_notice(penalty_type)");
            stmt.executeUpdate("CREATE INDEX idx_penalty_status ON violation_penalty_notice(penalty_status)");
            stmt.executeUpdate("CREATE INDEX idx_penalty_publish_time ON violation_penalty_notice(publish_time)");
            stmt.executeUpdate("CREATE INDEX idx_penalty_aircraft_id ON violation_penalty_notice(aircraft_id)");
        }
    }

    private void ensurePenaltyAppealFields(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (!hasTable(meta, "violation_penalty_notice")) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            if (!hasColumn(meta, "violation_penalty_notice", "appeal_count")) {
                stmt.executeUpdate("ALTER TABLE violation_penalty_notice ADD COLUMN appeal_count INT NOT NULL DEFAULT 0 COMMENT '申诉次数'");
            }
            if (!hasColumn(meta, "violation_penalty_notice", "appeal_reason")) {
                stmt.executeUpdate("ALTER TABLE violation_penalty_notice ADD COLUMN appeal_reason VARCHAR(500) NULL COMMENT '最近申诉理由'");
            }
            if (!hasColumn(meta, "violation_penalty_notice", "appeal_time")) {
                stmt.executeUpdate("ALTER TABLE violation_penalty_notice ADD COLUMN appeal_time DATETIME NULL COMMENT '最近申诉时间'");
            }
            if (!hasColumn(meta, "violation_penalty_notice", "owner_id")) {
                stmt.executeUpdate("ALTER TABLE violation_penalty_notice ADD COLUMN owner_id BIGINT NULL COMMENT '受处罚用户ID'");
            }
        }
    }

    private void ensureSysUserNoFlyUntilField(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (!hasTable(meta, "sys_user")) {
            return;
        }
        if (hasColumn(meta, "sys_user", "no_fly_until")) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("ALTER TABLE sys_user ADD COLUMN no_fly_until DATETIME NULL COMMENT '禁飞截止时间'");
        }
    }

    private void ensureAircraftNoFlyUntilField(Connection connection) throws Exception {
        DatabaseMetaData meta = connection.getMetaData();
        if (!hasTable(meta, "uav_aircraft")) {
            return;
        }
        if (hasColumn(meta, "uav_aircraft", "no_fly_until")) {
            return;
        }
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("ALTER TABLE uav_aircraft ADD COLUMN no_fly_until DATETIME NULL COMMENT '禁飞截止时间'");
        }
    }
}
