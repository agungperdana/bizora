package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.ui.investment.InvestmentParts.HistoryRow;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static com.adp.bizora.ui.investment.TestInvestments.activity;
import static com.adp.bizora.ui.investment.TestInvestments.idr;
import static org.assertj.core.api.Assertions.assertThat;

class InvestmentPartsTest {

    @Test
    void showsTheBalanceAfterEachActivity() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        InvestmentSummary sari = TestInvestments.investment("Sari", "1050", "300");
        Activity opened = activity(sari, Activity.Type.OPENED, "1000", day);
        Activity withdrawal = activity(sari, Activity.Type.WITHDRAWAL, "300", day.plusDays(1));
        Activity topUp = activity(sari, Activity.Type.TOP_UP, "50", day.plusDays(2));

        List<HistoryRow> rows = InvestmentParts.withBalances(List.of(topUp, withdrawal, opened));

        assertThat(rows).extracting(HistoryRow::balance).containsExactly(idr("750"), idr("700"), idr("1000"));
        assertThat(rows).extracting(HistoryRow::activity).containsExactly(topUp, withdrawal, opened);
    }
}
