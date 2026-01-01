package net.sky0808.worship_backend.repo;

import net.sky0808.worship_backend.entity.ImageFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ImageFileRepo extends JpaRepository<ImageFile, Long> {
    Optional<ImageFile> findBySha256(String sha256);
}
