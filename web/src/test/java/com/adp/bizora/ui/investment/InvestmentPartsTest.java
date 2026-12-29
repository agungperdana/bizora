package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.TransactionRecord;
import com.adp.bizora.investment.TransactionType;
import com.adp.bizora.ui.investment.InvestmentParts.HistoryRow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InvestmentPartsTest {

    @Test
    void showsTheBalanceAfterEachTransaction() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        TransactionRecord first = new TransactionRecord(1, 1, "Sari", TransactionType.DEPOSIT, new BigDecimal("1000"), day, null);
        TransactionRecord second = new TransactionRecord(2, 1, "Sari", TransactionType.WITHDRAWAL, new BigDecimal("300"), day.plusDays(1), null);
        TransactionRecord third = new TransactionRecord(3, 1, "Sari", TransactionType.DEPOSIT, new BigDecimal("50"), day.plusDays(2), null);

        List<HistoryRow> rows = InvestmentParts.withBalances(List.of(third, second, first));

        assertThat(rows).extracting(HistoryRow::balance)
                .containsExactly(new BigDecimal("750"), new BigDecimal("700"), new BigDecimal("1000"));
        assertThat(rows).extracting(HistoryRow::transaction).containsExactly(third, second, first);
    }
}
