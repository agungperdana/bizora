package com.adp.bizora.ui.products;

import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;

class ProductForm extends Dialog {
    private static final Logger LOG = LoggerFactory.getLogger(ProductForm.class);
    private final Div fields = Ui.div("form-stack product-form-fields");
    private final Span error = Ui.text("dialog-error", "");

    ProductForm(String title) {
        addClassName("app-dialog");
        setHeaderTitle(Ui.translate(title));
        error.getElement().setAttribute("role", "alert");
        add(fields, error);
        getFooter().add(new Button(Ui.translate("Cancel"), event -> close()));
    }

    void fields(Component... components) { fields.add(components); }

    void save(Runnable operation, Runnable onSaved) {
        save("Save", operation, onSaved);
    }

    void save(String label, Runnable operation, Runnable onSaved) {
        Button save = new Button(Ui.translate(label), event -> {
            try {
                operation.run();
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            } catch (DataAccessException e) {
                LOG.error("Product management database operation failed", e);
                error.setText(Ui.translate("The record could not be saved. Refresh and try again."));
                return;
            }
            close();
            Notifications.success("Changes saved.");
            onSaved.run();
        });
        save.addClassName("accent-button");
        getFooter().add(save);
    }
}
