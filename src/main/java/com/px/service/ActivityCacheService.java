package com.px.service;

import com.px.vo.ActivityDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 活动详情缓存。
 *
 * 只缓存详情接口这一种热点读，列表接口带分页条件、排序方式和按登录用户的可见性过滤，
 * 每个查询组合都要一个 key，命中率低且 key 数量不可控，因此不做缓存。
 *
 * 缓存的 value 是活动在数据库里的快照，与登录用户相关的字段（signed、signTimeAvailable）
 * 一律不写入缓存，由 {@code ActivityServiceImpl} 每次按当前请求重新计算，
 * 避免把 A 用户的"已报名"状态返回给 B 用户。
 *
 * 缓存不可用时全部降级为查数据库，缓存只是加速手段，不能变成新的故障点。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityCacheService {

    /** 空值占位符：数据库查不到活动时写入，用于拦截缓存穿透 */
    private static final String NULL_VALUE = "null";

    private final StringRedisTemplate stringRedisTemplate;

    private final JsonMapper jsonMapper;

    /**
     * 缓存总开关。
     *
     * 压测对比时用：false 全部查库（测数据库基线），true 走缓存（测缓存收益）。
     * 平时保持 true，也可以用启动参数临时覆盖：--activity-cache.enabled=false
     */
    @Value("${activity-cache.enabled:true}")
    private boolean enabled;

    /** key 前缀，方便在 redis-cli 里按 pattern 查看和清理 */
    @Value("${activity-cache.key-prefix:cache:activity:detail:}")
    private String keyPrefix;

    /** 缓存基础过期时间（秒） */
    @Value("${activity-cache.ttl-seconds:1800}")
    private long ttlSeconds;

    /** 过期时间随机抖动上限（秒），避免同一批 key 同时失效造成缓存雪崩 */
    @Value("${activity-cache.jitter-seconds:300}")
    private long jitterSeconds;

    /** 空值占位符的过期时间（秒），必须比正常缓存短，活动真被创建后能尽快恢复 */
    @Value("${activity-cache.null-ttl-seconds:120}")
    private long nullTtlSeconds;

    /**
     * 缓存查询结果。
     *
     * MISS 表示"缓存里没有，需要查库"；NULL_HIT 表示"缓存里存的是空值占位符，
     * 说明数据库里确定没有这个活动"，调用方可以直接报活动不存在，不必再打数据库。
     */
    public enum CacheStatus {
        /** 命中，detail 有值 */
        HIT,
        /** 未命中，需要查数据库 */
        MISS,
        /** 命中空值占位符，活动确定不存在 */
        NULL_HIT
    }

    /**
     * 缓存查询结果载体。
     *
     * @param detail 命中的详情，非 HIT 时为 null
     * @param status 命中状态
     */
    public record CacheResult(ActivityDetailVO detail, CacheStatus status) {
    }

    /**
     * 读缓存。
     *
     * @param activityId 活动 ID
     * @return 缓存结果，任何异常都按未命中处理
     */
    public CacheResult getDetail(Long activityId) {
        if (!enabled || activityId == null) {
            return new CacheResult(null, CacheStatus.MISS);
        }
        try {
            String json = stringRedisTemplate.opsForValue().get(buildKey(activityId));
            if (json == null) {
                return new CacheResult(null, CacheStatus.MISS);
            }
            if (NULL_VALUE.equals(json)) {
                return new CacheResult(null, CacheStatus.NULL_HIT);
            }
            return new CacheResult(jsonMapper.readValue(json, ActivityDetailVO.class), CacheStatus.HIT);
        } catch (Exception e) {
            log.error("读取活动缓存失败，本次降级查库：activityId={}", activityId, e);
            return new CacheResult(null, CacheStatus.MISS);
        }
    }

    /**
     * 写缓存。
     *
     * 调用方必须先清掉与登录用户相关的字段，写入的应该只是数据库快照。
     *
     * @param detail 活动详情
     */
    public void putDetail(ActivityDetailVO detail) {
        if (!enabled || detail == null || detail.getId() == null) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(buildKey(detail.getId()),
                    jsonMapper.writeValueAsString(detail), nextTtl());
        } catch (Exception e) {
            log.error("写入活动缓存失败，忽略：activityId={}", detail.getId(), e);
        }
    }

    /**
     * 写入空值占位符，防止同一个不存在的活动被反复穿透到数据库。
     *
     * @param activityId 活动 ID
     */
    public void putNull(Long activityId) {
        if (!enabled || activityId == null) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(buildKey(activityId), NULL_VALUE,
                    Duration.ofSeconds(nullTtlSeconds));
        } catch (Exception e) {
            log.error("写入活动空值缓存失败，忽略：activityId={}", activityId, e);
        }
    }

    /**
     * 删除缓存。
     *
     * @param activityId 活动 ID
     */
    public void evict(Long activityId) {
        if (!enabled || activityId == null) {
            return;
        }
        try {
            stringRedisTemplate.delete(buildKey(activityId));
        } catch (Exception e) {
            log.error("删除活动缓存失败，忽略：activityId={}", activityId, e);
        }
    }

    /**
     * 事务提交后再删除缓存。
     *
     * 必须等数据库事务提交完再删：如果先删，并发请求可能在事务提交前读到旧数据并重新写回缓存，
     * 结果旧数据一直留到过期时间，这就是典型的"删了缓存还是脏数据"。
     * 事务回滚时不删除，缓存与数据库本来就还是一致的。
     *
     * @param activityId 活动 ID
     */
    public void evictAfterCommit(Long activityId) {
        if (!enabled || activityId == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evict(activityId);
                }
            });
            return;
        }
        // 不在事务里（理论上不会出现），直接删
        evict(activityId);
    }

    /**
     * 拼缓存 key。
     *
     * @param activityId 活动 ID
     * @return Redis key
     */
    private String buildKey(Long activityId) {
        return keyPrefix + activityId;
    }

    /**
     * 计算本次缓存的过期时间：基础时间 + 随机抖动。
     *
     * @return 过期时间
     */
    private Duration nextTtl() {
        long extra = jitterSeconds > 0 ? ThreadLocalRandom.current().nextLong(jitterSeconds) : 0;
        return Duration.ofSeconds(ttlSeconds + extra);
    }
}
