package com.example.demo.model.response;

import lombok.Data;

@Data
public class ApiResponse<T> {
    private int status;
    private String error;
    private String message;
    private T data;

    public static <T> ApiResponse<T> success(int status, T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setStatus(status);
        response.setError("");
        response.setMessage("");
        response.setData(data);
        return response;
    }

    public static <T> ApiResponse<T> error(int status, String error, String message) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setStatus(status);
        response.setError(error);
        response.setMessage(message);
        response.setData(null);
        return response;
    }
}
