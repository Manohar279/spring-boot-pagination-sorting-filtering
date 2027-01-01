package com.example.transaction_management.controller;

import com.example.transaction_management.entity.Transaction;
import com.example.transaction_management.service.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }


    @GetMapping
    public Page<Transaction> getAllTransactions(@RequestParam(defaultValue="0") int page,
                                                @RequestParam(defaultValue = "5") int size,
                                                @RequestParam(defaultValue = "amount") String sortBy,
                                                @RequestParam(defaultValue="asc") String direction,
                                                @RequestParam(defaultValue = "id") String secondarySortBy,
                                                @RequestParam(defaultValue = "asc") String secondaryDirection)
    {
        return transactionService.getAllTransactions(page,size,sortBy,direction,secondarySortBy,secondaryDirection);

    }

    @GetMapping("/filter/type")
    public List<Transaction> getTransactionsByTransactionType(@RequestParam String type){
        return transactionService.getTransactionByType(type);
    }

    @GetMapping("/filter/amount")
    public List<Transaction> findByAmount(@RequestParam BigDecimal amount){
        return transactionService.findByAmount(amount);
    }


    @GetMapping("/filter")
    public List<Transaction> findByAmounIntBetween(@RequestParam BigDecimal min,@RequestParam BigDecimal max){
        return transactionService.findByAmountInBetween(min,max);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Transaction>> searchTransactions(

            @RequestParam(required = false) String type,

            @RequestParam(required = false) String accountNo,

            @RequestParam(required = false) BigDecimal minAmount,

            @RequestParam(required=false)LocalDateTime fromDate,

            @RequestParam(required=false)LocalDateTime toDate,

            @RequestParam(defaultValue="0") int page,

            @RequestParam(defaultValue="10") int size,

            @RequestParam(defaultValue = "amount") String sortBy,

            @RequestParam(defaultValue = "ASC") String direction



    ) {

        Page<Transaction> transactions =
                transactionService.searchTransactions(
                        type,
                        accountNo,
                        minAmount,
                        fromDate,
                        toDate,
                        page,
                        size,
                        sortBy,
                        direction
                );

        return ResponseEntity.ok(transactions);
    }
}
