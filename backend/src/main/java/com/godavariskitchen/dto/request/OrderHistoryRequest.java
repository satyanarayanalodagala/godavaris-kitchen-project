package com.godavariskitchen.dto.request;

public class OrderHistoryRequest {

    private String status;

    public OrderHistoryRequest() {
    }

    public OrderHistoryRequest(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}