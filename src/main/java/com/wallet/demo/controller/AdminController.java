package com.wallet.demo.controller;

import com.wallet.demo.dto.TransactionResponse;
import com.wallet.demo.dto.WalletResponse;
import com.wallet.demo.entity.Transaction;
import com.wallet.demo.entity.Wallet;
import com.wallet.demo.repository.TransactionRepository;
import com.wallet.demo.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    
    @Autowired
    private WalletRepository walletRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @GetMapping("/wallets")
    public ResponseEntity<List<WalletResponse>> getAllWallets() {
        List<Wallet> wallets = walletRepository.findAll();
        List<WalletResponse> response = new ArrayList<>();
        
        for (Wallet w : wallets) {
            response.add(new WalletResponse(w.getId(),
             w.getUserId(),
             w.getBalance(),
             w.getVersion()));
        }    
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {
        List<Transaction> transactions = transactionRepository.findAll();
        List<TransactionResponse> response = new ArrayList<>();
        
        for (Transaction t : transactions) {
            response.add(new TransactionResponse(
                    t.getId(),
                    t.getFromWallet(),
                    t.getToWallet(),
                    t.getAmount(),
                    t.getType(),
                    t.getStatus(),
                    t.getIdempotencyKey(),
                    t.getCreatedAt()
            ));
        }
        
        return ResponseEntity.ok(response);
    }
}
