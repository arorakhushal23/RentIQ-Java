-- ============================================================================
-- RentIQ Phase 3 Migration Script
-- Database: rentiq_db
-- Safe incremental migration for existing databases (preserves all existing data)
-- ============================================================================

USE rentiq_db;

-- Add table to persist per-user recently viewed vehicles (max 10 per user)
CREATE TABLE IF NOT EXISTS recently_viewed_vehicles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id VARCHAR(50) NOT NULL,
    vehicle_id VARCHAR(50) NOT NULL,
    viewed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_recently_viewed PRIMARY KEY (id),
    CONSTRAINT uq_recently_viewed_user_vehicle UNIQUE (user_id, vehicle_id),
    CONSTRAINT fk_recently_viewed_user FOREIGN KEY (user_id)
        REFERENCES users (user_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_recently_viewed_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES vehicles (vehicle_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create index if not already present (MySQL 8.0+ safe via information_schema check)
SET @idx_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'recently_viewed_vehicles'
      AND index_name = 'idx_recently_viewed_user_time'
);
SET @sql := IF(
    @idx_exists = 0,
    'CREATE INDEX idx_recently_viewed_user_time ON recently_viewed_vehicles (user_id, viewed_at DESC)',
    'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
