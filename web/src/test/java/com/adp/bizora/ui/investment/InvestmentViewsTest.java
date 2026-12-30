package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.InvestStart;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestorId;
import com.adp.bizora.investment.domain.InvestorName;
import com.adp.bizora.investment.domain.ProfitSharing;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InvestmentViewsTest {
    private final InvestmentService service = mock(InvestmentService.class);
    private final InvestmentDialogs dialogs = mock(InvestmentDialogs.class);
    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);
    private final SignedInUser user = mock(SignedInUser.class);

    InvestmentViewsTest() {
        when(user.may(org.mockito.ArgumentMatchers.any())).thenReturn(true);
    }

    private static Investment investment(String name, String amount, String currency) {
        return Investment.create(new InvestmentId(UUID.randomUUID()), new InvestorId(UUID.randomUUID().toString()),
                new InvestorName(name), new com.adp.bizora.investment.domain.EmailAddress("investor@example.com"),
                new com.adp.bizora.investment.domain.PhoneNumber("08123456789"),
                new Money(new BigDecimal(amount), Currency.getInstance(currency)),
                new InvestStart(LocalDate.of(2026, 1, 1)), new ProfitSharing(BigDecimal.ZERO), Instant.now());
    }

    @Test
    void viewsShowPersistedInvestmentsAndKeepCurrenciesSeparate() {
        Investment sari = investment("Sari", "1000", "IDR");
        Investment budi = investment("Budi", "20", "USD");
        when(service.investments()).thenReturn(List.of(sari, budi));
        when(service.investment(sari.investmentId().value())).thenReturn(java.util.Optional.of(sari));

        assertThat(texts(new InvestmentsView(service, money, dialogs, user))).contains("Sari", "Budi", "Rp 1.000", "USD 20,00");
        assertThat(texts(new HomeView(service, money, dialogs, user))).contains("Rp 1.000", "USD 20,00")
                .doesNotContain("Rp 1.020");
        InvestmentView detail = new InvestmentView(service, money, dialogs, user);
        detail.setParameter(null, sari.investmentId().value().toString());
        assertThat(texts(detail)).contains("Initial investment", "Rp 1.000");
    }

    @Test
    void emptyInvestmentListDoesNotShowSampleData() {
        when(service.investments()).thenReturn(List.of());
        assertThat(texts(new InvestmentsView(service, money, dialogs, user))).doesNotContain("Sari", "Budi");
        assertThat(texts(new HomeView(service, money, dialogs, user))).doesNotContain("Sari", "Budi");
    }

    @Test
    void newInvestmentHeaderUsesAccentStyle() {
        when(service.investments()).thenReturn(List.of());
        InvestmentsView view = new InvestmentsView(service, money, dialogs, user);
        Button action = descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getClassNames().contains("header-button"))
                .filter(button -> button.getText().equals("New investment")).findFirst().orElseThrow();
        assertThat(action.getClassNames()).contains("accent-button");
    }

    private static List<String> texts(Component root) {
        return descendants(root).filter(Span.class::isInstance).map(component -> ((Span) component).getText()).toList();
    }

    private static Stream<Component> descendants(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(InvestmentViewsTest::descendants));
    }
}
