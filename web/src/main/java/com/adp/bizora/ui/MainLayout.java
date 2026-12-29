package com.adp.bizora.ui;

import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.Company;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.investment.InvestmentsView;
import com.adp.bizora.ui.signin.CurrentUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.router.HighlightCondition;
import com.vaadin.flow.router.HighlightConditions;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;
import org.springframework.beans.factory.annotation.Value;

/**
 * The app window: the brand and the page's address bar across the top, the navigation pane with the
 * user menu on the left, and the page on a sheet beside it. On small screens the navigation pane
 * becomes a bar along the bottom.
 */
public class MainLayout extends Div implements RouterLayout {

    private final Div page = Ui.div("ws-host");

    public MainLayout(@Value("${spring.datasource.url:}") String databaseUrl, MoneyFormat money, Company company) {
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
        brand.getElement().setAttribute("aria-label", company.displayName() + " home");

        Nav nav = new Nav(
                new UserMenu(databaseUrl, money, company),
                link("Home", ColorIcon.HOME.create(), HomeView.class, HighlightConditions.sameLocation()),
                link("Investments", Ui.folder(FluentIcon.INVESTMENTS), InvestmentsView.class,
                        (routerLink, event) -> {
                            String path = event.getLocation().getPath();
                            return path.startsWith("investment");
                        }),
                link("Products", Ui.folder(FluentIcon.PRODUCTS), ProductsView.class, HighlightConditions.sameLocation()),
                link("Sales", Ui.folder(FluentIcon.SALES), SalesView.class, HighlightConditions.sameLocation()),
                signOutLink());
        nav.addClassName("navpane");
        nav.getElement().setAttribute("aria-label", "Navigation");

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

    private static NativeButton signOutLink() {
        NativeButton signOut = new NativeButton();
        signOut.add(Ui.div("nav-icon", FluentIcon.SIGN_OUT.create()), Ui.text("nav-label", "Sign out"));
        signOut.addClassNames("nav-link", "nav-signout");
        signOut.addClickListener(event -> CurrentUser.signOut());
        return signOut;
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        page.removeAll();
        page.getElement().appendChild(content.getElement());
    }
}
