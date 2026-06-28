package com.example.demo.repository

import com.example.demo.exception.ErrorCode
import com.example.demo.exception.CustomException
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.core.ValueOperations
import org.springframework.data.redis.core.ZSetOperations
import org.springframework.test.util.ReflectionTestUtils
import spock.lang.Specification
import spock.lang.Unroll

import java.time.Duration

class PointsCacheRepositorySpec extends Specification {

    RedisTemplate<String, String> redisTemplate = Mock()
    ValueOperations<String, String> valueOperations = Mock()
    ZSetOperations<String, String> zSetOperations = Mock()
    PointsCacheRepository repository = new PointsCacheRepository()

    def setup() {
        ReflectionTestUtils.setField(repository, "redisTemplate", redisTemplate)
    }

    def "getTotal returns cached total"() {
        when:
        def result = repository.getTotal("u1")

        then:
        1 * redisTemplate.opsForValue() >> valueOperations
        1 * valueOperations.get("user:points:u1") >> "42"
        result == Optional.of(42L)
    }

    def "getTotal returns empty when Redis misses or fails"() {
        when:
        def result = repository.getTotal("u1")

        then:
        1 * redisTemplate.opsForValue() >> { throw new RuntimeException("redis down") }
        result.empty
    }

    def "getTotal returns empty when Redis has no value"() {
        when:
        def result = repository.getTotal("u1")

        then:
        1 * redisTemplate.opsForValue() >> valueOperations
        1 * valueOperations.get("user:points:u1") >> null
        result.empty
    }

    def "getTotal returns empty when cached value is malformed"() {
        when:
        def result = repository.getTotal("u1")

        then:
        1 * redisTemplate.opsForValue() >> valueOperations
        1 * valueOperations.get("user:points:u1") >> "not-a-number"
        result.empty
    }

    def "setTotalNxEx ignores Redis failures"() {
        when:
        repository.setTotalNxEx("u1", 99L, 300L)

        then:
        1 * redisTemplate.opsForValue() >> { throw new RuntimeException("redis down") }
        noExceptionThrown()
    }

    def "deleteTotal ignores Redis failures"() {
        when:
        repository.deleteTotal("u1")

        then:
        1 * redisTemplate.delete("user:points:u1") >> { throw new RuntimeException("redis down") }
        noExceptionThrown()
    }

    def "leaderboard write operations ignore Redis failures"() {
        when:
        repository.incrementLeaderboard("u1", 100L)
        repository.removeFromLeaderboard("u1")

        then:
        2 * redisTemplate.opsForZSet() >> zSetOperations
        1 * zSetOperations.incrementScore("user:points:leaderboard", "u1", 100D) >> { throw new RuntimeException("redis down") }
        1 * zSetOperations.remove("user:points:leaderboard", "u1") >> { throw new RuntimeException("redis down") }
        noExceptionThrown()
    }

    def "getLeaderboard returns empty list when Redis returns null"() {
        when:
        def result = repository.getLeaderboard(10)

        then:
        1 * redisTemplate.opsForZSet() >> zSetOperations
        1 * zSetOperations.reverseRangeWithScores("user:points:leaderboard", 0, 9) >> null
        result.empty
    }

    @Unroll
    def "setTotalNxEx uses configured ttl #ttl"() {
        when:
        repository.setTotalNxEx("u1", 99L, ttl)

        then:
        1 * redisTemplate.opsForValue() >> valueOperations
        1 * valueOperations.setIfAbsent("user:points:u1", "99", Duration.ofSeconds(ttl))

        where:
        ttl << [300L, 600L, 3600L]
    }

    def "deleteTotal removes user cache key"() {
        when:
        repository.deleteTotal("u1")

        then:
        1 * redisTemplate.delete("user:points:u1")
    }

    def "leaderboard increment and remove use sorted set key"() {
        when:
        repository.incrementLeaderboard("u1", 100L)
        repository.removeFromLeaderboard("u1")

        then:
        2 * redisTemplate.opsForZSet() >> zSetOperations
        1 * zSetOperations.incrementScore("user:points:leaderboard", "u1", 100D)
        1 * zSetOperations.remove("user:points:leaderboard", "u1")
    }

    def "getLeaderboard maps reverse range scores in order"() {
        given:
        def first = Stub(ZSetOperations.TypedTuple) {
            getValue() >> "u1"
            getScore() >> 950D
        }
        def second = Stub(ZSetOperations.TypedTuple) {
            getValue() >> "u2"
            getScore() >> 820D
        }

        when:
        def result = repository.getLeaderboard(10)

        then:
        1 * redisTemplate.opsForZSet() >> zSetOperations
        1 * zSetOperations.reverseRangeWithScores("user:points:leaderboard", 0, 9) >> ([first, second] as LinkedHashSet)
        result*.userId == ["u1", "u2"]
        result*.total == [950L, 820L]
    }

    def "getLeaderboard raises DB_ERROR when Redis fails"() {
        when:
        repository.getLeaderboard(10)

        then:
        1 * redisTemplate.opsForZSet() >> { throw new RuntimeException("redis down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
    }
}
