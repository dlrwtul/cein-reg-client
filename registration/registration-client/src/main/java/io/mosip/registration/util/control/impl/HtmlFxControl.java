package io.mosip.registration.util.control.impl;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.*;

import io.mosip.commons.packet.dto.packet.SimpleDto;
import io.mosip.kernel.core.util.CryptoUtil;
import io.mosip.registration.constants.RegistrationConstants;
import io.mosip.registration.controller.ClientApplication;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.apache.commons.io.IOUtils;
import org.w3c.dom.Document;


import io.mosip.registration.dto.mastersync.GenericDto;
import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.kernel.core.templatemanager.spi.TemplateManager;
import io.mosip.kernel.core.templatemanager.spi.TemplateManagerBuilder;
import io.mosip.registration.audit.AuditManagerService;
import io.mosip.registration.config.AppConfig;
import io.mosip.registration.constants.AuditEvent;
import io.mosip.registration.constants.AuditReferenceIdTypes;
import io.mosip.registration.constants.Components;
import io.mosip.registration.context.SessionContext;
import io.mosip.registration.controller.Initialization;
import io.mosip.registration.dto.schema.UiFieldDTO;
import io.mosip.registration.exception.RegBaseCheckedException;
import io.mosip.registration.service.template.TemplateService;
import io.mosip.registration.util.control.FxControl;
import javafx.scene.Node;
import javafx.scene.web.WebView;

/**
 * Builds HTML content based on the provided templateName in the first language
 * select in the order of selection.
 *
 */
public class HtmlFxControl extends FxControl {

    private static final Logger LOGGER = AppConfig.getLogger(HtmlFxControl.class);
    private static final String DEFAULT_TEMPLATE = "<!DOCTYPE html><html><body><h1>Template Name not set !!</h1></body></html>";
    private TemplateManagerBuilder templateManagerBuilder;
    private TemplateService templateService;
    private Map<String, String> contentHash = null;

    public HtmlFxControl() {
        org.springframework.context.ApplicationContext applicationContext = ClientApplication.getApplicationContext();
        auditFactory = applicationContext.getBean(AuditManagerService.class);
        templateManagerBuilder = applicationContext.getBean(TemplateManagerBuilder.class);
        templateService = applicationContext.getBean(TemplateService.class);
        contentHash = new HashMap<>();
    }

    @Override
    public FxControl build(UiFieldDTO uiFieldDTO) {
        this.uiFieldDTO = uiFieldDTO;
        this.control = this;

        final VBox vBox = new VBox();
        vBox.setId(this.uiFieldDTO.getId());
        vBox.setSpacing(2);

        List<String> labels = new ArrayList<>();
        getRegistrationDTo().getSelectedLanguagesByApplicant().forEach(langCode -> {
            labels.add(this.uiFieldDTO.getLabel().get(langCode));
        });
        labels.removeAll(Collections.singletonList(null));

        // CEIN: the text of the server template is shown directly in a bordered box (no accordion);
        // the language is only named when several languages were selected
        String title = String.join(RegistrationConstants.SLASH, labels);
        if (!title.isBlank()) {
            Label label = new Label(title);
            label.getStyleClass().addAll(RegistrationConstants.DEMOGRAPHIC_FIELD_LABEL, "ceinFieldLabel");
            vBox.getChildren().add(label);
        }

        ResourceBundle resourceBundle = ResourceBundle.getBundle(RegistrationConstants.LABELS, Locale.getDefault());
        final List<String> languages = getRegistrationDTo().getSelectedLanguagesByApplicant();
        languages.forEach(langCode -> {
            final VBox block = new VBox(6);
            block.setId(uiFieldDTO.getId() + langCode);
            if (languages.size() > 1 && resourceBundle.containsKey(langCode)) {
                Label language = new Label(resourceBundle.getString(langCode));
                language.getStyleClass().add("ceinOverline");
                block.getChildren().add(language);
            }
            block.getChildren().add(buildWebView(langCode));
            changeNodeOrientation(block, langCode);
            vBox.getChildren().add(block);
        });

        this.node = vBox;

        auditFactory.audit(AuditEvent.REG_HTML_FX_CONTROL, Components.REG_DEMO_DETAILS, SessionContext.userId(),
                AuditReferenceIdTypes.USER_ID.getReferenceTypeId());

        return this.control;
    }

    @Override
    public void setData(Object data) {
        if (this.uiFieldDTO.getType().equalsIgnoreCase(RegistrationConstants.SIMPLE_TYPE)) {
            List<SimpleDto> values = new ArrayList<SimpleDto>();
            for (String langCode : getRegistrationDTo().getSelectedLanguagesByApplicant()) {
               values.add(new SimpleDto(langCode, contentHash.get(langCode)));
            }
            getRegistrationDTo().addDemographicField(uiFieldDTO.getId(), values);

        } else {
            getRegistrationDTo().addDemographicField(uiFieldDTO.getId(),
                    contentHash.get(getRegistrationDTo().getSelectedLanguagesByApplicant().get(0)));
        }
    }

