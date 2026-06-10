package com.wallet.demo.controller;

import com.wallet.demo.dto.AddMoneyRequest;
import com.wallet.demo.dto.WalletResponse;
import com.wallet.demo.service.WalletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallet")
public class WalletController {
    
    @Autowired
    private WalletService walletService;
    
    @GetMapping
    public ResponseEntity<WalletResponse> getWallet(Authentication authentication) {
        return ResponseEntity.ok(walletService.getWallet(authentication));
    }
    
    @PostMapping("/add")
    public ResponseEntity<WalletResponse> addMoney(
            @RequestBody AddMoneyRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {
        return ResponseEntity.ok(walletService.addMoney(request.getAmount(), idempotencyKey, authentication));
    }
}
