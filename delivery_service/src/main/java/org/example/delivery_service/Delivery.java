package org.example.delivery_service;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Table("deliveries")
public class Delivery {

    @Id
    private Long id;

    @Column("product_id")
    private Long productId;

    private String address;

    @Column("recipient_name")
    private String recipientName;

    @Column("phone_number")
    private String phoneNumber;

    private String status = "PENDING";

    @Column("tracking_number")
    private String trackingNumber;

    @Column("estimated_delivery_date")
    private LocalDate estimatedDeliveryDate;

    @Column("actual_delivery_date")
    private LocalDate actualDeliveryDate;

    @Column("created_at")
    private LocalDateTime createdAt;

    @Column("updated_at")
    private LocalDateTime updatedAt;

    public Delivery() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.estimatedDeliveryDate = LocalDate.now().plusDays(3);
        this.trackingNumber = generateTrackingNumber();
    }

    public Delivery(Long productId, String address) {
        this();
        this.productId = productId;
        this.address = address;
    }

    public Delivery(Long productId, String address, String recipientName, String phoneNumber) {
        this(productId, address);
        this.recipientName = recipientName;
        this.phoneNumber = phoneNumber;
    }

    private String generateTrackingNumber() {
        return "TRK" + System.currentTimeMillis() +
                (int)(Math.random() * 1000);
    }

    public void markAsShipped() {
        this.status = "SHIPPED";
        this.updatedAt = LocalDateTime.now();
    }

    public void markAsDelivered() {
        this.status = "DELIVERED";
        this.actualDeliveryDate = LocalDate.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = "CANCELLED";
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getAddress() { return address; }
    public void setAddress(String address) {
        this.address = address;
        this.updatedAt = LocalDateTime.now();
    }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
        this.updatedAt = LocalDateTime.now();
    }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.updatedAt = LocalDateTime.now();
    }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDate getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
    public void setEstimatedDeliveryDate(LocalDate estimatedDeliveryDate) {
        this.estimatedDeliveryDate = estimatedDeliveryDate;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDate getActualDeliveryDate() { return actualDeliveryDate; }
    public void setActualDeliveryDate(LocalDate actualDeliveryDate) {
        this.actualDeliveryDate = actualDeliveryDate;
        this.updatedAt = LocalDateTime.now();
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return "Delivery{" +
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
                '}';
    }
}