    @Override
    public void fillData(Object data) {
    }

    @Override
    public Object getData() {
        return getRegistrationDTo().getDemographics().get(uiFieldDTO.getId());
    }

    @Override
    public boolean isValid() {
        return !contentHash.isEmpty();
    }

    @Override
    public boolean isEmpty() {
        return contentHash.isEmpty();
    }

    @Override
    public List<GenericDto> getPossibleValues(String langCode) {
        return null;
    }

    @Override
    public void setListener(Node node) {
    }

    @Override
    public void selectAndSet(Object data) {
    }

    private VBox buildWebView(String langCode) {
        VBox vbox = new VBox();
        vbox.getStyleClass().add("ceinConsentBox");
        final WebView webView = new WebView();
        webView.setId(uiFieldDTO.getId());
        webView.setMinHeight(140);
        webView.setPrefHeight(260);
        webView.setMaxHeight(420);
        webView.setContextMenuEnabled(false);
        String content = getContent(langCode);
        if (content == null || content.trim().isEmpty()) {
            LOGGER.error("Template {} gave no content in {} language", this.uiFieldDTO.getTemplateName(), langCode);
            content = "<html><body style=\"font-family:sans-serif;color:#4A5866\"><p>"
                    + "Texte indisponible (mod\u00e8le : " + this.uiFieldDTO.getTemplateName() + ")</p></body></html>";
        }
        contentHash.put(langCode, CryptoUtil.computeFingerPrint(content, null));
        // the box follows the height of the text (scrolls beyond 420 px)
        webView.getEngine().getLoadWorker().stateProperty().addListener((observable, oldState, state) -> {
            if (state == javafx.concurrent.Worker.State.SUCCEEDED) {
                try {
                    Object height = webView.getEngine()
                            .executeScript("Math.max(document.body.scrollHeight, document.documentElement.scrollHeight)");
                    if (height instanceof Number) {
                        webView.setPrefHeight(Math.max(140, Math.min(420, ((Number) height).doubleValue() + 16)));
                    }
                } catch (Exception exception) {
                    LOGGER.debug("Unable to measure the content of {}", uiFieldDTO.getId());
                }
            }
        });
        webView.getEngine().loadContent(content);
        webView.getEngine()
                .documentProperty()
                .addListener((observableValue, oldValue, document) -> addListeners(document));
        changeNodeOrientation(webView, langCode);
        vbox.getChildren().add(webView);
        return vbox;
    }

    /**
     * CEIN: the registration language is forced to French, but the server may only provide the
     * template (consent, ...) in other languages: when it is empty in the requested language, the
     * other languages are tried so that the applicant always sees a text.
     */
    private String getContent(String langCode) {
        List<String> candidates = new ArrayList<>();
        candidates.add(langCode);
        for (String other : new String[] { "fra", "eng", "ara" }) {
            if (!candidates.contains(other)) {
                candidates.add(other);
            }
        }
        String first = null;
        for (String candidate : candidates) {
            String content = buildContent(candidate);
            if (first == null) {
                first = content;
            }
            if (content != null && !content.trim().isEmpty() && !content.contains("Template Name not set")) {
                if (!candidate.equals(langCode)) {
                    LOGGER.warn("Template {} is empty in {} language, showing the {} version", 
                            this.uiFieldDTO.getTemplateName(), langCode, candidate);
                }
                return content;
            }
        }
        return first;
    }

    private String buildContent(String langCode) {
        String templateText = DEFAULT_TEMPLATE;
        try {
            LOGGER.info("Fetching template {} to prepare webview content in {} language",
                    this.uiFieldDTO.getTemplateName(), langCode);
            templateText = templateService.getHtmlTemplate(this.uiFieldDTO.getTemplateName(), langCode);
            if (templateText == null || templateText.trim().isEmpty()) {
                return null;
            }
            Writer writer = new StringWriter();
            TemplateManager templateManager = templateManagerBuilder.build();
            InputStream inputStream = templateManager.merge(new ByteArrayInputStream(
                            templateText.getBytes(StandardCharsets.UTF_8)),
                    getRegistrationDTo().getMVELDataContext());
            IOUtils.copy(inputStream, writer, StandardCharsets.UTF_8);
            return writer.toString();
        } catch (RegBaseCheckedException | IOException e) {
            LOGGER.error("Failed to build HTMLFxControl", e);
        }
        return templateText;
    }

    private void addListeners(Document document) {
        //TODO
    }
}
