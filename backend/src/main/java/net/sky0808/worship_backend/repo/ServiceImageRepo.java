package net.sky0808.worship_backend.repo;

import net.sky0808.worship_backend.entity.ServiceImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceImageRepo extends JpaRepository<ServiceImage, Long> {
    boolean existsByServiceIdAndImageId(Long serviceId, Long imageId);
    List<ServiceImage> findByServiceIdOrderBySortOrderAscIdAsc(Long serviceId);
}
