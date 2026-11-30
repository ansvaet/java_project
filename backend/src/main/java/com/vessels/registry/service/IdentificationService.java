package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.ml.MlClient;
import com.vessels.registry.ml.MlClient.ImoResult;
import com.vessels.registry.ml.MlClient.Prediction;
import com.vessels.registry.repository.VesselTypeRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class IdentificationService {

    private final MlClient ml;
    private final VesselService vessels;
    private final VesselTypeRepository types;

    public IdentificationService(MlClient ml, VesselService vessels, VesselTypeRepository types) {
        this.ml = ml;
        this.vessels = vessels;
        this.types = types;
    }

    public record Result(String imo, Vessel vessel, String typeCode, String typeName, BigDecimal confidence,
                         boolean mlAvailable) {
    }

    public Result identify(MultipartFile file) {
        UploadedImage image = UploadedImage.from(file);
        Optional<ImoResult> imoResult = ml.recognizeImo(image.data(), image.filename(), image.contentType());
        Optional<Prediction> prediction = ml.predict(image.data(), image.filename(), image.contentType());

        String imo = imoResult.map(ImoResult::imo).orElse(null);
        Vessel vessel = imo == null ? null : vessels.findByImo(imo).orElse(null);
        String typeCode = prediction.map(Prediction::code).orElse(null);
        String typeName = typeCode == null ? null : types.findByCode(typeCode).map(VesselType::getName).orElse(typeCode);
        BigDecimal confidence = prediction.map(Prediction::confidence).orElse(null);
        boolean mlAvailable = imoResult.isPresent() || prediction.isPresent();
        return new Result(imo, vessel, typeCode, typeName, confidence, mlAvailable);
    }
}
