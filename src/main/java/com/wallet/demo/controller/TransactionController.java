package com.wallet.demo.controller;

import com.wallet.demo.dto.TransactionResponse;
import com.wallet.demo.dto.TransferRequest;
import com.wallet.demo.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/wallet/transactions")
public class TransactionController {
    
    @Autowired
    private TransactionService transactionService;
    
    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transferMoney(
            @RequestBody TransferRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {
        return ResponseEntity.ok(transactionService.transferMoney(
                request.getToWalletId(), request.getAmount(), idempotencyKey, authentication));
    }
    
    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getTransactions(Authentication authentication) {
        return ResponseEntity.ok(transactionService.getTransactions(authentication));
    }
}
