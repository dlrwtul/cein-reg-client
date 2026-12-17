package io.mosip.registration.util.control.impl;

import io.mosip.registration.entity.Template;
import io.mosip.registration.repositories.TemplateRepository;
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

        // SamaID: the consent text is long, so it sits in an accordion that is folded by default; the
        // applicant opens it to read. The language is only named when several were selected.
        String title = String.join(RegistrationConstants.SLASH, labels);

        ResourceBundle resourceBundle = ResourceBundle.getBundle(RegistrationConstants.LABELS, Locale.getDefault());
        final List<String> languages = getRegistrationDTo().getSelectedLanguagesByApplicant();
        languages.forEach(langCode -> {
            final VBox block = new VBox(6);
            block.setId(uiFieldDTO.getId() + langCode);
            block.getChildren().add(buildWebView(langCode));
            changeNodeOrientation(block, langCode);

            String header = title;
            if (languages.size() > 1 && resourceBundle.containsKey(langCode)) {
                header = (title.isBlank() ? "" : title + " \u00B7 ") + resourceBundle.getString(langCode);
            }
            javafx.scene.control.TitledPane pane = new javafx.scene.control.TitledPane(header.isBlank() ? uiFieldDTO.getId() : header, block);
            pane.getStyleClass().add("ceinAccordion");
            pane.setExpanded(false);
            pane.setAnimated(true);
            pane.setMaxWidth(Double.MAX_VALUE);
            changeNodeOrientation(pane, langCode);
            vBox.getChildren().add(pane);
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
            // text configured for this deployment (mosip.registration.cein.consent-text[.<lang>]), if any
            String configured = io.mosip.registration.cein.CeinSettings.getString(
                    "mosip.registration.cein.consent-text." + langCode,
                    io.mosip.registration.cein.CeinSettings.getString("mosip.registration.cein.consent-text", ""));
            if (!configured.trim().isEmpty()) {
                content = "<html><body style=\"font-family:sans-serif;color:#0E1A24\">" + configured + "</body></html>";
            }
        }
        if (content == null || content.trim().isEmpty()) {
            LOGGER.error("Template {} gave no content in {} language", this.uiFieldDTO.getTemplateName(), langCode);
            content = "<html><body style=\"font-family:sans-serif;color:#4A5866\"><p>"
                    + "Texte indisponible (mod\u00e8le : " + this.uiFieldDTO.getTemplateName() + ")</p></body></html>";
        }
        contentHash.put(langCode, CryptoUtil.computeFingerPrint(content, null));
        // the box follows the height of the text (scrolls beyond 420 px); measured again when the
        // accordion is opened, as a folded WebView has no layout
        final Runnable measure = () -> {
            try {
                Object height = webView.getEngine()
                        .executeScript("Math.max(document.body.scrollHeight, document.documentElement.scrollHeight)");
                if (height instanceof Number && ((Number) height).doubleValue() > 0) {
                    webView.setPrefHeight(Math.max(140, Math.min(420, ((Number) height).doubleValue() + 16)));
                }
            } catch (Exception exception) {
                LOGGER.debug("Unable to measure the content of {}", uiFieldDTO.getId());
            }
        };
        webView.getEngine().getLoadWorker().stateProperty().addListener((observable, oldState, state) -> {
            if (state == javafx.concurrent.Worker.State.SUCCEEDED) {
                measure.run();
            }
        });
        webView.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene != null) {
                javafx.application.Platform.runLater(measure);
            }
        });
        webView.visibleProperty().addListener((observable, was, visible) -> {
            if (visible) {
                javafx.application.Platform.runLater(measure);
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
     * SamaID: the registration language is forced to French, but the server may only provide the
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
            if (candidate.equals(langCode) && (content == null || content.trim().isEmpty()
                    || content.contains("Template Name not set"))) {
                // no template in the applicant's language: the text configured or bundled for this
                // language comes before a template in another language (the applicant must read his own)
                String local = localConsentText(langCode);
                if (local != null) {
                    LOGGER.warn("Template {} is empty in {} language, showing the configured / bundled text",
                            this.uiFieldDTO.getTemplateName(), langCode);
                    return local;
                }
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

    /** SamaID: text configured for this deployment, else the bundled default of the language; null if none. */
    private String localConsentText(String langCode) {
        String text = io.mosip.registration.cein.CeinSettings.getString(
                "mosip.registration.cein.consent-text." + langCode,
                io.mosip.registration.cein.CeinSettings.getString("mosip.registration.cein.consent-text", ""));
        if (text == null || text.trim().isEmpty()) {
            try {
                java.util.ResourceBundle bundle = io.mosip.registration.context.ApplicationContext.getBundle(langCode, RegistrationConstants.LABELS);
                if (bundle != null && bundle.containsKey("ceinConsentDefault")) {
                    text = bundle.getString("ceinConsentDefault");
                }
            } catch (RuntimeException e) {
                LOGGER.debug("No bundled consent text for {}", langCode);
            }
        }
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return "<html><body style=\"font-family:sans-serif;color:#0E1A24;line-height:1.5\">" + text + "</body></html>";
    }

    private String buildContent(String langCode) {
        String templateText = DEFAULT_TEMPLATE;
        try {
            LOGGER.info("Fetching template {} to prepare webview content in {} language",
                    this.uiFieldDTO.getTemplateName(), langCode);
            String found = null;
            try {
                found = templateService.getHtmlTemplate(this.uiFieldDTO.getTemplateName(), langCode);
            } catch (RegBaseCheckedException e) {
                LOGGER.error("Template {} not found in {} language", this.uiFieldDTO.getTemplateName(), langCode);
            }
            if (found == null || found.trim().isEmpty()) {
                // the UI spec names the template, the service searches the template type code: look at
                // the name and the code, whatever their case or separators
                found = looseTemplate(langCode);
            }
            if (found == null || found.trim().isEmpty()) {
                return null;
            }
            templateText = found;
            Writer writer = new StringWriter();
            TemplateManager templateManager = templateManagerBuilder.build();
            InputStream inputStream = templateManager.merge(new ByteArrayInputStream(
                            templateText.getBytes(StandardCharsets.UTF_8)),
                    getRegistrationDTo().getMVELDataContext());
            IOUtils.copy(inputStream, writer, StandardCharsets.UTF_8);
            return writer.toString();
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to build HTMLFxControl", e);
        }
        return templateText;
    }

    private static String simplify(String text) {
        return text == null ? "" : text.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    /** Active or not, by template type code or name, ignoring case and separators. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private String looseTemplate(String langCode) {
        try {
            TemplateRepository repository = ClientApplication.getApplicationContext().getBean(TemplateRepository.class);
            String wanted = simplify(this.uiFieldDTO.getTemplateName());
            List<Template> all = repository.findAll();
            List<Template> matches = new ArrayList<>();
            for (Template template : all) {
                if (langCode.equalsIgnoreCase(template.getLangCode()) && !wanted.isEmpty()
                        && (simplify(template.getTemplateTypeCode()).startsWith(wanted)
                                || simplify(template.getName()).equals(wanted))) {
                    matches.add(template);
                }
            }
            if (matches.isEmpty() && !wanted.isEmpty()) {
                // second pass: the wanted name is part of the code or of the name
                for (Template template : all) {
                    if (langCode.equalsIgnoreCase(template.getLangCode())
                            && (simplify(template.getTemplateTypeCode()).contains(wanted)
                                    || simplify(template.getName()).contains(wanted))) {
                        matches.add(template);
                    }
                }
            }
            if (matches.isEmpty() && wanted.contains("consent")) {
                // third pass: any consent template of this language
                for (Template template : all) {
                    if (langCode.equalsIgnoreCase(template.getLangCode())
                            && (simplify(template.getTemplateTypeCode()).contains("consent")
                                    || simplify(template.getName()).contains("consent"))) {
                        matches.add(template);
                    }
                }
            }
            if (matches.isEmpty()) {
                StringBuilder known = new StringBuilder();
                for (Template template : all) {
                    String code = simplify(template.getTemplateTypeCode()) + simplify(template.getName());
                    if (code.contains("consent") || code.contains(wanted)) {
                        known.append(template.getTemplateTypeCode()).append('/').append(template.getName()).append('/')
                                .append(template.getLangCode()).append('/').append(template.getIsActive()).append(' ');
                    }
                }
                LOGGER.warn("No template matches {} in {} language ({} templates in the database). Close ones: {}",
                        this.uiFieldDTO.getTemplateName(), langCode, all.size(), known);
                return null;
            }
            matches.sort(java.util.Comparator.comparing(Template::getId));
            StringBuilder text = new StringBuilder();
            matches.forEach(template -> text.append(template.getFileText()));
            LOGGER.info("Template {} found by name/code in {} language ({} part(s))", this.uiFieldDTO.getTemplateName(),
                    langCode, matches.size());
            return text.toString();
        } catch (RuntimeException e) {
            LOGGER.error("Unable to look for the template {}", this.uiFieldDTO.getTemplateName(), e);
            return null;
        }
    }

    private void addListeners(Document document) {
        //TODO
    }
}
