package net.sky0808.worship_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="service_current")
public class ServiceCurrent {

    @Id
    @Column(name="service_id")
    private Long serviceId;

    @Column(name="image_id", nullable=false)
    private Long imageId;

    @Column(name="updated_at", insertable=false, updatable=false)
    private LocalDateTime updatedAt;

    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public Long getImageId() { return imageId; }
    public void setImageId(Long imageId) { this.imageId = imageId; }
}
