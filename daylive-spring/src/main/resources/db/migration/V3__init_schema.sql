-- V3: 事件允许在日记生成前存在
-- 增量事件抽取发生在“当天日记可能还没生成”的时刻，因此 diary_id 必须允许为空；
-- 日记生成后再按 user_id + event_date 重算并回填归属。
ALTER TABLE diary_event
    MODIFY COLUMN diary_id BIGINT NULL COMMENT '日记 ID（日记未生成时为空）';