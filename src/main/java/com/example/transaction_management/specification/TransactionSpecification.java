package com.example.transaction_management.specification;

import com.example.transaction_management.entity.Transaction;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionSpecification {

    public static Specification<Transaction> hasTransactionType(String type) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("transactionType"), type);
    }

    public static Specification<Transaction> hasAccountNo(String accountNo) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("accountNo"), accountNo);
    }

    public static Specification<Transaction> hasMinimumAmount(BigDecimal minAmount) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(
                        root.get("amount"),
                        minAmount
                );
    }

    public static Specification<Transaction> hasDateRange(
            LocalDateTime fromDate,
            LocalDateTime toDate){
        return (root,query,cb) ->
                cb.between(
                        root.get("transactionDate"),
                        fromDate,
                        toDate
                );
    }

}