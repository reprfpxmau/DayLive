-- ============================================================================
-- DayLive AI Diary - 数据库初始化脚本
-- Flyway Version: V1 (Baseline)
-- 引擎: MySQL 8.0 / InnoDB / utf8mb4
-- 日切规则: 凌晨 04:00 为归属日切点（应用层计算，SQL 不体现）
-- 软删除: deleted BIGINT DEFAULT 0（0=未删，>0=删除时间戳秒）
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `ai_diary`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `ai_diary`;

-- ----------------------------------------------------------------------------
-- 4.1 用户表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `openid`          VARCHAR(64)  NOT NULL                COMMENT '微信 openid（明文，用于登录匹配）',
  `unionid`         VARCHAR(64)  DEFAULT NULL            COMMENT '微信 unionid（可选）',
  `phone_encrypted` VARCHAR(255) DEFAULT NULL            COMMENT '手机号密文（AES 加密）',
  `phone_hash`      CHAR(64)     DEFAULT NULL            COMMENT '手机号 SHA-256 哈希，用于唯一校验和查找',
  `nickname`        VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
  `avatar_url`      VARCHAR(255) DEFAULT NULL            COMMENT '头像',
  `gender`          TINYINT      NOT NULL DEFAULT 0      COMMENT '性别 0未知 1男 2女',
  `timezone`        VARCHAR(32)  NOT NULL DEFAULT 'Asia/Shanghai' COMMENT '时区',
  `ai_daily_quota`  INT          NOT NULL DEFAULT 50     COMMENT 'AI 每日对话配额',
  `remind_enabled`  TINYINT      NOT NULL DEFAULT 0      COMMENT '是否开启提醒 0否 1是',
  `remind_time`     VARCHAR(10)  DEFAULT NULL            COMMENT '每日提醒时间 HH:mm（按用户时区）',
  `last_login_at`   DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  `status`          TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 0禁用 1正常',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         BIGINT       NOT NULL DEFAULT 0      COMMENT '软删除 0未删 / >0 为删除时间戳（秒）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_openid`     (`openid`, `deleted`),
  UNIQUE KEY `uk_phone`      (`phone_hash`, `deleted`),
  INDEX      `idx_unionid`   (`unionid`),
  INDEX      `idx_remind`    (`remind_enabled`, `remind_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ----------------------------------------------------------------------------
