package com.example.demo.exception

import jakarta.validation.ConstraintViolationException
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.ObjectError
import org.springframework.web.bind.MethodArgumentNotValidException
import spock.lang.Specification
import spock.lang.Unroll

class GlobalExceptionHandlerSpec extends Specification {

    GlobalExceptionHandler handler = new GlobalExceptionHandler()
    MockHttpServletRequest request = new MockHttpServletRequest("GET", "/points/u1")

    @Unroll
    def "PointsException #errorCode maps to HTTP #status"() {
        when:
        def response = handler.handlePointsException(new CustomException(errorCode, "clean message"), request)

        then:
        response.statusCode.value() == status
        response.body.status == status
        response.body.error == errorCode.name()
        response.body.message == "clean message"
        response.body.data == null

        where:
        errorCode                    | status
        ErrorCode.INVALID_PARAM      | 400
        ErrorCode.RESOURCE_NOT_FOUND | 404
        ErrorCode.DB_ERROR           | 503
        ErrorCode.CACHE_ERROR        | 500
        ErrorCode.INTERNAL_ERROR     | 500
    }

    def "MethodArgumentNotValidException joins validation messages"() {
        given:
        def bindingResult = new BeanPropertyBindingResult(new Object(), "request")
        bindingResult.addError(new ObjectError("request", "amount cannot be null"))
        bindingResult.addError(new ObjectError("request", "reason cannot be blank"))
        def ex = new MethodArgumentNotValidException(null, bindingResult)

        when:
        def response = handler.handleValidation(ex, request)

        then:
        response.statusCode.value() == 400
        response.body.error == "INVALID_PARAM"
        response.body.message == "amount cannot be null, reason cannot be blank"
        response.body.data == null
    }

    def "ConstraintViolationException maps to INVALID_PARAM"() {
        when:
        def response = handler.handleConstraintViolation(new ConstraintViolationException("bad field", [] as Set), request)

        then:
        response.statusCode.value() == 400
        response.body.error == "INVALID_PARAM"
        response.body.data == null
    }

    def "not found handler returns safe resource not found body"() {
        when:
        def response = handler.handleNotFound(request)

        then:
        response.statusCode.value() == 404
        response.body.error == "RESOURCE_NOT_FOUND"
        response.body.message == "Resource not found"
        response.body.data == null
    }

    def "generic Exception maps to safe INTERNAL_ERROR body"() {
        when:
        def response = handler.handleGeneral(new RuntimeException("select * from secret_table"), request)

        then:
        response.statusCode.value() == 500
        response.body.error == "INTERNAL_ERROR"
        response.body.message == "An unexpected error occurred"
        !response.body.message.contains("secret_table")
    }
}
