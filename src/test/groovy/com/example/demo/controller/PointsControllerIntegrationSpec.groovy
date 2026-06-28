package com.example.demo.controller

import com.example.demo.exception.CustomException
import com.example.demo.exception.ErrorCode
import com.example.demo.model.response.LeaderboardEntryResponse
import com.example.demo.model.response.PointsResponse
import com.example.demo.model.response.TotalPointsResponse
import com.example.demo.service.PointsService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.mockito.Mockito
import spock.lang.Specification

import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.eq
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(PointsController)
class PointsControllerIntegrationSpec extends Specification {

    @Autowired
    MockMvc mockMvc

    @MockBean
    PointsService pointsService

    def "POST /points returns created response"() {
        given:
        Mockito.when(pointsService.addPoints(any())).thenReturn(new PointsResponse(
                id: 1L,
                userId: "u1",
                amount: 100L,
                reason: "signup",
                createTime: new Date(0),
                updateTime: new Date(0)))

        expect:
        mockMvc.perform(post("/points")
                .contentType(MediaType.APPLICATION_JSON)
                .content('{"userId":"u1","amount":100,"reason":"signup"}'))
                .andExpect(status().isCreated())
                .andExpect(jsonPath('$.status').value(201))
                .andExpect(jsonPath('$.error').value(""))
                .andExpect(jsonPath('$.message').value(""))
                .andExpect(jsonPath('$.data.id').value(1))
                .andExpect(jsonPath('$.data.userId').value("u1"))
    }

    def "POST /points rejects null amount"() {
        expect:
        mockMvc.perform(post("/points")
                .contentType(MediaType.APPLICATION_JSON)
                .content('{"userId":"u1","reason":"signup"}'))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath('$.error').value("INVALID_PARAM"))
                .andExpect(jsonPath('$.data').doesNotExist())
    }

    def "GET /points/{userId} returns total"() {
        given:
        Mockito.when(pointsService.getTotal("u1")).thenReturn(new TotalPointsResponse(userId: "u1", total: 150L))

        expect:
        mockMvc.perform(get("/points/u1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value(200))
                .andExpect(jsonPath('$.data.total').value(150))
    }

    def "GET /points/{userId} accepts special characters now allowed by controller validation"() {
        given:
        Mockito.when(pointsService.getTotal("bad@id")).thenReturn(new TotalPointsResponse(userId: "bad@id", total: 0L))

        expect:
        mockMvc.perform(get("/points/bad@id"))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.data.userId').value("bad@id"))
    }

    def "GET /points/leaderboard returns ranked users"() {
        given:
        Mockito.when(pointsService.getLeaderboard()).thenReturn([
                new LeaderboardEntryResponse(userId: "u1", total: 950L),
                new LeaderboardEntryResponse(userId: "u2", total: 820L)
        ])

        expect:
        mockMvc.perform(get("/points/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value(200))
                .andExpect(jsonPath('$.data[0].userId').value("u1"))
                .andExpect(jsonPath('$.data[1].total').value(820))
    }

    def "PUT /points/{id} updates reason"() {
        given:
        Mockito.when(pointsService.updateReason(eq(1L), any())).thenReturn(true)

        expect:
        mockMvc.perform(put("/points/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content('{"reason":"fixed"}'))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value(200))
                .andExpect(jsonPath('$.data').value(true))
    }

    def "PUT /points/{id} rejects invalid id and reason"() {
        expect:
        mockMvc.perform(put("/points/0")
                .contentType(MediaType.APPLICATION_JSON)
                .content('{"reason":"bad\\nreason"}'))
                .andExpect(status().isBadRequest())
    }

    def "PUT /points/{id} maps service not found exception"() {
        given:
        Mockito.when(pointsService.updateReason(eq(404L), any()))
                .thenThrow(new CustomException(ErrorCode.RESOURCE_NOT_FOUND, "Points record not found"))

        expect:
        mockMvc.perform(put("/points/404")
                .contentType(MediaType.APPLICATION_JSON)
                .content('{"reason":"fixed"}'))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath('$.error').value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath('$.message').value("Points record not found"))
    }

    def "GET /points/{userId} maps service database exception"() {
        given:
        Mockito.when(pointsService.getTotal("u1"))
                .thenThrow(new CustomException(ErrorCode.DB_ERROR, "Failed to sum user points"))

        expect:
        mockMvc.perform(get("/points/u1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath('$.error').value("DB_ERROR"))
                .andExpect(jsonPath('$.message').value("Failed to sum user points"))
    }

    def "DELETE /points/{userId} returns no content"() {
        given:
        Mockito.when(pointsService.deletePoints("u1")).thenReturn(true)

        expect:
        mockMvc.perform(delete("/points/u1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath('$.status').value(200))
                .andExpect(jsonPath('$.error').value(""))
                .andExpect(jsonPath('$.message').value(""))
                .andExpect(jsonPath('$.data').value(true))
    }
}
