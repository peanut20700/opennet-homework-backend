package com.example.demo.repository;

import com.example.demo.exception.ErrorCode;
import com.example.demo.exception.CustomException;
import com.example.demo.mapper.PointsMapper;
import com.example.demo.model.dto.PointsRecord;
import org.apache.ibatis.exceptions.PersistenceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PointsRepository {

    @Autowired
    private PointsMapper pointsMapper;

    /**
     * Insert a points record and return the persisted row.
     */
    public PointsRecord insert(PointsRecord record) {
        try {
            pointsMapper.insert(record);
            if (record.getId() == null) {
                throw new CustomException(ErrorCode.DB_ERROR, "Failed to get generated record id");
            }
            return findById(record.getId())
                    .orElseThrow(() -> new CustomException(ErrorCode.DB_ERROR, "Inserted points record was not found"));
        } catch (DataAccessException | PersistenceException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to insert points record", ex);
        }
    }

    /**
     * Find a points record by id.
     */
    public Optional<PointsRecord> findById(Long id) {
        try {
            return Optional.ofNullable(pointsMapper.findById(id));
        } catch (DataAccessException | PersistenceException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to query points record", ex);
        }
    }

    /**
     * Sum all points for a user.
     */
    public long sumByUserId(String userId) {
        try {
            Long total = pointsMapper.sumByUserId(userId);
            return total == null ? 0L : total;
        } catch (DataAccessException | PersistenceException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to sum user points", ex);
        }
    }

    /**
     * Update the reason for a points record.
     */
    public int updateReason(Long id, String reason) {
        try {
            return pointsMapper.updateReason(id, reason);
        } catch (DataAccessException | PersistenceException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to update points reason", ex);
        }
    }

    /**
     * Delete all points records for a user.
     */
    public int deleteByUserId(String userId) {
        try {
            return pointsMapper.deleteByUserId(userId);
        } catch (DataAccessException | PersistenceException ex) {
            throw new CustomException(ErrorCode.DB_ERROR, "Failed to delete user points", ex);
        }
    }
}
