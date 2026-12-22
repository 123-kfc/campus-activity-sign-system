-- 校园活动报名系统 数据库建表脚本
-- MySQL 8.0+，字符集 utf8mb4
-- 执行方式：mysql -uroot -p < sql/schema.sql

CREATE DATABASE IF NOT EXISTS activity_sign_system
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE activity_sign_system;

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

-- 活动表
CREATE TABLE `activity` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '活动ID',
  `title` varchar(100) NOT NULL COMMENT '活动标题',
  `cover_url` varchar(512) DEFAULT NULL COMMENT '活动封面图片地址（阿里云OSS）',
  `description` text COMMENT '活动详情描述',
  `total_quota` int NOT NULL DEFAULT '0' COMMENT '活动总名额',
  `sign_start_time` datetime NOT NULL COMMENT '报名开始时间',
  `sign_end_time` datetime NOT NULL COMMENT '报名结束时间',
  `publisher_id` bigint NOT NULL COMMENT '发布者ID，关联user.id',
  `activity_status` tinyint NOT NULL DEFAULT '0' COMMENT '活动状态：0草稿，1上架，2下架',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除 0未删 1已删',
  PRIMARY KEY (`id`),
  KEY `idx_publisher` (`publisher_id`),
  KEY `idx_activity_status` (`activity_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动表';

-- 活动附件表
-- 一个活动最多 3 个附件，每次保存活动时全量覆盖：旧记录逻辑删除，新记录重新插入
CREATE TABLE `activity_attachment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `activity_id` bigint NOT NULL COMMENT '活动ID，关联activity.id',
  `file_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_url` varchar(512) NOT NULL COMMENT '文件访问地址（阿里云OSS）',
  `file_size` bigint NOT NULL DEFAULT '0' COMMENT '文件大小（字节）',
  `file_ext` varchar(16) NOT NULL COMMENT '扩展名（小写，不含点）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除 0未删 1已删',
  PRIMARY KEY (`id`),
  KEY `idx_activity_id` (`activity_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动附件表';

-- 活动报名表
-- valid_flag 是 STORED 生成列，配合唯一索引保证「同一用户对同一活动只有一条有效报名」
CREATE TABLE `activity_sign` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '报名记录ID',
  `activity_id` bigint NOT NULL COMMENT '活动ID，关联activity.id',
  `user_id` bigint NOT NULL COMMENT '报名用户ID，关联user.id',
  `sign_status` tinyint NOT NULL DEFAULT '1' COMMENT '报名状态：1已报名，2已取消',
  `sign_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  `cancel_time` datetime DEFAULT NULL COMMENT '取消报名时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除 0未删 1已删',
  `valid_flag` tinyint GENERATED ALWAYS AS (if((`sign_status` = 1),1,NULL)) STORED COMMENT '有效报名标记，sign_status=1为1，其余NULL',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_activity_user_valid` (`activity_id`,`user_id`,`valid_flag`),
  KEY `idx_activity_id` (`activity_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动报名表';

-- 用户表
CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(100) NOT NULL COMMENT '加密密码（BCrypt）',
  `nickname` varchar(50) DEFAULT NULL COMMENT '用户昵称',
  `role` varchar(20) NOT NULL COMMENT '角色：student学生 / publisher活动发布者 / admin管理员',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '账号状态 0禁用 1正常',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `delete_time` datetime DEFAULT NULL COMMENT '删除时间，NULL代表未删除，非NULL代表已注销',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`,`delete_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;
/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
