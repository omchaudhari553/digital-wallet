package com.wallet.demo.controller;

import com.wallet.demo.dto.AddMoneyRequest;
import com.wallet.demo.dto.WalletResponse;
import com.wallet.demo.service.WalletService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WalletController.class)
class WalletControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private WalletService walletService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private WalletResponse walletResponse;
    private AddMoneyRequest addMoneyRequest;
    
    @BeforeEach
    void setUp() {
        walletResponse = new WalletResponse(1L, 1L, BigDecimal.valueOf(1000), 0);
        addMoneyRequest = new AddMoneyRequest(BigDecimal.valueOf(500));
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getWallet_Success() throws Exception {
        when(walletService.getWallet(any())).thenReturn(walletResponse);
        
        mockMvc.perform(get("/wallet"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.balance").value(1000))
                .andExpect(jsonPath("$.version").value(0));
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void addMoney_Success() throws Exception {
        WalletResponse updatedResponse = new WalletResponse(1L, 1L, BigDecimal.valueOf(1500), 1);
        when(walletService.addMoney(any(BigDecimal.class), anyString(), any())).thenReturn(updatedResponse);
        
        mockMvc.perform(post("/wallet/add")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(addMoneyRequest))
                .header("Idempotency-Key", "key123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.balance").value(1500))
                .andExpect(jsonPath("$.version").value(1));
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void addMoney_InvalidAmount() throws Exception {
        AddMoneyRequest invalidRequest = new AddMoneyRequest(BigDecimal.valueOf(-100));
        
        mockMvc.perform(post("/wallet/add")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest))
                .header("Idempotency-Key", "key123"))
                .andExpect(status().isBadRequest());
    }
}
