package com.adp.bizora.ui;

import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.Company;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.investment.InvestmentsView;
import com.adp.bizora.ui.investment.InvestorView;
import com.adp.bizora.ui.investment.RequestsView;
import com.adp.bizora.ui.loan.LoansView;
import com.adp.bizora.investment.application.InvestmentRequestService;
import com.adp.bizora.ui.security.RolesView;
import com.adp.bizora.ui.security.UsersView;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.NativeDetails;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.router.HighlightCondition;
import com.vaadin.flow.router.HighlightConditions;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;

import jakarta.annotation.security.PermitAll;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The app window: the brand and the page's address bar across the top, the navigation pane with the
 * user menu on the left, and the page on a sheet beside it. On small screens the navigation pane
 * becomes a bar along the bottom.
 */
@PermitAll
public class MainLayout extends Div implements RouterLayout {

    private final Div page = Ui.div("ws-host");
    private final InvestmentRequestService requests;
    /** The menu text that shows how many requests are waiting, for users who handle them. */
    private Span requestsLabel;

    public MainLayout(DataSourceProperties dataSource, MoneyFormat money, Company company, SignedInUser user,
                      InvestmentRequestService requests) {
        addClassName("explorer");

        Image mark = new Image("branding/bizora-favicon.svg", "");
        mark.addClassName("brand-mark");
        RouterLink brand = new RouterLink(HomeView.class);
        brand.add(mark);
        company.name().ifPresentOrElse(
                name -> {
                    Span companyName = Ui.text("brand-company", name);
                    companyName.setTitle(name);
                    brand.add(Ui.div("brand-copy", companyName, Ui.text("brand-product", "Bizora")));
                    brand.addClassName("with-company");
                },
                () -> brand.add(Ui.text("brand-name", "bizora")));
        brand.addClassName("brand");
        brand.getElement().setAttribute("aria-label", Ui.translate("{0} home", company.displayName()));

        List<RouterLink> investing = new ArrayList<>();
        if (user.may(Permission.INVESTMENT_VIEW_ALL)) {
            investing.add(link("All investments", Ui.folder(FluentIcon.INVESTMENTS), InvestmentsView.class,
                    (routerLink, event) -> event.getLocation().getPath().startsWith("investment")));
        }
        if (user.isInvestor()) {
            investing.add(link("Investor", Ui.folder(FluentIcon.USER), InvestorView.class,
                    HighlightConditions.sameLocation()));
        }
        if (user.may(Permission.INVESTMENT_REQUEST_MANAGE)) {
            RouterLink link = link("Requests", Ui.folder(FluentIcon.INVESTMENTS), RequestsView.class,
                    HighlightConditions.sameLocation());
            investing.add(link);
            link.getChildren().filter(Span.class::isInstance).map(Span.class::cast).findFirst()
                    .ifPresent(label -> requestsLabel = label);
        }
        this.requests = requests;
        List<RouterLink> administration = new ArrayList<>();
        if (user.may(Permission.USER_VIEW)) {
            administration.add(link("Users", Ui.folder(FluentIcon.USER), UsersView.class,
                    HighlightConditions.sameLocation()));
        }
        if (user.may(Permission.ROLE_VIEW)) {
            administration.add(link("Roles", Ui.folder(FluentIcon.SETTINGS), RolesView.class,
                    HighlightConditions.sameLocation()));
        }

        Nav nav = new Nav(
                new UserMenu(Objects.requireNonNullElse(dataSource.getUrl(), ""), money, company, user),
                link("Home", ColorIcon.HOME.create(), HomeView.class, HighlightConditions.sameLocation()),
                link("Sales", Ui.folder(FluentIcon.SALES), SalesView.class,
                        HighlightConditions.sameLocation()));
        if (user.may(Permission.PRODUCT_VIEW)) {
            nav.addComponentAtIndex(2, link("Products", Ui.folder(FluentIcon.PRODUCTS), ProductsView.class,
                    HighlightConditions.locationPrefix()));
        }
        if (user.may(Permission.LOAN_VIEW)) {
            nav.add(link("Loans", Ui.folder(FluentIcon.MONEY_OUT), LoansView.class,
                    HighlightConditions.sameLocation()));
        }
        if (!investing.isEmpty()) {
            // After Home.
            nav.addComponentAtIndex(2, navGroup("Investments", investing));
        }
        if (!administration.isEmpty()) {
            nav.add(navGroup("Administration", administration));
        }
        nav.add(signOutLink(user));
        nav.addClassName("navpane");
        nav.getElement().setAttribute("aria-label", Ui.translate("Navigation"));

        add(brand, nav, page);
    }

    private static RouterLink link(String label, Component icon, Class<? extends Component> view,
                                   HighlightCondition<RouterLink> highlight) {
        RouterLink link = new RouterLink(view);
        link.add(Ui.div("nav-icon", icon), Ui.text("nav-label", label));
        link.addClassName("nav-link");
        link.setHighlightCondition(highlight);
        return link;
    }

    /** A tree branch of the menu that can be collapsed; it starts expanded. */
    private static NativeDetails navGroup(String label, List<RouterLink> links) {
        NativeDetails group = new NativeDetails(Ui.div("nav-branch",
                Ui.div("nav-chevron", FluentIcon.CHEVRON_DOWN.create()), Ui.text("", label)),
                Ui.div("nav-children", links.toArray(Component[]::new)));
        group.addClassName("nav-group");
        group.setOpen(true);
        return group;
    }

    private static NativeButton signOutLink(SignedInUser user) {
        NativeButton signOut = new NativeButton();
        signOut.add(Ui.div("nav-icon", FluentIcon.SIGN_OUT.create()), Ui.text("nav-label", "Sign out"));
        signOut.addClassNames("nav-link", "nav-signout");
        signOut.addClickListener(event -> user.signOut());
        return signOut;
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        page.removeAll();
        page.getElement().appendChild(content.getElement());
        refreshRequestCount();
    }

    /** Shows how many requests are still waiting for an answer. */
    public void refreshRequestCount() {
        if (requestsLabel != null) {
            long pending = requests.pendingCount();
            requestsLabel.setText(pending == 0 ? Ui.translate("Requests")
                    : Ui.translate("Requests ({0})", pending));
        }
    }
}
