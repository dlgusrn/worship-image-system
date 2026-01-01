package net.sky0808.worship_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="service_image",
       uniqueConstraints = @UniqueConstraint(name="uk_service_image", columnNames = {"service_id","image_id"}))
public class ServiceImage {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="service_id", nullable=false)
    private Long serviceId;

    @Column(name="image_id", nullable=false)
    private Long imageId;

    @Column(name="sort_order")
    private Integer sortOrder = 0;

    @Column(name="created_at", insertable=false, updatable=false)
    private LocalDateTime createdAt;

    // getters/setters
    public Long getId() { return id; }
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
