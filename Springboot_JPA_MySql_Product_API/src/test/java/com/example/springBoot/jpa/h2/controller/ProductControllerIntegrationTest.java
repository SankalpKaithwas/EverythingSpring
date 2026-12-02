package com.example.springBoot.jpa.h2.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.springBoot.jpa.h2.dto.ProductRequest;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional // Automatically rolls back database writes after each test
@ActiveProfiles("test")
public class ProductControllerIntegrationTest {
	
	@Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("End-to-End: Create product and retrieve via GET /api/products/search")
    void shouldPersistAndRetrieveProduct(@Value("${app.security.admin.username}") String adminUsername,
			@Value("${app.security.admin.password}") String adminPassword) throws Exception {
    	
        ProductRequest request = new ProductRequest("Wireless Presenter", new BigDecimal("45.50"));

        // 1. Post to create the product
        mockMvc.perform(post("/api/products")
        		.with(httpBasic(adminUsername, adminPassword))
                .contentType(MediaType.APPLICATION_JSON)                
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.Data.Name").value("Wireless Presenter"));

        // 2. Query the search endpoint to confirm persistence
        mockMvc.perform(get("/api/products/search")
        		.with(httpBasic(adminUsername, adminPassword))
                .param("productName", "Wireless Presenter")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Data[0].Name").value("Wireless Presenter"))
                .andExpect(jsonPath("$.Data[0].Price").value(45.50));
    }
    
    @Test
    @DisplayName("End-to-End: GET without Authentication returns 401")
    void shouldReturn401WithoutCredentials() throws Exception {
        
        // 3. Query the GET /api/products/search without authentication details returns Un-authorised
        mockMvc.perform(get("/api/products/search")
                .param("productName", "Wireless Presenter")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.Message").value("Authentication required"));
        
       // 4. Query the GET /api/products without authentication details returns Un-authorised
        mockMvc.perform(get("/api/products")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.Message").value("Authentication required"));
   }
    
    @Test
    @DisplayName("End-to-End: GET Swagger UI and API Docs Without Authentication returns Success")
    void shouldAccessSwaggerandSpringDocs() throws Exception{
      	 // 5. Query the api-docs endpoint to confirm no authentication required
        mockMvc.perform(get("/v3/api-docs")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
        
        // 6. Query the swagger-ui endpoint to confirm page redirect
        mockMvc.perform(get("/swagger-ui.html")
                .accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
                
        // 7. Query the swagger-ui/index.html endpoint to confirm no authentication required
        mockMvc.perform(get("/swagger-ui/index.html")
                .accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk());
    }

}
