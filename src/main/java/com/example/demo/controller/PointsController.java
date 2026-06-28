package com.example.demo.controller;

import com.example.demo.model.request.AddPointsRequest;
import com.example.demo.model.response.ApiResponse;
import com.example.demo.model.response.LeaderboardEntryResponse;
import com.example.demo.model.response.PointsResponse;
import com.example.demo.model.response.TotalPointsResponse;
import com.example.demo.model.request.UpdateReasonRequest;
import com.example.demo.service.PointsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/points")
@Validated
public class PointsController {

    @Autowired
    private PointsService pointsService;

    /**
     * Get Leaderboard
     */
    @GetMapping("/leaderboard")
    public ApiResponse<List<LeaderboardEntryResponse>> getLeaderboard() {
        return ApiResponse.success(HttpStatus.OK.value(), pointsService.getLeaderboard());
    }

    /**
     * Add User Points
     */
    @PostMapping
    public ResponseEntity<ApiResponse<PointsResponse>> addPoints(@Valid @RequestBody AddPointsRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(HttpStatus.CREATED.value(), pointsService.addPoints(request)));
    }

    /**
     * Get Total Points
     */
    @GetMapping("/{userId}")
    public ApiResponse<TotalPointsResponse> getTotal(
            @PathVariable @NotBlank(message = "userId cannot be blank") String userId) {
        return ApiResponse.success(HttpStatus.OK.value(), pointsService.getTotal(userId));
    }

    /**
     * Update Reason
     */
    @PutMapping("/{id}")
    public ApiResponse<Boolean> updateReason(
            @PathVariable @Min(value = 1, message = "id must be >= 1") Long id,
            @Valid @RequestBody UpdateReasonRequest request) {
        return ApiResponse.success(HttpStatus.OK.value(), pointsService.updateReason(id, request));
    }

    /**
     * Delete User Points
     */
    @DeleteMapping("/{userId}")
    public ApiResponse<Boolean> deletePoints(
            @PathVariable @NotBlank(message = "userId cannot be blank") String userId) {
        return ApiResponse.success(HttpStatus.OK.value(), pointsService.deletePoints(userId));
    }
}
