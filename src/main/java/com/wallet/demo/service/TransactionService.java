package com.wallet.demo.service;

import com.wallet.demo.dto.TransactionResponse;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class TransactionService {
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private WalletRepository walletRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Transactional
    public TransactionResponse transferMoney(Long toWalletId, BigDecimal amount, String idempotencyKey, Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Wallet fromWallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Sender wallet not found"));
        
        if (transactionRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            throw new RuntimeException("Duplicate request");
        }
        
        Wallet toWallet = walletRepository.findById(toWalletId)
                .orElseThrow(() -> new RuntimeException("Receiver wallet not found"));
        
        if (fromWallet.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }
        
        fromWallet.setBalance(fromWallet.getBalance().subtract(amount));
        toWallet.setBalance(toWallet.getBalance().add(amount));
        
        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);
        
        Transaction transaction = new Transaction();
        transaction.setFromWallet(fromWallet.getId());
        transaction.setToWallet(toWallet.getId());
        transaction.setAmount(amount);
        transaction.setType(Transaction.TransactionType.TRANSFER);
        transaction.setStatus(Transaction.TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setCreatedAt(LocalDateTime.now());
        transaction = transactionRepository.save(transaction);
        
        return mapToResponse(transaction);
    }
    
    public List<TransactionResponse> getTransactions(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Wallet wallet = walletRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));
        
        List<Transaction> transactions = transactionRepository.findAll();
        List<TransactionResponse> response = new ArrayList<>();
        
        for (Transaction t : transactions) {
            if (t.getFromWallet().equals(wallet.getId()) || t.getToWallet().equals(wallet.getId())) {
                response.add(mapToResponse(t));
            }
        }
        
        return response;
    }
    
    public List<TransactionResponse> getAllTransactions() {
        List<Transaction> transactions = transactionRepository.findAll();
        List<TransactionResponse> response = new ArrayList<>();
        
        for (Transaction t : transactions) {
            response.add(mapToResponse(t));
        }
        
        return response;
    }
    
    private TransactionResponse mapToResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getFromWallet(),
                transaction.getToWallet(),
                transaction.getAmount(),
                transaction.getType(),
                transaction.getStatus(),
                transaction.getIdempotencyKey(),
                transaction.getCreatedAt()
        );
    }
}
