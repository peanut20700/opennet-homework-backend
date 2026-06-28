package com.example.demo.model.response;

import com.example.demo.model.dto.PointsRecord;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.util.Date;

@Data
public class PointsResponse {
    private Long id;
    private String userId;
    private Long amount;
    private String reason;
    private Date createTime;

    private Date updateTime;

    public static PointsResponse from(PointsRecord record) {
        PointsResponse response = new PointsResponse();
        BeanUtils.copyProperties(record, response);
        return response;
    }
}
