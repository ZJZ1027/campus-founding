-- 在 MySQL 中执行本脚本（库名可自定，需与 application.yml 一致）
CREATE DATABASE IF NOT EXISTS campus_founding DEFAULT CHARACTER SET utf8mb4;
USE campus_founding;

-- 用户
CREATE TABLE IF NOT EXISTS sys_user (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    username     VARCHAR(64)  NOT NULL UNIQUE,
    password     VARCHAR(128) NOT NULL COMMENT '第一版可明文练习；后续再上 BCrypt',
    nickname     VARCHAR(64)  NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 失物/拾物统一表
CREATE TABLE IF NOT EXISTS item (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL COMMENT '发布者',
    type         VARCHAR(16)  NOT NULL COMMENT 'LOST=失物登记, FOUND=拾物登记',
    title        VARCHAR(100) NOT NULL,
    description  VARCHAR(500) NULL,
    location     VARCHAR(100) NULL COMMENT '丢失/拾到地点',
    status       VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/CLAIMED/CLOSED',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version      INT          NOT NULL DEFAULT 0,
    CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 认领申请
CREATE TABLE IF NOT EXISTS claim (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    item_id      BIGINT       NOT NULL,
    claimant_id  BIGINT       NOT NULL COMMENT '申请人',
    message      VARCHAR(255) NULL COMMENT '认领说明，如特征',
    status       VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_claim_item FOREIGN KEY (item_id) REFERENCES item(id),
    CONSTRAINT fk_claim_user FOREIGN KEY (claimant_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 可选：简易 token 落库；也可用内存 Map，见 AuthService TODO
CREATE TABLE IF NOT EXISTS login_token (
    token        VARCHAR(64) PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    expire_at    DATETIME     NOT NULL,
    CONSTRAINT fk_token_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
