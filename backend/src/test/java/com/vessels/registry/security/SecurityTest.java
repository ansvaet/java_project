package com.vessels.registry.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.domain.AppUser;
import com.vessels.registry.domain.Role;
import com.vessels.registry.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/vessels"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCanReadButNotChange() throws Exception {
        mvc.perform(get("/vessels")).andExpect(status().isOk());
        mvc.perform(get("/ports")).andExpect(status().isOk());
        mvc.perform(get("/vessels/new")).andExpect(status().isForbidden());
        mvc.perform(post("/vessels/1/delete").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanOpenForms() throws Exception {
        mvc.perform(get("/vessels/new")).andExpect(status().isOk());
        mvc.perform(get("/companies/new")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/vessels/1/delete")).andExpect(status().isForbidden());
    }

    @Test
    void loginWithPasswordFromDatabase() throws Exception {
        users.save(new AppUser("test-user", encoder.encode("secret-123"), Role.USER));

        mvc.perform(formLogin().user("test-user").password("secret-123"))
                .andExpect(authenticated().withUsername("test-user").withRoles("USER"))
                .andExpect(redirectedUrl("/vessels"));

        mvc.perform(formLogin().user("test-user").password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }
}
