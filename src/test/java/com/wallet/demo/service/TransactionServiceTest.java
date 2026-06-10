package com.wallet.demo.service;

import com.wallet.demo.dto.TransactionResponse;
import com.wallet.demo.entity.Transaction;
import com.wallet.demo.entity.User;
import com.wallet.demo.entity.Wallet;
import com.wallet.demo.repository.TransactionRepository;
import com.wallet.demo.repository.UserRepository;
import com.wallet.demo.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {
    
    @Mock
    private TransactionRepository transactionRepository;
    
    @Mock
    private WalletRepository walletRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @InjectMocks
    private TransactionService transactionService;
    
    private Authentication authentication;
    private User user;
    private Wallet fromWallet;
    private Wallet toWallet;
    
    @BeforeEach
    void setUp() {
        authentication = mock(Authentication.class);
        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        
        fromWallet = new Wallet();
        fromWallet.setId(1L);
        fromWallet.setUserId(1L);
        fromWallet.setBalance(BigDecimal.valueOf(1000));
        fromWallet.setVersion(0);
        
        toWallet = new Wallet();
        toWallet.setId(2L);
        toWallet.setUserId(2L);
        toWallet.setBalance(BigDecimal.valueOf(500));
        toWallet.setVersion(0);
    }
    
    @Test
    void transferMoney_Success() {
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(fromWallet));
        when(transactionRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(walletRepository.findById(anyLong())).thenReturn(Optional.of(toWallet));
        when(walletRepository.save(any(Wallet.class))).thenReturn(fromWallet, toWallet);
        
        Transaction transaction = new Transaction();
        transaction.setId(1L);
        transaction.setFromWallet(1L);
        transaction.setToWallet(2L);
        transaction.setAmount(BigDecimal.valueOf(500));
        transaction.setType(Transaction.TransactionType.TRANSFER);
        transaction.setStatus(Transaction.TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey("key123");
        transaction.setCreatedAt(LocalDateTime.now());
        
        when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);
        
        TransactionResponse response = transactionService.transferMoney(2L, BigDecimal.valueOf(500), "key123", authentication);
        
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(1L, response.getFromWallet());
        assertEquals(2L, response.getToWallet());
        assertEquals(BigDecimal.valueOf(500), response.getAmount());
        
        verify(transactionRepository).findByIdempotencyKey("key123");
        verify(walletRepository, times(2)).save(any(Wallet.class));
        verify(transactionRepository).save(any(Transaction.class));
    }
    
    @Test
    void transferMoney_InsufficientBalance() {
        fromWallet.setBalance(BigDecimal.valueOf(100));
        
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(fromWallet));
        when(transactionRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(walletRepository.findById(anyLong())).thenReturn(Optional.of(toWallet));
        
        assertThrows(RuntimeException.class, () -> 
                transactionService.transferMoney(2L, BigDecimal.valueOf(500), "key123", authentication));
        
        verify(transactionRepository).findByIdempotencyKey("key123");
        verify(walletRepository, never()).save(any(Wallet.class));
    }
    
    @Test
    void transferMoney_DuplicateIdempotencyKey() {
        Transaction existingTransaction = new Transaction();
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(fromWallet));
        when(transactionRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.of(existingTransaction));
        
        assertThrows(RuntimeException.class, () -> 
                transactionService.transferMoney(2L, BigDecimal.valueOf(500), "key123", authentication));
        
        verify(transactionRepository).findByIdempotencyKey("key123");
        verify(walletRepository, never()).save(any(Wallet.class));
    }
    
    @Test
    void getTransactions_Success() {
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(fromWallet));
        
        Transaction transaction = new Transaction();
        transaction.setId(1L);
        transaction.setFromWallet(1L);
        transaction.setToWallet(2L);
        transaction.setAmount(BigDecimal.valueOf(500));
        transaction.setType(Transaction.TransactionType.TRANSFER);
        transaction.setStatus(Transaction.TransactionStatus.SUCCESS);
        transaction.setIdempotencyKey("key123");
        transaction.setCreatedAt(LocalDateTime.now());
        
        when(transactionRepository.findAll()).thenReturn(Arrays.asList(transaction));
        
        List<TransactionResponse> response = transactionService.getTransactions(authentication);
        
        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(1L, response.get(0).getId());
        
        verify(userRepository).findByEmail("test@example.com");
        verify(walletRepository).findByUserId(1L);
        verify(transactionRepository).findAll();
    }
}
