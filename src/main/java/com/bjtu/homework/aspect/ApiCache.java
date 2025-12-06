package com.bjtu.homework.aspect;

import java.lang.annotation.*;


@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiCache {
    /**
     * 缓存持续时间，默认为60000毫秒（1分钟）
     */
    long duration() default 60000;
}