-- 4.2 当天时间线表（一天一条）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `chat_session` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`         BIGINT       NOT NULL                COMMENT '用户 ID',
  `diary_date`      DATE         NOT NULL                COMMENT '归属日期（按 04:00 日切规则）',
  `title`           VARCHAR(100) DEFAULT NULL            COMMENT '时间线标题（首条消息摘要）',
  `last_message_at` DATETIME     DEFAULT NULL            COMMENT '最后消息时间',
  `message_count`   INT          NOT NULL DEFAULT 0      COMMENT '有效消息数',
  `status`          TINYINT      NOT NULL DEFAULT 0      COMMENT '0记录中 1已生成日记',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `diary_date`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='当天时间线表';

-- ----------------------------------------------------------------------------
-- 4.3 对话消息表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `chat_message` (
  `id`                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `msg_id`            VARCHAR(64)   NOT NULL                COMMENT '消息唯一 ID',
  `session_id`        BIGINT        NOT NULL                COMMENT '所属当天时间线 ID',
  `user_id`           BIGINT        NOT NULL                COMMENT '用户 ID',
  `belong_date`       DATE          NOT NULL                COMMENT '归属日期（按 04:00 日切计算后落库）',
  `role`              VARCHAR(20)   NOT NULL                COMMENT '角色 user/assistant/system',
  `content`           TEXT          DEFAULT NULL            COMMENT '消息内容（用户删除后置空）',
  `message_type`      VARCHAR(20)   NOT NULL DEFAULT 'text' COMMENT '消息类型 text/image/audio',
  `media_url`         VARCHAR(500)  DEFAULT NULL            COMMENT '媒体文件 objectKey',
  `media_duration`    INT           DEFAULT NULL            COMMENT '语音时长（秒）',
  `turn_id`           VARCHAR(64)   NOT NULL                COMMENT '轮次 ID（一问一答共用）',
  `tokens`            INT           DEFAULT NULL            COMMENT '消耗 token 数（仅助手消息）',
  `audit_status`      TINYINT       NOT NULL DEFAULT 0      COMMENT '审核状态 0未审核 1审核中 2通过 3驳回',
  `audit_trace_id`    VARCHAR(100)  DEFAULT NULL            COMMENT '审核 trace_id',
  `aigc_marked`       TINYINT       NOT NULL DEFAULT 0      COMMENT 'AI 生成内容是否已添加标识 0否 1是',
  `exclude_from_diary` TINYINT     NOT NULL DEFAULT 0      COMMENT '不写入日记 0否 1是',
  `deleted`           BIGINT        NOT NULL DEFAULT 0      COMMENT '用户主动删除 0未删 / >0 为删除时间戳',
  `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_msg`         (`user_id`, `msg_id`),
  INDEX      `idx_user_belong`     (`user_id`, `belong_date`),
  INDEX      `idx_session_created` (`session_id`, `created_at`),
  INDEX      `idx_turn`            (`turn_id`),
  FULLTEXT   `ft_content`          (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息表';

-- ----------------------------------------------------------------------------
-- 4.4 日记表（每个用户每天一篇）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `diary` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`        BIGINT       NOT NULL                COMMENT '用户 ID',
  `diary_date`     DATE         NOT NULL                COMMENT '日记日期',
  `title`          VARCHAR(200) DEFAULT NULL            COMMENT '日记标题',
  `content`        LONGTEXT     DEFAULT NULL            COMMENT '日记正文（AI 生成）',
  `word_count`     INT          DEFAULT NULL            COMMENT '字数统计',
  `mood`           VARCHAR(50)  DEFAULT NULL            COMMENT '心情标签',
  `weather`        VARCHAR(50)  DEFAULT NULL            COMMENT '天气',
  `raw_transcript` LONGTEXT     DEFAULT NULL            COMMENT '原始对话记录 JSON',
  `generate_type`  TINYINT      NOT NULL DEFAULT 1      COMMENT '生成方式 0手动 1自动',
  `status`         TINYINT      NOT NULL DEFAULT 0      COMMENT '状态 0生成中 1成功 2失败 3需重新生成',
  `generated_at`   DATETIME     DEFAULT NULL            COMMENT 'AI 生成完成时间',
  `version`        INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `is_public`      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否公开 0否 1是（预留）',
  `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `diary_date`, `deleted`),
  FULLTEXT   `ft_content`   (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='日记表';

-- ----------------------------------------------------------------------------
-- 4.5 日记事件表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `diary_event` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `diary_id`         BIGINT       NOT NULL                COMMENT '日记 ID',
  `user_id`          BIGINT       NOT NULL                COMMENT '用户 ID',
  `source_turn_id`   VARCHAR(64)  NOT NULL                COMMENT '来源轮次 ID',
  `event_type`       VARCHAR(50)  NOT NULL                COMMENT '事件类型',
  `event_name`       VARCHAR(200) NOT NULL                COMMENT '事件名称',
  `event_time`       DATETIME     DEFAULT NULL            COMMENT '事件时间（可空）',
  `event_date`       DATE         NOT NULL                COMMENT '事件日期（冗余，不可空）',
  `event_location`   VARCHAR(200) DEFAULT NULL            COMMENT '事件地点',
  `people_involved`  JSON         DEFAULT NULL            COMMENT '涉及人物（JSON 数组）',
  `emotion`          VARCHAR(50)  DEFAULT NULL            COMMENT '情感倾向',
  `summary`          VARCHAR(500) DEFAULT NULL            COMMENT '事件摘要',
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted`          BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_diary_id`       (`diary_id`),
  INDEX `idx_user_date`      (`user_id`, `event_date`),
  INDEX `idx_source_turn`    (`source_turn_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='日记事件表';

