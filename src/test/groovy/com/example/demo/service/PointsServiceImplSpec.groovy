package com.example.demo.service

import com.example.demo.exception.ErrorCode
import com.example.demo.exception.CustomException
import com.example.demo.model.request.AddPointsRequest
import com.example.demo.model.response.LeaderboardEntryResponse
import com.example.demo.model.dto.PointsRecord
import com.example.demo.model.request.UpdateReasonRequest
import com.example.demo.mq.PointsEventProducer
import com.example.demo.repository.PointsCacheRepository
import com.example.demo.repository.PointsRepository
import org.springframework.test.util.ReflectionTestUtils
import spock.lang.Specification
import spock.lang.Unroll

class PointsServiceImplSpec extends Specification {

    PointsRepository pointsRepository = Mock()
    PointsCacheRepository pointsCacheRepository = Mock()
    PointsEventProducer pointsEventProducer = Mock()
    PointsServiceImpl service = new PointsServiceImpl()

    def setup() {
        ReflectionTestUtils.setField(service, "pointsRepository", pointsRepository)
        ReflectionTestUtils.setField(service, "pointsCacheRepository", pointsCacheRepository)
        ReflectionTestUtils.setField(service, "pointsEventProducer", pointsEventProducer)
        ReflectionTestUtils.setField(service, "pointsTtlSeconds", 600L)
    }

    @Unroll
    def "addPoints persists record, invalidates cache, increments leaderboard, and sends event for #userId"() {
        given:
        def request = addRequest(userId, amount, reason)
        def saved = record(1L, userId, amount, reason)

        when:
        def response = service.addPoints(request)

        then:
        1 * pointsRepository.insert({ it.userId == userId && it.amount == amount && it.reason == reason }) >> { PointsRecord input ->
            input.id = 1L
            saved
        }
        0 * pointsRepository.sumByUserId(_)
        1 * pointsCacheRepository.deleteTotal(userId)
        1 * pointsCacheRepository.incrementLeaderboard(userId, amount)
        1 * pointsEventProducer.sendEvent({ it.eventType == "POINTS_ADDED" && it.userId == userId && it.recordId == 1L })
        response.userId == userId
        response.amount == amount
        response.reason == reason

        where:
        userId   | amount        | reason
        "u1"     | 1L            | "purchase"
        "user_2" | -500L         | "refund"
        "a-b-c"  | 1_000_000L    | "max amount"
    }

    def "addPoints returns response when cache or mq best-effort operations fail"() {
        given:
        def request = addRequest("u1", 100L, "signup")
        def saved = record(1L, "u1", 100L, "signup")

        when:
        def response = service.addPoints(request)

        then:
        1 * pointsRepository.insert(_) >> saved
        0 * pointsRepository.sumByUserId(_)
        1 * pointsCacheRepository.incrementLeaderboard("u1", 100L) >> { throw new RuntimeException("redis down") }
        1 * pointsCacheRepository.deleteTotal("u1") >> { throw new RuntimeException("redis down") }
        1 * pointsEventProducer.sendEvent(_) >> { throw new RuntimeException("mq down") }
        response.id == 1L
        response.userId == "u1"
    }

    def "getTotal returns cached total without querying database"() {
        when:
        def response = service.getTotal("u1")

        then:
        1 * pointsCacheRepository.getTotal("u1") >> Optional.of(77L)
        0 * pointsRepository.sumByUserId(_)
        response.total == 77L
    }

    def "getTotal queries database and fills cache on miss"() {
        given:
        ReflectionTestUtils.setField(service, "pointsTtlSeconds", 300L)

        when:
        def response = service.getTotal("u1")

        then:
        1 * pointsCacheRepository.getTotal("u1") >> Optional.empty()
        1 * pointsRepository.sumByUserId("u1") >> 0L
        1 * pointsCacheRepository.setTotalNxEx("u1", 0L, 300L)
        response.total == 0L
    }

    def "getLeaderboard returns top users from cache repository"() {
        given:
        def rows = [leader("u1", 900L), leader("u2", 800L)]

        when:
        def result = service.getLeaderboard()

        then:
        1 * pointsCacheRepository.getLeaderboard(10) >> rows
        result == rows
    }

    def "updateReason updates only reason without touching points cache"() {
        given:
        def before = record(9L, "u1", 10L, "old")
        def request = new UpdateReasonRequest(reason: "new")

        when:
        def response = service.updateReason(9L, request)

        then:
        1 * pointsRepository.findById(9L) >> Optional.of(before)
        1 * pointsRepository.updateReason(9L, "new") >> 1
        0 * pointsCacheRepository.deleteTotal(_)
        0 * pointsCacheRepository.incrementLeaderboard(_, _)
        response
    }

    def "updateReason throws not found when record does not exist"() {
        when:
        service.updateReason(404L, new UpdateReasonRequest(reason: "new"))

        then:
        1 * pointsRepository.findById(404L) >> Optional.empty()
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.RESOURCE_NOT_FOUND
    }

    def "deletePoints deletes database records and clears Redis data"() {
        when:
        def result = service.deletePoints("u1")

        then:
        1 * pointsRepository.deleteByUserId("u1") >> 0
        1 * pointsCacheRepository.deleteTotal("u1")
        1 * pointsCacheRepository.removeFromLeaderboard("u1")
        result
    }

    def "deletePoints returns true when cache cleanup fails"() {
        when:
        def result = service.deletePoints("u1")

        then:
        1 * pointsRepository.deleteByUserId("u1") >> 2
        1 * pointsCacheRepository.deleteTotal("u1") >> { throw new RuntimeException("redis down") }
        1 * pointsCacheRepository.removeFromLeaderboard("u1") >> { throw new RuntimeException("redis down") }
        result
    }

    def "addPoints propagates repository failure and skips best-effort side effects"() {
        given:
        def request = addRequest("u1", 100L, "signup")

        when:
        service.addPoints(request)

        then:
        1 * pointsRepository.insert(_) >> { throw new CustomException(ErrorCode.DB_ERROR, "insert failed") }
        0 * pointsCacheRepository._
        0 * pointsEventProducer._
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
    }

    def "getTotal propagates repository failure on cache miss"() {
        when:
        service.getTotal("u1")

        then:
        1 * pointsCacheRepository.getTotal("u1") >> Optional.empty()
        1 * pointsRepository.sumByUserId("u1") >> { throw new CustomException(ErrorCode.DB_ERROR, "sum failed") }
        0 * pointsCacheRepository.setTotalNxEx(_, _, _)
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
    }

    def "updateReason propagates repository update failure"() {
        given:
        def request = new UpdateReasonRequest(reason: "new")

        when:
        service.updateReason(9L, request)

        then:
        1 * pointsRepository.findById(9L) >> Optional.of(record(9L, "u1", 10L, "old"))
        1 * pointsRepository.updateReason(9L, "new") >> { throw new CustomException(ErrorCode.DB_ERROR, "update failed") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
    }

    private static AddPointsRequest addRequest(String userId, Long amount, String reason) {
        new AddPointsRequest(userId: userId, amount: amount, reason: reason)
    }

    private static PointsRecord record(Long id, String userId, Long amount, String reason) {
        new PointsRecord(
                id: id,
                userId: userId,
                amount: amount,
                reason: reason,
                createTime: new Date(0),
                updateTime: new Date(0))
    }

    private static LeaderboardEntryResponse leader(String userId, Long total) {
        new LeaderboardEntryResponse(userId: userId, total: total)
    }
}
