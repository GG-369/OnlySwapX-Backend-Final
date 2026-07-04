package com.onlyswapx.credit.domain;

import com.onlyswapx.credit.dto.CreditBalanceResponse;
import com.onlyswapx.credit.dto.CreditTransactionResponse;
import com.onlyswapx.credit.domain.CreditTransaction;
import com.onlyswapx.user.domain.User;

public class CreditMapper {

    private CreditMapper() {}

    public static CreditBalanceResponse toBalanceResponse(User user) {
        return CreditBalanceResponse.builder()
                .userId(user.getId())
                .balance(user.getCreditsBalance())
                .build();
    }

    public static CreditTransactionResponse toTransactionResponse(CreditTransaction transaction) {
        int signedAmount = transaction.getTransactionType() == CreditTransaction.TransactionType.ESCROW_HOLD
                ? -transaction.getAmount()
                : transaction.getAmount();

        return CreditTransactionResponse.builder()
                .id(transaction.getId())
                .type(transaction.getTransactionType().name())
                .amount(signedAmount)
                .description(transaction.getDescription())
                .sessionId(transaction.getSession() != null ? transaction.getSession().getId() : null)
                .sessionTopic(transaction.getSession() != null ? transaction.getSession().getTopic() : null)
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
