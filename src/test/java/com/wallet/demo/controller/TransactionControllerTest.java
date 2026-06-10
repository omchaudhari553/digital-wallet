package com.wallet.demo.controller;

import com.wallet.demo.dto.TransactionResponse;
import com.wallet.demo.dto.TransferRequest;
import com.wallet.demo.service.TransactionService;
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
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private TransactionService transactionService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private TransactionResponse transactionResponse;
    private TransferRequest transferRequest;
    
    @BeforeEach
    void setUp() {
        transactionResponse = new TransactionResponse(
                1L,
                1L,
                2L,
                BigDecimal.valueOf(500),
                com.wallet.demo.entity.Transaction.TransactionType.TRANSFER,
                com.wallet.demo.entity.Transaction.TransactionStatus.SUCCESS,
                "key123",
                LocalDateTime.now()
        );
        transferRequest = new TransferRequest(2L, BigDecimal.valueOf(500));
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void transferMoney_Success() throws Exception {
        when(transactionService.transferMoney(anyLong(), any(BigDecimal.class), anyString(), any()))
                .thenReturn(transactionResponse);
        
        mockMvc.perform(post("/wallet/transactions/transfer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(transferRequest))
                .header("Idempotency-Key", "key123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fromWallet").value(1))
                .andExpect(jsonPath("$.toWallet").value(2))
                .andExpect(jsonPath("$.amount").value(500));
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void transferMoney_InvalidAmount() throws Exception {
        TransferRequest invalidRequest = new TransferRequest(2L, BigDecimal.valueOf(-100));
        
        mockMvc.perform(post("/wallet/transactions/transfer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest))
                .header("Idempotency-Key", "key123"))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    @WithMockUser(username = "test@example.com", roles = "USER")
    void getTransactions_Success() throws Exception {
        List<TransactionResponse> transactions = Arrays.asList(transactionResponse);
        when(transactionService.getTransactions(any())).thenReturn(transactions);
        
        mockMvc.perform(get("/wallet/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
