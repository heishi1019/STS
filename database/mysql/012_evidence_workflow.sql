-- MySQL 8.0+
-- Evidence workflow, provenance and traceable review support.

USE `biomed_literature`;

ALTER TABLE `paper`
    ADD COLUMN `source_url` VARCHAR(1000) NULL COMMENT 'Canonical source record URL' AFTER `data_source`,
    ADD COLUMN `access_status` VARCHAR(32) NOT NULL DEFAULT 'ABSTRACT_ONLY' COMMENT 'OPEN_FULL_TEXT, PUBLISHER_LINK, ABSTRACT_ONLY' AFTER `full_text_url`,
    ADD COLUMN `collected_at` DATETIME(3) NULL COMMENT 'Most recent successful collection time' AFTER `access_status`,
    ADD KEY `idx_paper_collected_at` (`collected_at`),
    ADD KEY `idx_paper_access_status` (`access_status`);

ALTER TABLE `topic_paper`
    ADD COLUMN `evidence_status` VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, INCLUDED, EXCLUDED, CITED' AFTER `relevance_score`,
    ADD COLUMN `exclusion_reason` VARCHAR(1000) NULL AFTER `evidence_status`,
    ADD COLUMN `review_note` TEXT NULL AFTER `exclusion_reason`,
    ADD COLUMN `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) AFTER `created_at`,
    ADD KEY `idx_topic_paper_status` (`topic_id`, `evidence_status`);

CREATE TABLE IF NOT EXISTS `topic_review` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `topic_id` BIGINT UNSIGNED NOT NULL,
    `title` VARCHAR(500) NOT NULL,
    `content_markdown` LONGTEXT NOT NULL,
    `citation_map` JSON NOT NULL,
    `model_name` VARCHAR(255) NOT NULL,
    `paper_count` INT UNSIGNED NOT NULL DEFAULT 0,
    `status` VARCHAR(32) NOT NULL DEFAULT 'SUCCESS',
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    KEY `idx_topic_review_topic_created` (`topic_id`, `created_at`),
    CONSTRAINT `fk_topic_review_topic` FOREIGN KEY (`topic_id`) REFERENCES `topic` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Traceable AI-assisted topic reviews';

