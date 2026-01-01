package net.sky0808.worship_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_event",
       uniqueConstraints = @UniqueConstraint(name="uk_service", columnNames = {"service_date","service_type"}))
public class ServiceEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="service_date", nullable=false)
    private LocalDate serviceDate;

    @Column(name="service_type", nullable=false, length=50)
    private String serviceType;

    @Column(name="created_at", insertable=false, updatable=false)
    private LocalDateTime createdAt;

    // getters/setters
    public Long getId() { return id; }
    public LocalDate getServiceDate() { return serviceDate; }
    public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
}