-- ----------------------------------------------------------------------------
-- 4.6 用户记忆表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user_memory` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`           BIGINT       NOT NULL                COMMENT '用户 ID',
  `memory_type`       VARCHAR(30)  NOT NULL                COMMENT 'person/preference/fact/event/other',
  `content`           TEXT         NOT NULL                COMMENT '记忆内容',
  `importance`        TINYINT      NOT NULL DEFAULT 3      COMMENT '重要程度 1-5',
  `source`            VARCHAR(100) DEFAULT NULL            COMMENT '来源（session_id / 手动 / 系统提取）',
  `source_msg_id`     VARCHAR(64)  DEFAULT NULL            COMMENT '来源消息 ID',
  `embedding_id`      VARCHAR(64)  DEFAULT NULL            COMMENT '向量库主键（= 本表 id）',
  `embedding_status`  TINYINT      NOT NULL DEFAULT 0      COMMENT '0待写入 1已写入 2失败',
  `embedding_model`   VARCHAR(50)  DEFAULT NULL            COMMENT '生成向量所用模型',
  `related_entities`  JSON         DEFAULT NULL            COMMENT '关联实体（JSON 数组）',
  `last_recalled_at`  DATETIME     DEFAULT NULL            COMMENT '最后被召回时间',
  `recall_count`      INT          NOT NULL DEFAULT 0      COMMENT '被召回次数',
  `created_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_user_type`     (`user_id`, `memory_type`),
  INDEX `idx_source_msg`    (`source_msg_id`),
  INDEX `idx_embedding`     (`embedding_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户记忆表';

-- ----------------------------------------------------------------------------
-- 4.7 每日摘要表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `daily_summary` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`         BIGINT       NOT NULL                COMMENT '用户 ID',
  `summary_date`    DATE         NOT NULL                COMMENT '摘要日期',
  `summary_content` TEXT         DEFAULT NULL            COMMENT '当日对话摘要',
  `key_events`      JSON         DEFAULT NULL            COMMENT '关键事件列表',
  `mood_overall`    VARCHAR(50)  DEFAULT NULL            COMMENT '整体情绪',
  `recalc_status`   TINYINT      NOT NULL DEFAULT 0      COMMENT '0正常 1待重算',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`, `summary_date`),
  INDEX `idx_recalc`        (`recalc_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日摘要表';

-- ----------------------------------------------------------------------------
-- 4.8 AI 调用记录表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ai_call_log` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`         BIGINT        NOT NULL                COMMENT '用户 ID',
  `session_id`      BIGINT        DEFAULT NULL            COMMENT '当天时间线 ID',
  `call_type`       VARCHAR(30)   NOT NULL                COMMENT 'chat/extract/summary/memory/diary_gen/embedding',
  `model`           VARCHAR(50)   DEFAULT NULL            COMMENT '使用的模型名称',
  `prompt_tokens`   INT           DEFAULT 0               COMMENT '输入 token',
  `completion_tokens` INT         DEFAULT 0               COMMENT '输出 token',
  `total_tokens`    INT           DEFAULT 0               COMMENT '总 token',
  `cost`            DECIMAL(10,6) DEFAULT 0.000000       COMMENT '费用（元）',
  `status`          TINYINT       NOT NULL DEFAULT 0      COMMENT '0成功 1失败',
  `error_msg`       VARCHAR(500)  DEFAULT NULL            COMMENT '错误信息',
  `duration_ms`     INT           DEFAULT NULL            COMMENT '耗时',
  `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_user_created` (`user_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI 调用记录表';

-- ----------------------------------------------------------------------------
-- 4.9 订阅消息记录表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `subscribe_record` (
  `id`                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`             BIGINT       NOT NULL                COMMENT '用户 ID',
  `template_id`         VARCHAR(100) NOT NULL                COMMENT '订阅消息模板 ID',
  `quota`               INT          NOT NULL DEFAULT 0      COMMENT '剩余可推送条数',
  `total_authorized`    INT          NOT NULL DEFAULT 0      COMMENT '累计授权次数',
  `total_pushed`        INT          NOT NULL DEFAULT 0      COMMENT '累计推送成功次数',
  `last_authorized_at`  DATETIME     DEFAULT NULL            COMMENT '最后授权时间',
  `last_pushed_at`      DATETIME     DEFAULT NULL            COMMENT '最后推送时间',
  `created_at`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_template` (`user_id`, `template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅消息记录表';

-- ----------------------------------------------------------------------------
-- 4.10 订阅消息推送日志表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `subscribe_push_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`       BIGINT       NOT NULL                COMMENT '用户 ID',
  `template_id`   VARCHAR(100) NOT NULL                COMMENT '模板 ID',
  `push_date`     DATE         NOT NULL                COMMENT '推送日期',
  `status`        TINYINT      NOT NULL DEFAULT 0      COMMENT '0成功 1失败 2用户拒收',
  `error_msg`     VARCHAR(500) DEFAULT NULL            COMMENT '错误信息',
  `wx_msg_id`     VARCHAR(100) DEFAULT NULL            COMMENT '微信返回 msg_id',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_push_once` (`user_id`, `template_id`, `push_date`),
  INDEX      `idx_date`    (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅消息推送日志表';

-- ----------------------------------------------------------------------------
-- 4.11 异步任务表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `async_retry_task` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_type`       VARCHAR(50)  NOT NULL                COMMENT '任务类型',
  `biz_id`          VARCHAR(64)  DEFAULT NULL            COMMENT '业务 ID',
  `payload`         TEXT         DEFAULT NULL            COMMENT '任务参数 JSON',
  `status`          TINYINT      NOT NULL DEFAULT 0      COMMENT '0待处理 1处理中 2成功 3失败',
  `retry_count`     TINYINT      NOT NULL DEFAULT 0      COMMENT '已重试次数',
  `max_retry`       TINYINT      NOT NULL DEFAULT 3      COMMENT '最大重试次数',
  `next_retry_at`   DATETIME     DEFAULT NULL            COMMENT '下次重试时间',
  `locked_by`       VARCHAR(64)  DEFAULT NULL            COMMENT '抢占者标识',
  `lock_until`      DATETIME     DEFAULT NULL            COMMENT '锁到期时间',
  `version`         INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
  `error_msg`       TEXT         DEFAULT NULL            COMMENT '最后失败信息',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_status_type` (`status`, `task_type`),
  INDEX `idx_next_retry`  (`next_retry_at`),
  INDEX `idx_lock`        (`locked_by`, `lock_until`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='异步任务表';

-- ----------------------------------------------------------------------------
-- 4.12 导出任务表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `export_task` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id`      VARCHAR(64)  NOT NULL                COMMENT '任务唯一 ID（返回给前端轮询）',
  `user_id`      BIGINT       NOT NULL                COMMENT '用户 ID',
  `export_type`  VARCHAR(30)  NOT NULL                COMMENT 'diary_image/diary_pdf/diary_text/full_data',
  `biz_id`       BIGINT       DEFAULT NULL            COMMENT '业务 ID',
  `status`       TINYINT      NOT NULL DEFAULT 0      COMMENT '0排队 1生成中 2成功 3失败',
  `file_url`     VARCHAR(500) DEFAULT NULL            COMMENT '生成文件路径（OSS 私有）',
  `file_size`    INT          DEFAULT NULL            COMMENT '文件大小（字节）',
  `expire_at`    DATETIME     DEFAULT NULL            COMMENT '文件过期时间',
  `error_msg`    VARCHAR(500) DEFAULT NULL            COMMENT '失败原因',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_id`    (`task_id`),
  INDEX      `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='导出任务表';

-- ----------------------------------------------------------------------------
-- 4.13 内容审核工单表（无软删除）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `content_audit_task` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `source`           VARCHAR(30)  NOT NULL                COMMENT 'ai_output/media_check/user_report/manual',
  `biz_type`         VARCHAR(30)  NOT NULL                COMMENT 'chat_message/diary/diary_event/nickname/avatar/user',
  `biz_id`           BIGINT       NOT NULL                COMMENT '业务 ID',
  `risk_level`       TINYINT      DEFAULT NULL            COMMENT '风险等级 1低 2中 3高',
  `risk_label`       VARCHAR(50)  DEFAULT NULL            COMMENT '风险标签（微信 label）',
  `reason_code`      VARCHAR(30)  DEFAULT NULL            COMMENT '举报原因码',
  `description`      VARCHAR(500) DEFAULT NULL            COMMENT '用户补充说明',
  `reporter_user_id` BIGINT       DEFAULT NULL            COMMENT '举报人',
  `status`           TINYINT      NOT NULL DEFAULT 0      COMMENT '0待处理 1处理中 2已处理 3已忽略',
  `handle_action`    VARCHAR(30)  DEFAULT NULL            COMMENT 'pass/block/hide/delete_content/ban_user/warn_user',
  `handler_id`       BIGINT       DEFAULT NULL            COMMENT '处理人 admin_user.id',
  `handled_at`       DATETIME     DEFAULT NULL            COMMENT '处理时间',
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_status_source` (`status`, `source`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容审核工单表';

-- ----------------------------------------------------------------------------
-- 4.14 后台账号表
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `admin_user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`        VARCHAR(50)  NOT NULL                COMMENT '登录名',
  `password_hash`   VARCHAR(100) NOT NULL                COMMENT '密码哈希（BCrypt）',
  `real_name`       VARCHAR(50)  DEFAULT NULL            COMMENT '姓名',
  `role`            VARCHAR(30)  NOT NULL DEFAULT 'viewer' COMMENT 'super_admin/auditor/operator/viewer',
  `status`          TINYINT      NOT NULL DEFAULT 1      COMMENT '0禁用 1正常',
  `last_login_at`   DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  `last_login_ip`   VARCHAR(64)  DEFAULT NULL            COMMENT '最后登录 IP',
  `mfa_enabled`     TINYINT      NOT NULL DEFAULT 0      COMMENT '是否启用二次验证',
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         BIGINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台账号表';

-- ----------------------------------------------------------------------------
-- 4.15 后台审计日志表（合规要求：不做软删除、不物理删除，≥6 个月留存）
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `admin_audit_log` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `admin_id`        BIGINT        NOT NULL                COMMENT '操作人 admin_user.id',
  `admin_username`  VARCHAR(50)   NOT NULL                COMMENT '操作人登录名（冗余防删）',
  `action`          VARCHAR(50)   NOT NULL                COMMENT 'login/logout/create/update/delete/...',
  `target_type`     VARCHAR(30)   DEFAULT NULL            COMMENT '操作对象类型',
  `target_id`       VARCHAR(50)   DEFAULT NULL            COMMENT '操作对象主键',
  `before_snapshot` JSON          DEFAULT NULL            COMMENT '变更前快照（脱敏）',
  `after_snapshot`  JSON          DEFAULT NULL            COMMENT '变更后快照（脱敏）',
  `reason`          VARCHAR(200)  DEFAULT NULL            COMMENT '操作原因',
  `ip`              VARCHAR(64)   DEFAULT NULL            COMMENT '操作来源 IP',
  `user_agent`      VARCHAR(500)  DEFAULT NULL            COMMENT '操作来源 UA',
  `result`          TINYINT       NOT NULL DEFAULT 0      COMMENT '0成功 1失败',
  `err_code`        VARCHAR(30)   DEFAULT NULL            COMMENT '失败错误码',
  `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_admin_time` (`admin_id`, `created_at`),
  INDEX `idx_action`     (`action`),
  INDEX `idx_target`     (`target_type`, `target_id`),
  INDEX `idx_ip`         (`ip`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台审计日志表';
