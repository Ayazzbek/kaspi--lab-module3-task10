package org.example.delivery_service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class DeliveryResponseDTO {

    private Long id;
    private Long productId;
    private String address;
    private String recipientName;
    private String phoneNumber;
    private String status;
    private String trackingNumber;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate estimatedDeliveryDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate actualDeliveryDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private String message;
    private String specialInstructions;

    public DeliveryResponseDTO() {}

    public DeliveryResponseDTO(Long id, Long productId, String address, String status, String trackingNumber) {
        this.id = id;
        this.productId = productId;
        this.address = address;
        this.status = status;
        this.trackingNumber = trackingNumber;
        this.createdAt = LocalDateTime.now();
    }

    public static DeliveryResponseDTOBuilder builder() {
        return new DeliveryResponseDTOBuilder();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public LocalDate getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
    public void setEstimatedDeliveryDate(LocalDate estimatedDeliveryDate) { this.estimatedDeliveryDate = estimatedDeliveryDate; }

    public LocalDate getActualDeliveryDate() { return actualDeliveryDate; }
    public void setActualDeliveryDate(LocalDate actualDeliveryDate) { this.actualDeliveryDate = actualDeliveryDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSpecialInstructions() { return specialInstructions; }
    public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }

    public static class DeliveryResponseDTOBuilder {
        private Long id;
        private Long productId;
        private String address;
        private String recipientName;
        private String phoneNumber;
        private String status;
        private String trackingNumber;
        private LocalDate estimatedDeliveryDate;
        private LocalDate actualDeliveryDate;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String message;
        private String specialInstructions;

        public DeliveryResponseDTOBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public DeliveryResponseDTOBuilder productId(Long productId) {
            this.productId = productId;
            return this;
        }

        public DeliveryResponseDTOBuilder address(String address) {
            this.address = address;
            return this;
        }

        public DeliveryResponseDTOBuilder recipientName(String recipientName) {
            this.recipientName = recipientName;
            return this;
        }

        public DeliveryResponseDTOBuilder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public DeliveryResponseDTOBuilder status(String status) {
            this.status = status;
            return this;
        }

        public DeliveryResponseDTOBuilder trackingNumber(String trackingNumber) {
            this.trackingNumber = trackingNumber;
            return this;
        }

        public DeliveryResponseDTOBuilder estimatedDeliveryDate(LocalDate estimatedDeliveryDate) {
            this.estimatedDeliveryDate = estimatedDeliveryDate;
            return this;
        }

        public DeliveryResponseDTOBuilder actualDeliveryDate(LocalDate actualDeliveryDate) {
            this.actualDeliveryDate = actualDeliveryDate;
            return this;
        }

        public DeliveryResponseDTOBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public DeliveryResponseDTOBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public DeliveryResponseDTOBuilder message(String message) {
            this.message = message;
            return this;
        }

        public DeliveryResponseDTOBuilder specialInstructions(String specialInstructions) {
            this.specialInstructions = specialInstructions;
            return this;
        }

        public DeliveryResponseDTO build() {
            DeliveryResponseDTO dto = new DeliveryResponseDTO();
            dto.setId(this.id);
            dto.setProductId(this.productId);
            dto.setAddress(this.address);
            dto.setRecipientName(this.recipientName);
            dto.setPhoneNumber(this.phoneNumber);
            dto.setStatus(this.status);
            dto.setTrackingNumber(this.trackingNumber);
            dto.setEstimatedDeliveryDate(this.estimatedDeliveryDate);
            dto.setActualDeliveryDate(this.actualDeliveryDate);
            dto.setCreatedAt(this.createdAt);
            dto.setUpdatedAt(this.updatedAt);
            dto.setMessage(this.message);
            dto.setSpecialInstructions(this.specialInstructions);
            return dto;
        }
    }

    @Override
    public String toString() {
        return "DeliveryResponseDTO{" +
                "id=" + id +
                ", productId=" + productId +
                ", address='" + address + '\'' +
                ", recipientName='" + recipientName + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", status='" + status + '\'' +
                ", trackingNumber='" + trackingNumber + '\'' +
                ", estimatedDeliveryDate=" + estimatedDeliveryDate +
                ", actualDeliveryDate=" + actualDeliveryDate +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", message='" + message + '\'' +
                ", specialInstructions='" + specialInstructions + '\'' +
                '}';
    }
}