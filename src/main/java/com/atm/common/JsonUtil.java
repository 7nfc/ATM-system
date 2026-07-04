package com.atm.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;

/**
 * JSON工具类，提供全局统一的ObjectMapper配置
 * 配置包括：
 * 1. 空Bean不抛异常
 * 2. 忽略未知字段
 */
public class JsonUtil {
    // 全局统一的 ObjectMapper，配置通用序列化规则
    public static final ObjectMapper objectMapper = new ObjectMapper()
            .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false) // 当序列化空 Bean（无 getter 方法的对象）时，不抛出异常。
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false); // 反序列化时忽略 JSON 中存在但 Java 对象中不存在的字段。
}