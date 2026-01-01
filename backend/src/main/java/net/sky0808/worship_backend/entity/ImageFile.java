package net.sky0808.worship_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="image_file",
       uniqueConstraints = @UniqueConstraint(name="uk_hash", columnNames = {"sha256"}))
public class ImageFile {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, length=64, columnDefinition = "char(64)")
    private String sha256;

    @Column(name="original_name", nullable=false, length=255)
    private String originalName;

    @Column(name="mime_type", nullable=false, length=100)
    private String mimeType;

    @Column(name="file_ext", nullable=false, length=20)
    private String fileExt;

    @Column(name="file_size", nullable=false)
    private Long fileSize;

    @Column(name="stored_path", nullable=false, length=500)
    private String storedPath;

    @Column(name="created_at", insertable=false, updatable=false)
    private LocalDateTime createdAt;

    // getters/setters
    public Long getId() { return id; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public String getFileExt() { return fileExt; }
    public void setFileExt(String fileExt) { this.fileExt = fileExt; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getStoredPath() { return storedPath; }
    public void setStoredPath(String storedPath) { this.storedPath = storedPath; }
}
