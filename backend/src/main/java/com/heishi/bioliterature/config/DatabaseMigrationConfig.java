package com.heishi.bioliterature.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatabaseMigrationConfig implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfMissing("paper", "source_url", "ALTER TABLE paper ADD COLUMN source_url VARCHAR(1000) NULL AFTER data_source");
        addColumnIfMissing("paper", "access_status", "ALTER TABLE paper ADD COLUMN access_status VARCHAR(32) NOT NULL DEFAULT 'ABSTRACT_ONLY' AFTER full_text_url");
        addColumnIfMissing("paper", "collected_at", "ALTER TABLE paper ADD COLUMN collected_at DATETIME(3) NULL AFTER access_status");
        addColumnIfMissing("topic_paper", "evidence_status", "ALTER TABLE topic_paper ADD COLUMN evidence_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' AFTER relevance_score");
        addColumnIfMissing("topic_paper", "exclusion_reason", "ALTER TABLE topic_paper ADD COLUMN exclusion_reason VARCHAR(1000) NULL AFTER evidence_status");
        addColumnIfMissing("topic_paper", "review_note", "ALTER TABLE topic_paper ADD COLUMN review_note TEXT NULL AFTER exclusion_reason");
        addColumnIfMissing("topic_paper", "updated_at", "ALTER TABLE topic_paper ADD COLUMN updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) AFTER created_at");
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS topic_review (
                    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                    topic_id BIGINT UNSIGNED NOT NULL,
                    title VARCHAR(500) NOT NULL,
                    content_markdown LONGTEXT NOT NULL,
                    citation_map JSON NOT NULL,
                    model_name VARCHAR(255) NOT NULL,
                    paper_count INT UNSIGNED NOT NULL DEFAULT 0,
                    status VARCHAR(32) NOT NULL DEFAULT 'SUCCESS',
                    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
                    PRIMARY KEY (id),
                    KEY idx_topic_review_topic_created (topic_id, created_at),
                    CONSTRAINT fk_topic_review_topic FOREIGN KEY (topic_id) REFERENCES topic(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
                """);
        jdbcTemplate.update("""
                UPDATE paper SET
                    source_url = COALESCE(source_url,
                        CASE WHEN pmcid IS NOT NULL AND pmcid != '' THEN CONCAT('https://pmc.ncbi.nlm.nih.gov/articles/', pmcid, '/')
                             WHEN pmid IS NOT NULL AND pmid != '' THEN CONCAT('https://pubmed.ncbi.nlm.nih.gov/', pmid, '/')
                             WHEN doi IS NOT NULL AND doi != '' THEN CONCAT('https://doi.org/', doi) END),
                    access_status = CASE WHEN pdf_url IS NOT NULL AND pdf_url != '' THEN 'OPEN_FULL_TEXT'
                                         WHEN full_text_url IS NOT NULL AND full_text_url != '' THEN 'PUBLISHER_LINK'
                                         ELSE 'ABSTRACT_ONLY' END,
                    collected_at = COALESCE(collected_at, updated_at, created_at)
                WHERE source_url IS NULL OR collected_at IS NULL OR access_status = 'ABSTRACT_ONLY'
                """);
    }

    private void addColumnIfMissing(String table, String column, String sql) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """, Integer.class, table, column);
        if (count != null && count == 0) jdbcTemplate.execute(sql);
    }
}
