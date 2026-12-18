package org.elis.ecommerce.controller.authController;

import org.elis.ecommerce.MiniEcommerceApplication;
import org.elis.ecommerce.dto.auth.AuthResponse;
import org.elis.ecommerce.dto.auth.LoginRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ContextConfiguration(classes = MiniEcommerceApplication.class)
@AutoConfigureMockMvc
public class LoginTests {

    @Autowired
    private MockMvc mock;
    @Autowired
    private ObjectMapper mapper;

    private final String URL= "/api/auth/login";

    @Test
    protected void testLogin() throws Exception {
        String json = mapper.writeValueAsString(new LoginRequest("laura", "laura123"));
        String responseTxt=mock.perform(MockMvcRequestBuilders.post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andReturn().getResponse().getContentAsString();
        AuthResponse response= mapper.readValue(responseTxt, AuthResponse.class);
        Assertions.assertAll(
                ()->Assertions.assertNotNull(response),
                ()->Assertions.assertNotNull(response.token()),
                ()->Assertions.assertTrue(response.token().matches("^[A-Za-z0-9-_=]+\\.[A-Za-z0-9-_=]+\\.?[A-Za-z0-9-_.+/=]*$"))
        );

    }
}
