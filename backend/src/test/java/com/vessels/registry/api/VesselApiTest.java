package com.vessels.registry.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.repository.VesselTypeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VesselApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    VesselTypeRepository types;

    @Test
    void anonymousGets401() throws Exception {
        mvc.perform(get("/api/vessels")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCanReadButNotWrite() throws Exception {
        mvc.perform(get("/api/vessels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        mvc.perform(post("/api/vessels").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidBodyReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/vessels").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"imo\": \"9074728\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Укажите название"))
                .andExpect(jsonPath("$.errors.typeId").value("Выберите тип"))
                .andExpect(jsonPath("$.errors.imo").value("Неверная контрольная цифра IMO"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void fullCrudCycle() throws Exception {
        Long typeId = types.findAll().getFirst().getId();
        String body = """
                {"name": "API-тест", "imo": "8814275", "typeId": %d, "flag": "ru", "status": "ACTIVE"}
                """.formatted(typeId);

        String location = mvc.perform(post("/api/vessels").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/vessels/")))
                .andExpect(jsonPath("$.flag").value("RU"))
                .andExpect(jsonPath("$.type.id").value(typeId))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(post("/api/vessels").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.imo").value("Судно с таким IMO уже есть"));

        mvc.perform(put(location).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("ACTIVE", "UNDER_REPAIR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REPAIR"));

        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void imoCheck() throws Exception {
        mvc.perform(get("/api/imo/9074729/check")).andExpect(jsonPath("$.valid").value(true));
        mvc.perform(get("/api/imo/9074728/check")).andExpect(jsonPath("$.valid").value(false));
    }
}
