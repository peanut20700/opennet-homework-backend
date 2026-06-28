package com.example.demo.model.dto;

import lombok.Data;
import java.util.Date;

@Data
public class PointsRecord {
    private Long id;
    private String userId;
    private Long amount;
    private String reason;
    private Date createTime;
    private Date updateTime;
}
