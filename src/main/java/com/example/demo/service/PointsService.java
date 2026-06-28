package com.example.demo.service;

import com.example.demo.model.request.AddPointsRequest;
import com.example.demo.model.response.LeaderboardEntryResponse;
import com.example.demo.model.response.PointsResponse;
import com.example.demo.model.response.TotalPointsResponse;
import com.example.demo.model.request.UpdateReasonRequest;

import java.util.List;

public interface PointsService {

    /**
     * Add User Points
     */
    PointsResponse addPoints(AddPointsRequest request);

    /**
     * Get Total Points
     */
    TotalPointsResponse getTotal(String userId);

    /**
     * Get Leaderboard
     */
    List<LeaderboardEntryResponse> getLeaderboard();

    /**
     * Update Reason
     */
    Boolean updateReason(Long id, UpdateReasonRequest request);

    /**
     * Delete User Points
     */
    Boolean deletePoints(String userId);
}
