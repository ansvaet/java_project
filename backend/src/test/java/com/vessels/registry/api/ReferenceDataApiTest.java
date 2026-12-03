package com.vessels.registry.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.domain.Company;
import com.vessels.registry.domain.Port;
import com.vessels.registry.domain.Vessel;
import com.vessels.registry.repository.CompanyRepository;
import com.vessels.registry.repository.PortRepository;
import com.vessels.registry.repository.VesselRepository;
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
@WithMockUser(roles = "ADMIN")
class ReferenceDataApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    CompanyRepository companies;

    @Autowired
    PortRepository ports;

    @Autowired
    VesselRepository vessels;

    @Autowired
    VesselTypeRepository types;

    @Test
    void companyCrud() throws Exception {
        String location = mvc.perform(post("/api/companies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Тест-флот\", \"country\": \"ru\", \"email\": \"a@b.ru\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.country").value("RU"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(put(location).contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Новое имя\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новое имя"))
                .andExpect(jsonPath("$.email").isEmpty());
        mvc.perform(get(location)).andExpect(jsonPath("$.name").value("Новое имя"));
        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void companyValidation() throws Exception {
        mvc.perform(post("/api/companies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \" \", \"email\": \"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Укажите название"))
                .andExpect(jsonPath("$.errors.email").value("Неверный адрес почты"));
    }

    @Test
    void companyWithVesselsCannotBeDeleted() throws Exception {
        Company owner = companies.save(new Company("Владелец"));
        Vessel vessel = new Vessel("Судно", types.findByCode("CARGO").orElseThrow());
        vessel.setOwner(owner);
        vessels.save(vessel);

        mvc.perform(delete("/api/companies/{id}", owner.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Нельзя удалить «Владелец»: у компании есть суда"));
    }

    @Test
    void portRulesComeBackAsFieldErrors() throws Exception {
        ports.save(newPort("Усть-Луга", "RU", "RUZZQ"));

        mvc.perform(post("/api/ports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Другой\", \"country\": \"RU\", \"unlocode\": \"ruzzq\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.unlocode").value("Порт с таким кодом уже есть"));
        mvc.perform(post("/api/ports").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Другой\", \"country\": \"FI\", \"unlocode\": \"RUXXX\"}"))
                .andExpect(jsonPath("$.errors.unlocode").value("Код должен начинаться с кода страны FI"));
    }

    @Test
    void statusesAndTypesForTheForm() throws Exception {
        mvc.perform(get("/api/statuses"))
                .andExpect(jsonPath("$[0].code").value("ACTIVE"))
                .andExpect(jsonPath("$[0].name").value("В эксплуатации"));
        mvc.perform(get("/api/types")).andExpect(jsonPath("$.length()").value(6));
    }

    @Test
    void unknownApiPathIs404Json() throws Exception {
        mvc.perform(get("/api/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private static Port newPort(String name, String country, String unlocode) {
        Port port = new Port(name, country);
        port.setUnlocode(unlocode);
        return port;
    }
}
