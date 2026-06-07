package cn.lingnan.photo.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API 限流注解。默认每秒 10 次请求。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    /** 时间窗口内最大请求次数 */
    int maxRequests() default 10;
    /** 时间窗口（秒） */
    int windowSeconds() default 1;
}
