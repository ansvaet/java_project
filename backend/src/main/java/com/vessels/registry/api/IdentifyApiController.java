package com.vessels.registry.api;

import com.vessels.registry.service.IdentificationService;
import com.vessels.registry.service.IdentificationService.Result;
import java.math.BigDecimal;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Search by photo: the photo is checked by the ML service and is not saved. */
@RestController
@RequestMapping("/api/identify")
public class IdentifyApiController {

    private final IdentificationService identification;

    public IdentifyApiController(IdentificationService identification) {
        this.identification = identification;
    }

    /** vessel is set when the IMO read from the photo belongs to a vessel in the registry. */
    public record IdentifyResponse(
            boolean mlAvailable,
            String imo,
            VesselResponse.Ref vessel,
            String typeCode,
            String typeName,
            BigDecimal confidence) {
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public IdentifyResponse identify(@RequestParam(name = "file", required = false) MultipartFile file) {
        Result r = identification.identify(file);
        VesselResponse.Ref vessel = r.vessel() == null ? null
                : new VesselResponse.Ref(r.vessel().getId(), r.vessel().getName());
        return new IdentifyResponse(r.mlAvailable(), r.imo(), vessel, r.typeCode(), r.typeName(), r.confidence());
    }
}
