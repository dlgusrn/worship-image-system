package net.sky0808.worship_backend.repo;

import net.sky0808.worship_backend.entity.ServiceEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface ServiceEventRepo extends JpaRepository<ServiceEvent, Long> {
    Optional<ServiceEvent> findByServiceDateAndServiceType(LocalDate serviceDate, String serviceType);
}
