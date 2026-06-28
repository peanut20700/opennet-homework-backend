package com.example.demo.repository;

import com.example.demo.exception.ErrorCode;
import com.example.demo.exception.CustomException;
import com.example.demo.model.response.LeaderboardEntryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.time.Duration;

@Component
public class PointsCacheRepository {

    private static final Logger log = LoggerFactory.getLogger(PointsCacheRepository.class);
    private static final String TOTAL_KEY_PREFIX = "user:points:";
    private static final String LEADERBOARD_KEY = "user:points:leaderboard";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /**
     * Get cached total points for a user.
     */
    public Optional<Long> getTotal(String userId) {
        try {
            String value = redisTemplate.opsForValue().get(totalKey(userId));
            if (value == null) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(value));
        } catch (RuntimeException ex) {
            log.warn("Failed to read points cache for userId={}", userId, ex);
            return Optional.empty();
        }
    }

    /**
     * Cache total points only when the key does not already exist.
     */
    public void setTotalNxEx(String userId, long total, long ttlSeconds) {
        try {
            redisTemplate.opsForValue().setIfAbsent(totalKey(userId), Long.toString(total), Duration.ofSeconds(ttlSeconds));
        } catch (RuntimeException ex) {
            log.warn("Failed to write points cache for userId={}", userId, ex);
        }
    }

    /**
     * Delete cached total points for a user.
     */
    public void deleteTotal(String userId) {
        try {
            redisTemplate.delete(totalKey(userId));
        } catch (RuntimeException ex) {
            log.error("Failed to delete points cache for userId={}", userId, ex);
        }
    }

    /**
     * Increment a user's leaderboard score.
     */
    public void incrementLeaderboard(String userId, long amount) {
        try {
            redisTemplate.opsForZSet().incrementScore(LEADERBOARD_KEY, userId, amount);
        } catch (RuntimeException ex) {
            log.error("Failed to increment leaderboard for userId={}", userId, ex);
        }
    }

    /**
     * Remove a user from the leaderboard.
     */
    public void removeFromLeaderboard(String userId) {
        try {
            redisTemplate.opsForZSet().remove(LEADERBOARD_KEY, userId);
        } catch (RuntimeException ex) {
            log.error("Failed to remove leaderboard entry for userId={}", userId, ex);
        }
    }

    /**
     * Get top leaderboard entries.
     */
    public List<LeaderboardEntryResponse> getLeaderboard(int size) {
        try {
            Set<ZSetOperations.TypedTuple<String>> rows =
                    redisTemplate.opsForZSet().reverseRangeWithScores(LEADERBOARD_KEY, 0, size - 1L);
            List<LeaderboardEntryResponse> result = new ArrayList<>();
            if (rows == null) {
                return result;
            }
            for (ZSetOperations.TypedTuple<String> row : rows) {
                if (row.getValue() == null || row.getScore() == null) {
                    continue;
                }
                LeaderboardEntryResponse entry = new LeaderboardEntryResponse();
                entry.setUserId(row.getValue());
                entry.setTotal(row.getScore().longValue());
                result.add(entry);
            }
            return result;
        } catch (RuntimeException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to query leaderboard", ex);
        }
    }

    /**
     * Build the Redis key for cached total points.
     */
    private String totalKey(String userId) {
        return TOTAL_KEY_PREFIX + userId;
    }
}
