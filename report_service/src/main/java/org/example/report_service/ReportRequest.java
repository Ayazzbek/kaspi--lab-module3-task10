package org.example.report_service;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class ReportRequest {

    @NotNull(message = "Product IDs cannot be null")
    @NotEmpty(message = "Product IDs cannot be empty")
    private List<Long> productIds;

    private boolean includeDetails = false;

    public ReportRequest() {}

    public ReportRequest(List<Long> productIds) {
        this.productIds = productIds;
    }

    public List<Long> getProductIds() { return productIds; }
    public void setProductIds(List<Long> productIds) { this.productIds = productIds; }

    public boolean isIncludeDetails() { return includeDetails; }
    public void setIncludeDetails(boolean includeDetails) { this.includeDetails = includeDetails; }

    @Override
    public String toString() {
        return "ReportRequest{" +
                "productIds=" + productIds +
                ", includeDetails=" + includeDetails +
                '}';
    }
}