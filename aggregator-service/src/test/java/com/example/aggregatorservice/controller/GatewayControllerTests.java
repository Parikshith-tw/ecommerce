package com.example.aggregatorservice.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class GatewayControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean(name = "productClient")
    private RestClient productClient;

    @MockBean(name = "orderClient")
    private RestClient orderClient;

    @MockBean(name = "cartClient")
    private RestClient cartClient;

    @SuppressWarnings("unchecked")
    @BeforeEach
    public void setup() {
        RestClient.RequestHeadersUriSpec getUriSpec = Mockito.mock(RestClient.RequestHeadersUriSpec.class);
        RestClient.ResponseSpec responseSpec = Mockito.mock(RestClient.ResponseSpec.class);

        Mockito.when(productClient.get()).thenReturn(getUriSpec);
        Mockito.when(getUriSpec.uri(eq("/api/v1/products/{id}"), eq(1L))).thenReturn(getUriSpec);
        Mockito.when(getUriSpec.retrieve()).thenReturn(responseSpec);
        Mockito.when(responseSpec.toEntity(Object.class))
                .thenReturn(ResponseEntity.ok("{\"id\":1,\"name\":\"Product Stub\"}"));
    }

    @Test
    public void testGetProductById_ProxySuccess() throws Exception {
        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk());
    }
}
