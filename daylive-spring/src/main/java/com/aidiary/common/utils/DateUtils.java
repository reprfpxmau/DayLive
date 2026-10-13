package com.aidiary.common.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 日期工具：核心是 04:00 日切规则（框架大纲 4.2 / 7.5）
 *
 * <p>日切规则：凌晨 00:00–04:00 的消息属于"前一天"（深夜记录场景）：
 * <pre>
 *   HH:mm >= 04:00  →  belong_date = 当天
 *   HH:mm <  04:00  →  belong_date = 前一天
 * </pre>
 * event_time 拼接（反向）：
 * <pre>
 *   HH:mm >= 04:00  →  event_time = belong_date + HH:mm
 *   HH:mm <  04:00  →  event_time = belong_date + 1 天 + HH:mm
 * </pre>
 */
public final class DateUtils {

    private DateUtils() {
    }

    /** 日切分界时间：凌晨 04:00（含）之后算新的一天 */
    public static final LocalTime DAY_SWITCH_TIME = LocalTime.of(4, 0);

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter HHMM_FMT = DateTimeFormatter.ofPattern("HH:mm");

    /**
     * 按 04:00 日切规则，把绝对时间映射为业务归属日期（belong_date）
     */
    public static LocalDate toBelongDate(LocalDateTime dateTime) {
        LocalDate date = dateTime.toLocalDate();
        return dateTime.toLocalTime().isBefore(DAY_SWITCH_TIME) ? date.minusDays(1) : date;
    }

    /**
     * 按 04:00 日切规则，把"日期 + 时刻"映射为业务归属日期
     */
    public static LocalDate toBelongDate(LocalDate date, LocalTime time) {
        return time.isBefore(DAY_SWITCH_TIME) ? date.minusDays(1) : date;
    }

    /**
     * event_time 拼接：根据事件时刻与所属 belong_date 推算绝对时间（见类注释规则）
     *
     * <p>无法确定时刻时应由调用方走 {@link #toEventDateFallback} 回填 event_date。
     */
    public static LocalDateTime toEventTime(LocalDate belongDate, LocalTime eventHhmm) {
        if (eventHhmm.isBefore(DAY_SWITCH_TIME)) {
            // 04:00 前属于"前一天"的深夜 → 日期部分 +1 天
            return LocalDateTime.of(belongDate.plusDays(1), eventHhmm);
        }
        return LocalDateTime.of(belongDate, eventHhmm);
    }

    /**
     * 事件时刻无法确定时的兜底：event_date 必须回填 belong_date（联合索引前缀字段，不允许为空）
     */
    public static LocalDate toEventDateFallback(LocalDate belongDate) {
        return belongDate;
    }

    // ---------------- 格式化 / 解析 ----------------

    public static String formatDate(LocalDate date) {
        return date == null ? null : date.format(DATE_FMT);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DATETIME_FMT);
    }

    /** 解析 yyyy-MM-dd，格式错误返回 null（由上层校验决定是否抛 40000） */
    public static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text, DATE_FMT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 解析 yyyy-MM-dd HH:mm:ss，格式错误返回 null */
    public static LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text, DATETIME_FMT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 解析 HH:mm，格式错误返回 null */
    public static LocalTime parseHhmm(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(text, HHMM_FMT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
