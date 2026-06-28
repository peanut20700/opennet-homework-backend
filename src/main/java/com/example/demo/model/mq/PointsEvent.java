package com.example.demo.model.mq;

import com.example.demo.model.dto.PointsRecord;
import lombok.Data;

import java.util.Date;
import java.util.UUID;

@Data
public class PointsEvent {
    private String eventId;
    private String eventType;
    private String userId;
    private Long amount;
    private String reason;
    private Long recordId;
    private Date eventTime;

    public static PointsEvent from(PointsRecord record) {
        PointsEvent event = new PointsEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType("POINTS_ADDED");
        event.setUserId(record.getUserId());
        event.setAmount(record.getAmount());
        event.setReason(record.getReason());
        event.setRecordId(record.getId());
        event.setEventTime(new Date());
        return event;
    }
}
