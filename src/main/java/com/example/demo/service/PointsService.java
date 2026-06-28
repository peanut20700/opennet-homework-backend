package com.example.demo.service;

import com.example.demo.model.request.AddPointsRequest;
import com.example.demo.model.response.LeaderboardEntryResponse;
import com.example.demo.model.response.PointsResponse;
import com.example.demo.model.response.TotalPointsResponse;
import com.example.demo.model.request.UpdateReasonRequest;

import java.util.List;

public interface PointsService {
    PointsResponse addPoints(AddPointsRequest request);

    TotalPointsResponse getTotal(String userId);

    List<LeaderboardEntryResponse> getLeaderboard();

    Boolean updateReason(Long id, UpdateReasonRequest request);

    Boolean deletePoints(String userId);
}
