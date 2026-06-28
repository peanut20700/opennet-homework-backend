package com.example.demo.service;

import com.example.demo.exception.ErrorCode;
import com.example.demo.exception.CustomException;
import com.example.demo.model.request.AddPointsRequest;
import com.example.demo.model.response.LeaderboardEntryResponse;
import com.example.demo.model.mq.PointsEvent;
import com.example.demo.model.dto.PointsRecord;
import com.example.demo.model.response.PointsResponse;
import com.example.demo.model.response.TotalPointsResponse;
import com.example.demo.model.request.UpdateReasonRequest;
import com.example.demo.mq.PointsEventProducer;
import com.example.demo.repository.PointsCacheRepository;
import com.example.demo.repository.PointsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PointsServiceImpl implements PointsService {

    private static final Logger log = LoggerFactory.getLogger(PointsServiceImpl.class);
    private static final int LEADERBOARD_SIZE = 10;

    @Autowired
    private PointsRepository pointsRepository;

    @Autowired
    private PointsCacheRepository pointsCacheRepository;

    @Autowired
    private PointsEventProducer pointsEventProducer;

    @Value("${app.cache.points-ttl-seconds}")
    private long pointsTtlSeconds;

    @Override
    @Transactional
    public PointsResponse addPoints(AddPointsRequest request) {
        PointsRecord record = new PointsRecord();
        record.setUserId(request.getUserId());
        record.setAmount(request.getAmount());
        record.setReason(request.getReason());

        PointsRecord insert = pointsRepository.insert(record);

        afterCommit(() -> {
            runBestEffort(() -> pointsCacheRepository.incrementLeaderboard(request.getUserId(), request.getAmount()), "increment leaderboard");
            runBestEffort(() -> pointsCacheRepository.deleteTotal(request.getUserId()), "delete points cache");
            runBestEffort(() -> pointsEventProducer.sendEvent(PointsEvent.from(record)), "send points event");
        });

        return PointsResponse.from(insert);
    }

    @Override
    @Transactional(readOnly = true)
    public TotalPointsResponse getTotal(String userId) {
        Long total = pointsCacheRepository.getTotal(userId).orElseGet(() -> {
            long dbTotal = pointsRepository.sumByUserId(userId);
            pointsCacheRepository.setTotalNxEx(userId, dbTotal, pointsTtlSeconds);
            return dbTotal;
        });

        TotalPointsResponse response = new TotalPointsResponse();
        response.setUserId(userId);
        response.setTotal(total);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getLeaderboard() {
        return pointsCacheRepository.getLeaderboard(LEADERBOARD_SIZE);
    }

    @Override
    @Transactional
    public Boolean updateReason(Long id, UpdateReasonRequest request) {
        pointsRepository.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND, "Points record not found"));

        pointsRepository.updateReason(id, request.getReason());
        return true;
    }

    @Override
    @Transactional
    public Boolean deletePoints(String userId) {
        pointsRepository.deleteByUserId(userId);
        afterCommit(() -> {
            runBestEffort(() -> pointsCacheRepository.deleteTotal(userId), "delete points cache");
            runBestEffort(() -> pointsCacheRepository.removeFromLeaderboard(userId), "remove leaderboard entry");
        });
        return true;
    }

    /**
     * Run non-critical side effects without failing the main business flow
     */
    private void runBestEffort(Runnable action, String actionName) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            log.error("Best-effort operation failed: {}", actionName, ex);
        }
    }

    /**
     * Execute side effects only after the database transaction commits successfully
     */
    private void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
