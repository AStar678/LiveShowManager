package com.bjtu.homework.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@Aspect
@Component
public class ApiCacheAspect {
    private static final Map<String, CacheObj> CACHE = new ConcurrentHashMap<>();

    /**
     * 环绕通知，用于缓存API方法
     * @param point 切点
     * @param apiCache API缓存注解
     * @return 缓存的数据或方法的执行结果
     * @throws Throwable 异常
     */
    @Around("@annotation(apiCache)")
    public Object around(ProceedingJoinPoint point, ApiCache apiCache) throws Throwable {
        String key = point.getSignature().toLongString();
        long now = System.currentTimeMillis();

        if (CACHE.containsKey(key)) {
            CacheObj obj = CACHE.get(key);
            if (now < obj.expireAt) {
                return obj.data;
            }
        }

        Object result = point.proceed();
        CACHE.put(key, new CacheObj(result, now + apiCache.duration()));
        return result;
    }


    record CacheObj(Object data, long expireAt) {}
}
