package com.example.demo.mapper;

import com.example.demo.model.dto.PointsRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PointsMapper {

    int insert(PointsRecord record);

    PointsRecord findById(@Param("id") Long id);

    Long sumByUserId(@Param("userId") String userId);

    int updateReason(@Param("id") Long id, @Param("reason") String reason);

    int deleteByUserId(@Param("userId") String userId);
}
