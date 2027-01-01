package com.example.transaction_management.service;

import com.example.transaction_management.entity.Transaction;
import com.example.transaction_management.repository.TransactionRepository;
import com.example.transaction_management.specification.TransactionSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransactionService {

    public final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository=transactionRepository;
    }

    public Page<Transaction> getAllTransactions(int page,int size,String sortBy,String direction,String secondarySortBy,String secondaryDirection){
        Sort sort=Sort.by(
                direction.equalsIgnoreCase("desc")
                ? Sort.Order.desc(sortBy)
                        :Sort.Order.asc(sortBy),

                secondaryDirection.equalsIgnoreCase("desc")
                ?Sort.Order.desc(secondarySortBy)
                        :Sort.Order.asc(secondarySortBy)
        );



        Pageable pageable= PageRequest.of(page,size,sort);

        return transactionRepository.findAll(pageable);
    }

    public List<Transaction> getTransactionByType(String type){
        return transactionRepository.findByTransactionType(type);
    }

    public List<Transaction> findByAmount(BigDecimal amount){
        return transactionRepository.findByAmountGreaterThan(amount);
    }

    public List<Transaction> findByAmountInBetween(BigDecimal min,BigDecimal max){
        return transactionRepository.findByAmountBetween(min,max);
    }

    public Page<Transaction> searchTransactions(
            String type,
            String accountNo,
            BigDecimal minAmount,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            int page,
            int size,
            String sortBy,
            String direction) {

        Specification<Transaction> spec =
                (root, query, cb) -> cb.conjunction();

        if (type != null && !type.isBlank()) {
            spec = spec.and(
                    TransactionSpecification.hasTransactionType(type)
            );
        }

        if (accountNo != null && !accountNo.isBlank()) {
            spec = spec.and(
                    TransactionSpecification.hasAccountNo(accountNo)
            );
        }

        if (minAmount != null) {
            spec = spec.and(
                    TransactionSpecification.hasMinimumAmount(minAmount)
            );
        }

        if(fromDate!=null && toDate!=null){
            spec=spec.and(
                    TransactionSpecification.hasDateRange(fromDate,toDate)
            );
        }

        if(fromDate!=null && toDate!=null && fromDate.isAfter(toDate)){
            throw new IllegalArgumentException("from date cannot be after to date");
        }

        if(page<0){
            throw new IllegalArgumentException("Page number cannot be negative");
        }

        if(size<=0 || size>100){
            throw new IllegalArgumentException("Page size must be 1 and 100");
        }

        if (sortBy == null || direction == null) {
            throw new IllegalArgumentException(
                    "Sorting field and direction are required");
        }

        List<String> allowedFields = List.of(
                "id",
                "accountNo",
                "transactionType",
                "amount",
                "transactionDate"
        );

        if (!allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }

// Validate sorting direction
        if (!direction.equalsIgnoreCase("ASC")
                && !direction.equalsIgnoreCase("DESC")) {
            throw new IllegalArgumentException("Invalid sorting direction");
        }

        Sort sort=direction.equalsIgnoreCase("DESC")
                ? Sort.by(sortBy).descending()
                :Sort.by(sortBy).ascending();

        Pageable pageable=PageRequest.of(page,size,sort);

        return transactionRepository.findAll(spec,pageable);
    }
}
