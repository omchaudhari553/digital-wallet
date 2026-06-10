package com.wallet.demo.service;

import com.wallet.demo.dto.WalletResponse;
import com.wallet.demo.entity.Transaction;
import com.wallet.demo.entity.User;
import com.wallet.demo.entity.Wallet;
import com.wallet.demo.repository.TransactionRepository;
import com.wallet.demo.repository.UserRepository;
import com.wallet.demo.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class WalletService {
    
    @Autowired
    private WalletRepository walletRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    public WalletResponse getWallet(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));
        
        return new WalletResponse(wallet.getId(), wallet.getUserId(), wallet.getBalance(), wallet.getVersion());
    }
    
    @Transactional
    public WalletResponse addMoney(BigDecimal amount, String idempotencyKey, Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));
        
        if (transactionRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            throw new RuntimeException("Duplicate request");
        }
        
        wallet.setBalance(wallet.getBalance().add(amount));
        wallet = walletRepository.save(wallet);
        
        Transaction transaction = new Transaction();
        transaction.setFromWallet(wallet.getId());
        transaction.setToWallet(wallet.getId());
        transaction.setAmount(amount);
        transaction.setType(Transaction.TransactionType.ADD);
        transaction.setStatus(Transaction.TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setCreatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        
        return new WalletResponse(wallet.getId(), wallet.getUserId(), wallet.getBalance(), wallet.getVersion());
    }
}
