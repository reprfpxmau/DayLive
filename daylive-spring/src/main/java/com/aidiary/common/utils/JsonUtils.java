package com.aidiary.common.utils;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * JSON 工具：基于 Jackson 3（tools.jackson，Spring Boot 4 默认）的静态封装
 *
 * <p>序列化规则：
 * <ul>
 *   <li>未知字段忽略（Jackson 3 默认，兼容前后端"只加不减"演进）</li>
 *   <li>LocalDateTime / LocalDate 默认 ISO 格式输出（WRITE_DATES_AS_TIMESTAMPS 默认关闭）</li>
 *   <li>java.time 支持内置于 databind，无需再注册 JavaTimeModule</li>
 *   <li>失败不抛受检异常：写场景返回 null 并告警，避免污染业务日志</li>
 * </ul>
 */
@Slf4j
public final class JsonUtils {

    private JsonUtils() {
    }

    public static final ObjectMapper MAPPER = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // Jackson 3 中 WRITE_DATES_AS_TIMESTAMPS 已移至 DateTimeFeature 且默认关闭（ISO 格式输出），无需显式配置
            .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .build();

    /** 对象 → JSON 字符串；失败返回 null */
    public static String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            log.error("JSON 序列化失败, class={}", obj.getClass().getName(), e);
            return null;
        }
    }

    /** JSON → 指定类型；失败返回 null */
    public static <T> T parse(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            log.error("JSON 反序列化失败, target={}", clazz.getName(), e);
            return null;
        }
    }

    /** JSON → 复杂泛型类型（如 List&lt;Foo&gt;：parse(json, new TypeReference&lt;List&lt;Foo&gt;&gt;() {})）；失败返回 null */
    public static <T> T parse(String json, TypeReference<T> typeRef) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, typeRef);
        } catch (Exception e) {
            log.error("JSON 反序列化失败, type={}", typeRef.getType(), e);
            return null;
        }
    }

    /** JSON → List，失败返回空列表（遍历场景免判空） */
    public static <T> List<T> parseList(String json, Class<T> elementClass) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(json,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, elementClass));
        } catch (Exception e) {
            log.error("JSON 解析 List 失败, element={}", elementClass.getName(), e);
            return Collections.emptyList();
        }
    }

    /** JSON → Map&lt;String, Object&gt;，失败返回空 Map */
    public static Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            log.error("JSON 解析 Map 失败", e);
            return Collections.emptyMap();
        }
    }

    /** 严苛解析：失败直接抛出（用于 Kafka 回执等不允许静默失败的场景） */
    public static <T> T parseStrict(String json, Class<T> clazz) {
        try {
            return MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            throw new IllegalStateException("JSON 反序列化失败: " + e.getMessage(), e);
        }
    }
}
