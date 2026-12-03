package com.vessels.registry.api;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.service.VesselPhotoService;
import com.vessels.registry.service.VesselPhotoService.PhotoFile;
import com.vessels.registry.service.VesselService;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/vessels/{vesselId}/photos")
public class VesselPhotoApiController {

    private final VesselPhotoService photos;
    private final VesselService vessels;

    public VesselPhotoApiController(VesselPhotoService photos, VesselService vessels) {
        this.photos = photos;
        this.vessels = vessels;
    }

    /**
     * A photo with what the ML service saw on it. predictedTypeCode is null when the service
     * was down; imoOwner is the vessel that already has the detected IMO, if any.
     */
    public record PhotoResponse(
            Long id,
            String url,
            String originalName,
            OffsetDateTime uploadedAt,
            String predictedTypeCode,
            String predictedTypeName,
            BigDecimal predictedConfidence,
            String detectedImo,
            VesselResponse.Ref imoOwner) {
    }

    @GetMapping
    public List<PhotoResponse> list(@PathVariable Long vesselId) {
        vessels.getDetails(vesselId);
        List<VesselPhoto> list = photos.findByVessel(vesselId);
        Set<String> imos = list.stream()
                .map(VesselPhoto::getDetectedImo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, Vessel> owners = vessels.findByImos(imos);
        Map<String, String> typeNames = typeNames();
        return list.stream().map(p -> toResponse(vesselId, p, typeNames, owners)).toList();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoResponse> upload(@PathVariable Long vesselId,
                                                @RequestParam(name = "file", required = false) MultipartFile file) {
        VesselPhoto photo = photos.upload(vesselId, file);
        Map<String, Vessel> owners = photo.getDetectedImo() == null ? Map.of()
                : vessels.findByImos(Set.of(photo.getDetectedImo()));
        PhotoResponse body = toResponse(vesselId, photo, typeNames(), owners);
        return ResponseEntity.created(URI.create(body.url())).body(body);
    }

    @GetMapping("/{photoId}")
    public ResponseEntity<Resource> image(@PathVariable Long vesselId, @PathVariable Long photoId) {
        PhotoFile file = photos.load(vesselId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                .body(new FileSystemResource(file.path()));
    }

    @PostMapping("/{photoId}/apply-type")
    public VesselResponse applyType(@PathVariable Long vesselId, @PathVariable Long photoId) {
        photos.applyPredictedType(vesselId, photoId);
        return VesselResponse.from(vessels.getDetails(vesselId));
    }

    @PostMapping("/{photoId}/apply-imo")
    public VesselResponse applyImo(@PathVariable Long vesselId, @PathVariable Long photoId) {
        photos.applyDetectedImo(vesselId, photoId);
        return VesselResponse.from(vessels.getDetails(vesselId));
    }

    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> delete(@PathVariable Long vesselId, @PathVariable Long photoId) {
        photos.delete(vesselId, photoId);
        return ResponseEntity.noContent().build();
    }

    private Map<String, String> typeNames() {
        return vessels.findAllTypes().stream().collect(Collectors.toMap(VesselType::getCode, VesselType::getName));
    }

    private static PhotoResponse toResponse(Long vesselId, VesselPhoto p, Map<String, String> typeNames,
                                            Map<String, Vessel> owners) {
        String code = p.getPredictedTypeCode();
        Vessel owner = p.getDetectedImo() == null ? null : owners.get(p.getDetectedImo());
        return new PhotoResponse(
                p.getId(),
                "/api/vessels/" + vesselId + "/photos/" + p.getId(),
                p.getOriginalName(),
                p.getUploadedAt(),
                code,
                code == null ? null : typeNames.getOrDefault(code, code),
                p.getPredictedConfidence(),
                p.getDetectedImo(),
                owner == null ? null : new VesselResponse.Ref(owner.getId(), owner.getName()));
    }
}
