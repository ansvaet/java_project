package com.vessels.registry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.ml.MlClient;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class IdentifyApiTest {

    static final String FREE_IMO = "9176187";

    @Autowired
    MockMvc mvc;

    @Autowired
    VesselRepository vessels;

    @Autowired
    VesselTypeRepository types;

    @MockitoBean
    MlClient ml;

    MockMultipartFile jpeg() {
        return new MockMultipartFile("file", "ship.jpg", "image/jpeg", new byte[]{1, 2, 3});
    }

    void mlSees(String imo) {
        when(ml.recognizeImo(any(), anyString(), anyString()))
                .thenReturn(Optional.of(new MlClient.ImoResult(imo, List.of())));
        when(ml.predict(any(), anyString(), anyString()))
                .thenReturn(Optional.of(new MlClient.Prediction("TANKER", new BigDecimal("0.93"), List.of())));
    }

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(multipart("/api/identify").file(jpeg())).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void knownImoReturnsVessel() throws Exception {
        Vessel vessel = new Vessel("Опознанное", types.findByCode("TANKER").orElseThrow());
        vessel.setImo(FREE_IMO);
        vessel = vessels.save(vessel);
        mlSees(FREE_IMO);

        mvc.perform(multipart("/api/identify").file(jpeg()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imo").value(FREE_IMO))
                .andExpect(jsonPath("$.vessel.id").value(vessel.getId()))
                .andExpect(jsonPath("$.vessel.name").value("Опознанное"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void unknownImoHasNoVessel() throws Exception {
        mlSees(FREE_IMO);

        mvc.perform(multipart("/api/identify").file(jpeg()))
                .andExpect(jsonPath("$.mlAvailable").value(true))
                .andExpect(jsonPath("$.imo").value(FREE_IMO))
                .andExpect(jsonPath("$.vessel").isEmpty())
                .andExpect(jsonPath("$.typeCode").value("TANKER"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void noImoStillGivesTypeGuess() throws Exception {
        mlSees(null);

        mvc.perform(multipart("/api/identify").file(jpeg()))
                .andExpect(jsonPath("$.imo").isEmpty())
                .andExpect(jsonPath("$.typeName").value("Танкер"))
                .andExpect(jsonPath("$.confidence").value(0.93));
    }

    @Test
    @WithMockUser(roles = "USER")
    void mlServiceDown() throws Exception {
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());

        mvc.perform(multipart("/api/identify").file(jpeg()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mlAvailable").value(false));
    }

    @Test
    @WithMockUser(roles = "USER")
    void wrongFileType() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{1});

        mvc.perform(multipart("/api/identify").file(pdf))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.file").value("Поддерживаются только JPEG, PNG и WebP"));
    }
}
