package com.example.demo.model.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class AddPointsRequest {

    @NotBlank(message = "userId cannot be blank")
    @Size(max = 64, message = "reason must be <= 64 characters")
    private String userId;

    @NotNull(message = "amount cannot be null")
    private Long amount;

    @NotBlank(message = "reason cannot be blank")
    @Size(max = 200, message = "reason must be <= 200 characters")
    private String reason;
}
