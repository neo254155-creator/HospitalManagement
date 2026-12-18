package com.Spring.hospitalManagement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:oauth-tests;DB_CLOSE_DELAY=-1",
        "GOOGLE_CLIENT_ID=test-google-client",
        "GOOGLE_CLIENT_SECRET=test-google-secret",
        "GITHUB_CLIENT_ID=test-github-client",
        "GITHUB_CLIENT_SECRET=test-github-secret"
})
@AutoConfigureMockMvc
@ActiveProfiles("oauth")
class OAuthConfigurationTests {
    @Autowired MockMvc mvc;

    @Test void configuredOAuthProvidersRedirectToLogin() throws Exception {
        mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/")));
        mvc.perform(get("/oauth2/authorization/github"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://github.com/login/oauth/authorize?")));
        mvc.perform(get("/patients/profile"))
                .andExpect(status().isUnauthorized());
    }
}
