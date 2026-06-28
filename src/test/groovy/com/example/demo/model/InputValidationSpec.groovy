package com.example.demo.model

import com.example.demo.model.request.AddPointsRequest
import com.example.demo.model.request.UpdateReasonRequest
import jakarta.validation.Validation
import jakarta.validation.Validator
import spock.lang.Specification
import spock.lang.Unroll

class InputValidationSpec extends Specification {

    Validator validator = Validation.buildDefaultValidatorFactory().validator

    @Unroll
    def "AddPointsRequest userId '#userId' validity is #valid"() {
        given:
        def request = new AddPointsRequest(userId: userId, amount: 1L, reason: "ok")

        expect:
        validator.validate(request).empty == valid

        where:
        userId       | valid
        "user1"      | true
        "u_1-2"      | true
        "a" * 64     | true
        "user@name"  | true
        "user name"  | true
        ""           | false
        "   "        | false
        "a" * 65     | false
        null         | false
    }

    @Unroll
    def "AddPointsRequest amount #amount validity is #valid"() {
        given:
        def request = new AddPointsRequest(userId: "u1", amount: amount, reason: "ok")

        expect:
        validator.validate(request).empty == valid

        where:
        amount       | valid
        Long.MIN_VALUE | true
        1L           | true
        -1L          | true
        0L           | true
        1_000_000L   | true
        -1_000_000L  | true
        Long.MAX_VALUE | true
        null         | false
    }

    @Unroll
    def "AddPointsRequest reason '#reason' validity is #valid"() {
        given:
        def addRequest = new AddPointsRequest(userId: "u1", amount: 1L, reason: reason)

        expect:
        validator.validate(addRequest).empty == valid

        where:
        reason          | valid
        "buy"           | true
        "a" * 200       | true
        "hello\nworld"  | true
        "hello\rworld"  | true
        ""              | false
        "   "           | false
        "a" * 201       | false
        null            | false
    }

    @Unroll
    def "UpdateReasonRequest reason '#reason' validity is #valid"() {
        given:
        def request = new UpdateReasonRequest(reason: reason)

        expect:
        validator.validate(request).empty == valid

        where:
        reason          | valid
        "buy"           | true
        ""              | true
        "   "           | true
        "hello\nworld"  | true
        "a" * 200       | true
        "a" * 201       | false
        null            | false
    }
}
