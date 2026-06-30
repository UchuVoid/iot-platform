package com.example.iotplatform.schema;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaSqlContractTest {

    @Test
    void alertRecordKeepsHistoryWhenRuleIsDeleted() throws Exception {
        String schema = Files.readString(Path.of("src/main/resources/schema.sql"), StandardCharsets.UTF_8);

        assertThat(schema).contains("rule_id VARCHAR(64) NULL");
        assertThat(schema).contains("CONSTRAINT fk_alert_rule FOREIGN KEY (rule_id) REFERENCES alert_rule(id) ON DELETE SET NULL");
        assertThat(schema).doesNotContain("rule_id VARCHAR(64) NOT NULL COMMENT '规则ID'");
        assertThat(schema).doesNotContain("CONSTRAINT fk_alert_rule FOREIGN KEY (rule_id) REFERENCES alert_rule(id) ON DELETE CASCADE");
    }

    @Test
    void runtimeTablesExist() throws Exception {
        String schema = Files.readString(Path.of("src/main/resources/schema.sql"), StandardCharsets.UTF_8);

        assertThat(schema).contains("CREATE TABLE telemetry_latest");
        assertThat(schema).contains("CREATE TABLE telemetry_record");
        assertThat(schema).contains("CREATE TABLE device_shadow_log");
        assertThat(schema).contains("CREATE TABLE command_log");
        assertThat(schema).contains("CREATE TABLE alert_rule");
        assertThat(schema).contains("CREATE TABLE alert_record");
        assertThat(schema).contains("CREATE TABLE device_event_log");
    }
}
