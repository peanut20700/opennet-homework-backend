package com.example.demo.model.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateReasonRequest {

    @NotNull(message = "reason cannot be null")
    @Size(max = 200, message = "reason must be <= 200 characters")
    private String reason;
}
