package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.ml.MlClient;
import com.vessels.registry.repository.VesselPhotoRepository;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class VesselPhotoService {

    private final VesselRepository vessels;
    private final VesselPhotoRepository photos;
    private final VesselTypeRepository types;
    private final PhotoStorage storage;
    private final MlClient ml;

    public VesselPhotoService(VesselRepository vessels, VesselPhotoRepository photos, VesselTypeRepository types,
                              PhotoStorage storage, MlClient ml) {
        this.vessels = vessels;
        this.photos = photos;
        this.types = types;
        this.storage = storage;
        this.ml = ml;
    }

    public record PhotoFile(Path path, String contentType) {
    }

    @Transactional(readOnly = true)
    public List<VesselPhoto> findByVessel(Long vesselId) {
        return photos.findAllByVesselIdOrderByUploadedAtDesc(vesselId);
    }

    public VesselPhoto upload(Long vesselId, MultipartFile file) {
        Vessel vessel = vessels.findById(vesselId)
                .orElseThrow(() -> new NotFoundException("Судно с id " + vesselId + " не найдено"));
        if (file == null || file.isEmpty()) {
            throw new RuleViolationException("file", "Выберите файл");
        }
        String contentType = file.getContentType();
        if (!PhotoStorage.isSupported(contentType)) {
            throw new RuleViolationException("file", "Поддерживаются только JPEG, PNG и WebP");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать файл", e);
        }

        String name = storage.save(data, contentType);
        VesselPhoto photo = new VesselPhoto(vessel, name, shorten(file.getOriginalFilename()), contentType);
        ml.predict(data, name, contentType)
                .ifPresent(p -> photo.setPrediction(p.code(), p.confidence()));
        try {
            return photos.save(photo);
        } catch (RuntimeException e) {
            storage.delete(name);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public PhotoFile load(Long vesselId, Long photoId) {
        VesselPhoto photo = getPhoto(vesselId, photoId);
        return new PhotoFile(storage.resolve(photo.getFilePath()), photo.getContentType());
    }

    @Transactional
    public void delete(Long vesselId, Long photoId) {
        VesselPhoto photo = getPhoto(vesselId, photoId);
        photos.delete(photo);
        storage.deleteAfterCommit(List.of(photo.getFilePath()));
    }

    @Transactional
    public VesselType applyPredictedType(Long vesselId, Long photoId) {
        VesselPhoto photo = getPhoto(vesselId, photoId);
        String code = photo.getPredictedTypeCode();
        if (code == null) {
            throw new RuleViolationException(null, "Для этого фото нет предсказания модели");
        }
        VesselType type = types.findByCode(code)
                .orElseThrow(() -> new RuleViolationException(null, "В справочнике нет типа " + code));
        photo.getVessel().setType(type);
        return type;
    }

    @Transactional(readOnly = true)
    public String typeName(String code) {
        return types.findByCode(code).map(VesselType::getName).orElse(code);
    }

    private VesselPhoto getPhoto(Long vesselId, Long photoId) {
        return photos.findByIdAndVesselId(photoId, vesselId)
                .orElseThrow(() -> new NotFoundException("Фото не найдено"));
    }

    private static String shorten(String name) {
        if (name == null) {
            return null;
        }
        return name.length() <= 255 ? name : name.substring(name.length() - 255);
    }
}
