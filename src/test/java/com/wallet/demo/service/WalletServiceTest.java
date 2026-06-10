package com.wallet.demo.service;

import com.wallet.demo.dto.WalletResponse;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {
    
    @Mock
    private WalletRepository walletRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private TransactionRepository transactionRepository;
    
    @InjectMocks
    private WalletService walletService;
    
    private Authentication authentication;
    private User user;
    private Wallet wallet;
    
    @BeforeEach
    void setUp() {
        authentication = mock(Authentication.class);
        user = new User();
        user.setId(1L);
        user.setEmail("test@example.com");
        
        wallet = new Wallet();
        wallet.setId(1L);
        wallet.setUserId(1L);
        wallet.setBalance(BigDecimal.valueOf(1000));
        wallet.setVersion(0);
    }
    
    @Test
    void getWallet_Success() {
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(wallet));
        
        WalletResponse response = walletService.getWallet(authentication);
        
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals(1L, response.getUserId());
        assertEquals(BigDecimal.valueOf(1000), response.getBalance());
        assertEquals(0, response.getVersion());
        
        verify(userRepository).findByEmail("test@example.com");
        verify(walletRepository).findByUserId(1L);
    }
    
    @Test
    void getWallet_UserNotFound() {
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        
        assertThrows(RuntimeException.class, () -> walletService.getWallet(authentication));
        
        verify(userRepository).findByEmail("test@example.com");
        verify(walletRepository, never()).findByUserId(anyLong());
    }
    
    @Test
    void addMoney_Success() {
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(walletRepository.save(any(Wallet.class))).thenReturn(wallet);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(new Transaction());
        
        WalletResponse response = walletService.addMoney(BigDecimal.valueOf(500), "key123", authentication);
        
        assertNotNull(response);
        assertEquals(1L, response.getId());
        
        verify(transactionRepository).findByIdempotencyKey("key123");
        verify(walletRepository).save(any(Wallet.class));
        verify(transactionRepository).save(any(Transaction.class));
    }
    
    @Test
    void addMoney_DuplicateIdempotencyKey() {
        Transaction existingTransaction = new Transaction();
        when(authentication.getName()).thenReturn("test@example.com");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(walletRepository.findByUserId(anyLong())).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.of(existingTransaction));
        
        assertThrows(RuntimeException.class, () -> walletService.addMoney(BigDecimal.valueOf(500), "key123", authentication));
        
        verify(transactionRepository).findByIdempotencyKey("key123");
        verify(walletRepository, never()).save(any(Wallet.class));
    }
}
