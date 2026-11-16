-- V2: 补齐流式状态、事件删除来源、事件多来源
-- 1. 助手消息生成状态（0生成中/1完成/2失败/3已取消）
ALTER TABLE chat_message
    ADD COLUMN generate_status TINYINT NOT NULL DEFAULT 1
        COMMENT '生成状态 0生成中 1完成 2失败 3已取消（仅 assistant 有意义）'
        AFTER tokens;

-- 2. 事件删除来源（0未删/1删日记/2删消息/3重生成或编辑替换）
ALTER TABLE diary_event
    ADD COLUMN deleted_source TINYINT NOT NULL DEFAULT 0
        COMMENT '删除来源 0未删 1删日记 2删消息 3重生成或编辑替换'
        AFTER deleted;

-- 3. 事件完整来源轮次列表
ALTER TABLE diary_event
    ADD COLUMN source_turn_ids JSON DEFAULT NULL
        COMMENT '来源 turn_id 列表（多来源事件）'
        AFTER source_turn_id;

-- 4. 回填：日记已进回收站的，其事件来源一定是"删日记"
UPDATE diary_event e
    JOIN diary d ON e.diary_id = d.id
SET e.deleted_source = 1
WHERE e.deleted > 0
  AND d.deleted > 0;