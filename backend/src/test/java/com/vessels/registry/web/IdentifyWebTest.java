package com.vessels.registry.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
class IdentifyWebTest {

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
    @WithMockUser(roles = "USER")
    void knownImoOpensVesselPage() throws Exception {
        Vessel vessel = new Vessel("Опознанное", types.findByCode("TANKER").orElseThrow());
        vessel.setImo(FREE_IMO);
        vessel = vessels.save(vessel);
        mlSees(FREE_IMO);

        mvc.perform(multipart("/identify").file(jpeg()).with(csrf()))
                .andExpect(redirectedUrl("/vessels/" + vessel.getId()))
                .andExpect(flash().attribute("message", "Судно найдено по номеру IMO " + FREE_IMO));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownImoOffersToCreateVessel() throws Exception {
        mlSees(FREE_IMO);

        mvc.perform(multipart("/identify").file(jpeg()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Судна с таким номером в реестре нет")))
                .andExpect(content().string(containsString("/vessels/new?imo=" + FREE_IMO + "&amp;typeCode=TANKER")));

        mvc.perform(get("/vessels/new").param("imo", FREE_IMO).param("typeCode", "TANKER"))
                .andExpect(content().string(containsString("value=\"" + FREE_IMO + "\"")));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userSeesNoCreateButton() throws Exception {
        mlSees(FREE_IMO);

        mvc.perform(multipart("/identify").file(jpeg()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Добавить судно"))));
    }

    @Test
    @WithMockUser(roles = "USER")
    void noImoShowsTypeGuess() throws Exception {
        mlSees(null);

        mvc.perform(multipart("/identify").file(jpeg()).with(csrf()))
                .andExpect(content().string(containsString("Номер IMO на фото не найден")))
                .andExpect(content().string(containsString("Танкер")));
    }

    @Test
    @WithMockUser(roles = "USER")
    void mlServiceDown() throws Exception {
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());

        mvc.perform(multipart("/identify").file(jpeg()).with(csrf()))
                .andExpect(content().string(containsString("ML-сервис недоступен")));
    }

    @Test
    @WithMockUser(roles = "USER")
    void wrongFileType() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{1});

        mvc.perform(multipart("/identify").file(pdf).with(csrf()))
                .andExpect(content().string(containsString("Поддерживаются только JPEG, PNG и WebP")));
    }
}
