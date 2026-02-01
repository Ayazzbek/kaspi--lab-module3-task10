package org.example.report_service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportResponse {

    private String reportId;
    private LocalDateTime generatedAt;
    private int totalProducts;
    private int productsWithDelivery;
    private int productsWithoutDelivery;

    @JsonProperty("report_items")
    private List<ReportItem> reportItems;

    private Summary summary;

    public ReportResponse() {
        this.reportId = "REP-" + System.currentTimeMillis();
        this.generatedAt = LocalDateTime.now();
    }

    // Геттеры и сеттеры
    public String getReportId() { return reportId; }
    public void setReportId(String reportId) { this.reportId = reportId; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }

    public int getProductsWithDelivery() { return productsWithDelivery; }
    public void setProductsWithDelivery(int productsWithDelivery) { this.productsWithDelivery = productsWithDelivery; }

    public int getProductsWithoutDelivery() { return productsWithoutDelivery; }
    public void setProductsWithoutDelivery(int productsWithoutDelivery) { this.productsWithoutDelivery = productsWithoutDelivery; }

    public List<ReportItem> getReportItems() { return reportItems; }
    public void setReportItems(List<ReportItem> reportItems) { this.reportItems = reportItems; }

    public Summary getSummary() { return summary; }
    public void setSummary(Summary summary) { this.summary = summary; }

    // Вложенные классы

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReportItem {
        private Long productId;
        private String productName;
        private Double productPrice;
        private String deliveryStatus;
        private String trackingNumber;
        private String estimatedDelivery;
        private String actualDelivery;
        private boolean deliveryExists;
        private String errorMessage;

        // Конструкторы
        public ReportItem() {}

        public ReportItem(Long productId, String productName) {
            this.productId = productId;
            this.productName = productName;
            this.deliveryStatus = "NO_DELIVERY";
            this.deliveryExists = false;
        }

        // Геттеры и сеттеры
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public Double getProductPrice() { return productPrice; }
        public void setProductPrice(Double productPrice) { this.productPrice = productPrice; }

        public String getDeliveryStatus() { return deliveryStatus; }
        public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }

        public String getTrackingNumber() { return trackingNumber; }
        public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

        public String getEstimatedDelivery() { return estimatedDelivery; }
        public void setEstimatedDelivery(String estimatedDelivery) { this.estimatedDelivery = estimatedDelivery; }

        public String getActualDelivery() { return actualDelivery; }
        public void setActualDelivery(String actualDelivery) { this.actualDelivery = actualDelivery; }

        public boolean isDeliveryExists() { return deliveryExists; }
        public void setDeliveryExists(boolean deliveryExists) { this.deliveryExists = deliveryExists; }

        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Summary {
        private int totalItems;
        private int successfulItems;
        private int failedItems;
        private String processingTime;

        // Геттеры и сеттеры
        public int getTotalItems() { return totalItems; }
        public void setTotalItems(int totalItems) { this.totalItems = totalItems; }

        public int getSuccessfulItems() { return successfulItems; }
        public void setSuccessfulItems(int successfulItems) { this.successfulItems = successfulItems; }

        public int getFailedItems() { return failedItems; }
        public void setFailedItems(int failedItems) { this.failedItems = failedItems; }

        public String getProcessingTime() { return processingTime; }
        public void setProcessingTime(String processingTime) { this.processingTime = processingTime; }
    }

    @Override
    public String toString() {
        return "ReportResponse{" +
                "reportId='" + reportId + '\'' +
                ", generatedAt=" + generatedAt +
                ", totalProducts=" + totalProducts +
                ", productsWithDelivery=" + productsWithDelivery +
                ", productsWithoutDelivery=" + productsWithoutDelivery +
                ", reportItems=" + reportItems +
                ", summary=" + summary +
                '}';
    }
}