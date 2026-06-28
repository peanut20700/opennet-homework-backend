CREATE TABLE IF NOT EXISTS t_points_record (
    id          BIGINT          NOT NULL AUTO_INCREMENT COMMENT 'id',
    user_id     VARCHAR(64)     NOT NULL DEFAULT '' COMMENT 'user id',
    amount      BIGINT          NOT NULL DEFAULT 0  COMMENT 'total points',
    reason      VARCHAR(200)    NOT NULL DEFAULT '' COMMENT 'reason',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'create time',
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'update time',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
