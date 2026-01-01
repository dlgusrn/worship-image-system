package net.sky0808.worship_backend.api;

import jakarta.transaction.Transactional;
import net.sky0808.worship_backend.entity.ImageFile;
import net.sky0808.worship_backend.entity.ServiceCurrent;
import net.sky0808.worship_backend.entity.ServiceEvent;
import net.sky0808.worship_backend.entity.ServiceImage;
import net.sky0808.worship_backend.repo.ImageFileRepo;
import net.sky0808.worship_backend.repo.ServiceCurrentRepo;
import net.sky0808.worship_backend.repo.ServiceEventRepo;
import net.sky0808.worship_backend.repo.ServiceImageRepo;
import net.sky0808.worship_backend.ws.ImageWsHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ImageController {

    @Value("${app.storageRoot}")
    private String storageRoot;

    private final ImageWsHandler ws;
    private final ServiceEventRepo serviceEventRepo;
    private final ImageFileRepo imageFileRepo;
    private final ServiceImageRepo serviceImageRepo;
    private final ServiceCurrentRepo serviceCurrentRepo;

    public ImageController(
            ImageWsHandler ws,
            ServiceEventRepo serviceEventRepo,
            ImageFileRepo imageFileRepo,
            ServiceImageRepo serviceImageRepo,
            ServiceCurrentRepo serviceCurrentRepo
    ) {
        this.ws = ws;
        this.serviceEventRepo = serviceEventRepo;
        this.imageFileRepo = imageFileRepo;
        this.serviceImageRepo = serviceImageRepo;
        this.serviceCurrentRepo = serviceCurrentRepo;
    }

    @PostMapping("/service/ensure")
    public Map<String, Object> ensureService(@RequestParam String date, @RequestParam String type) {
        var serviceDate = LocalDate.parse(date);

        ServiceEvent service = serviceEventRepo.findByServiceDateAndServiceType(serviceDate, type)
                .orElseGet(() -> {
                    ServiceEvent s = new ServiceEvent();
                    s.setServiceDate(serviceDate);
                    s.setServiceType(type);
                    return serviceEventRepo.save(s);
                });

        return Map.of("serviceId", service.getId());
    }

    @PostMapping(value = "/service/{serviceId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public Map<String, Object> upload(
            @PathVariable long serviceId,
            @RequestPart("file") MultipartFile file
    ) throws Exception {

        String original = file.getOriginalFilename() == null ? "unknown" : file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null) ext = "bin";
        ext = ext.toLowerCase(Locale.ROOT);

        String mime = file.getContentType() == null ? "application/octet-stream" : file.getContentType();

        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] bytes = file.getBytes();
        String sha256 = toHex(md.digest(bytes));

        String p1 = sha256.substring(0, 2);
        String p2 = sha256.substring(2, 4);
        Path dir = Paths.get(storageRoot, p1, p2);
        Files.createDirectories(dir);

        Path stored = dir.resolve(sha256 + "." + ext);

        boolean alreadyExists = Files.exists(stored);
        if (!alreadyExists) {
            Files.write(stored, bytes, StandardOpenOption.CREATE_NEW);
        }

        // image_file upsert
        ImageFile image = imageFileRepo.findBySha256(sha256).orElse(null);
        if (image == null) {
            ImageFile nf = new ImageFile();
            nf.setSha256(sha256);
            nf.setOriginalName(original);
            nf.setMimeType(mime);
            nf.setFileExt(ext);
            nf.setFileSize((long) bytes.length);
            nf.setStoredPath(stored.toString());

            try {
                image = imageFileRepo.save(nf);
            } catch (DataIntegrityViolationException e) {
                image = imageFileRepo.findBySha256(sha256).orElseThrow();
            }
        }

        // service_image link
        if (!serviceImageRepo.existsByServiceIdAndImageId(serviceId, image.getId())) {
            int nextSort = serviceImageRepo.findByServiceIdOrderBySortOrderAscIdAsc(serviceId).size() + 1;
            ServiceImage si = new ServiceImage();
            si.setServiceId(serviceId);
            si.setImageId(image.getId());
            si.setSortOrder(nextSort);
            serviceImageRepo.save(si);
        }

        ws.broadcast("{\"type\":\"IMAGE_ADDED\",\"serviceId\":" + serviceId +
                ",\"imageId\":" + image.getId() +
                ",\"sha256\":\"" + sha256 +
                "\",\"url\":\"/api/file/" + image.getId() + "\"}");

        // 업로드된 이미지를 현재 표시로 지정 + 태블릿 이동
        ServiceCurrent sc = serviceCurrentRepo.findById(serviceId).orElse(null);
        if (sc == null) {
            sc = new ServiceCurrent();
            sc.setServiceId(serviceId);
        }
        sc.setImageId(image.getId());
        serviceCurrentRepo.save(sc);

        ws.broadcast("{\"type\":\"SHOW_IMAGE\",\"serviceId\":" + serviceId + ",\"imageId\":" + image.getId() + "}");

        return Map.of(
                "ok", true,
                "imageId", image.getId(),
                "sha256", sha256,
                "url", "/api/file/" + image.getId(),
                "storedPath", stored.toString(),
                "deduped", alreadyExists
        );
    }

    @GetMapping("/service/{serviceId}/images")
    public List<Map<String, Object>> list(@PathVariable long serviceId) {
        List<ServiceImage> links = serviceImageRepo.findByServiceIdOrderBySortOrderAscIdAsc(serviceId);
        if (links.isEmpty()) return List.of();

        List<Long> imageIds = links.stream().map(ServiceImage::getImageId).toList();
        Map<Long, ImageFile> imageMap = new HashMap<>();
        for (ImageFile f : imageFileRepo.findAllById(imageIds)) {
            imageMap.put(f.getId(), f);
        }

        List<Map<String, Object>> out = new ArrayList<>();
        for (ServiceImage si : links) {
            ImageFile f = imageMap.get(si.getImageId());
            if (f == null) continue;
            out.add(Map.of(
                    "imageId", f.getId(),
                    "sortOrder", si.getSortOrder() == null ? 0 : si.getSortOrder(),
                    "originalName", f.getOriginalName(),
                    "mimeType", f.getMimeType(),
                    "fileExt", f.getFileExt(),
                    "fileSize", f.getFileSize(),
                    "sha256", f.getSha256(),
                    "url", "/api/file/" + f.getId()
            ));
        }
        return out;
    }

    @GetMapping("/file/{imageId}")
    public ResponseEntity<Resource> file(@PathVariable long imageId) throws Exception {
        ImageFile f = imageFileRepo.findById(imageId).orElseThrow();
        Path p = Paths.get(f.getStoredPath());
        if (!Files.exists(p)) return ResponseEntity.notFound().build();

        Resource res = new FileSystemResource(p);

        MediaType mt;
        try {
            mt = MediaType.parseMediaType(f.getMimeType());
        } catch (Exception e) {
            mt = MediaType.APPLICATION_OCTET_STREAM;
        }

        return ResponseEntity.ok()
                .contentType(mt)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .body(res);
    }

    @PostMapping("/service/{serviceId}/show")
    public Map<String, Object> show(@PathVariable long serviceId, @RequestParam long imageId) {
        ServiceCurrent sc = serviceCurrentRepo.findById(serviceId).orElse(null);
        if (sc == null) {
            sc = new ServiceCurrent();
            sc.setServiceId(serviceId);
        }
        sc.setImageId(imageId);
        serviceCurrentRepo.save(sc);

        ws.broadcast("{\"type\":\"SHOW_IMAGE\",\"serviceId\":" + serviceId + ",\"imageId\":" + imageId + "}");
        return Map.of("ok", true);
    }

    // 6) 현재 표시중인 이미지 조회(앱이 늦게 켜져도 동기화 가능)
    @GetMapping("/service/{serviceId}/current")
    public Map<String, Object> current(@PathVariable long serviceId) {
        ServiceCurrent sc = serviceCurrentRepo.findById(serviceId).orElse(null);
        if (sc == null) {
            return Map.of("serviceId", serviceId, "imageId", 0);
        }
        return Map.of("serviceId", serviceId, "imageId", sc.getImageId());
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte v : b) sb.append(String.format("%02x", v));
        return sb.toString();
    }
}