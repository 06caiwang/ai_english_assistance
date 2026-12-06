-- ============================================================
-- 管理端：管理员表 + 用户状态位
-- 执行： mysql -u root english_app < db/patch_admin.sql
-- 管理员账号由应用启动时自动创建（见 AdminSeeder），不在 SQL 里写明文哈希
-- ============================================================

SET NAMES utf8mb4;

-- ① 管理员
CREATE TABLE IF NOT EXISTS `admin` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `username`   VARCHAR(32)  NOT NULL,
  `password`   VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  `name`       VARCHAR(32)  DEFAULT NULL COMMENT '显示名',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员';

-- ② 用户状态：1 正常，0 禁用（禁用后不可登录，已登录的接口也会被拒）
ALTER TABLE `user`
  ADD COLUMN `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用' AFTER `coin`;

SELECT COUNT(*) AS admins FROM admin;
SELECT id, username, status FROM user;
