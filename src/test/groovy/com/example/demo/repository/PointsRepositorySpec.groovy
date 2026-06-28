package com.example.demo.repository

import com.example.demo.exception.CustomException
import com.example.demo.exception.ErrorCode
import com.example.demo.mapper.PointsMapper
import com.example.demo.model.dto.PointsRecord
import org.apache.ibatis.exceptions.PersistenceException
import org.springframework.test.util.ReflectionTestUtils
import spock.lang.Specification

class PointsRepositorySpec extends Specification {

    PointsMapper pointsMapper = Mock()
    PointsRepository repository = new PointsRepository()

    def setup() {
        ReflectionTestUtils.setField(repository, "pointsMapper", pointsMapper)
    }

    def "insert returns record reloaded by generated id"() {
        given:
        def input = new PointsRecord(userId: "u1", amount: 100L, reason: "signup")
        def saved = new PointsRecord(id: 7L, userId: "u1", amount: 100L, reason: "signup")

        when:
        def result = repository.insert(input)

        then:
        1 * pointsMapper.insert(input) >> {
            input.id = 7L
            1
        }
        1 * pointsMapper.findById(7L) >> saved
        result == saved
    }

    def "insert throws DB_ERROR when generated id is missing"() {
        when:
        repository.insert(new PointsRecord(userId: "u1", amount: 100L, reason: "signup"))

        then:
        1 * pointsMapper.insert(_) >> 1
        0 * pointsMapper.findById(_)
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to get generated record id"
    }

    def "insert throws DB_ERROR when inserted row cannot be reloaded"() {
        given:
        def input = new PointsRecord(userId: "u1", amount: 100L, reason: "signup")

        when:
        repository.insert(input)

        then:
        1 * pointsMapper.insert(input) >> {
            input.id = 7L
            1
        }
        1 * pointsMapper.findById(7L) >> null
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Inserted points record was not found"
    }

    def "insert wraps mapper persistence exception"() {
        when:
        repository.insert(new PointsRecord(userId: "u1", amount: 100L, reason: "signup"))

        then:
        1 * pointsMapper.insert(_) >> { throw new PersistenceException("db down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to insert points record"
        ex.cause instanceof PersistenceException
    }

    def "findById returns optional record"() {
        given:
        def saved = new PointsRecord(id: 7L, userId: "u1", amount: 100L, reason: "signup")

        when:
        def result = repository.findById(7L)

        then:
        1 * pointsMapper.findById(7L) >> saved
        result == Optional.of(saved)
    }

    def "findById wraps mapper persistence exception"() {
        when:
        repository.findById(7L)

        then:
        1 * pointsMapper.findById(7L) >> { throw new PersistenceException("db down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to query points record"
    }

    def "sumByUserId converts null database total to zero"() {
        when:
        def result = repository.sumByUserId("u1")

        then:
        1 * pointsMapper.sumByUserId("u1") >> null
        result == 0L
    }

    def "sumByUserId wraps mapper persistence exception"() {
        when:
        repository.sumByUserId("u1")

        then:
        1 * pointsMapper.sumByUserId("u1") >> { throw new PersistenceException("db down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to sum user points"
    }

    def "updateReason and deleteByUserId delegate to mapper"() {
        when:
        def updateCount = repository.updateReason(7L, "fixed")
        def deleteCount = repository.deleteByUserId("u1")

        then:
        1 * pointsMapper.updateReason(7L, "fixed") >> 1
        1 * pointsMapper.deleteByUserId("u1") >> 2
        updateCount == 1
        deleteCount == 2
    }

    def "updateReason wraps mapper persistence exception"() {
        when:
        repository.updateReason(7L, "fixed")

        then:
        1 * pointsMapper.updateReason(7L, "fixed") >> { throw new PersistenceException("db down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to update points reason"
    }

    def "deleteByUserId wraps mapper persistence exception"() {
        when:
        repository.deleteByUserId("u1")

        then:
        1 * pointsMapper.deleteByUserId("u1") >> { throw new PersistenceException("db down") }
        def ex = thrown(CustomException)
        ex.errorCode == ErrorCode.DB_ERROR
        ex.message == "Failed to delete user points"
    }
}
