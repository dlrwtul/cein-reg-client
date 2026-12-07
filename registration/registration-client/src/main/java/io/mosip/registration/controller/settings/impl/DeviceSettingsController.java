package io.mosip.registration.controller.settings.impl;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

import io.mosip.kernel.core.cbeffutil.jaxbclasses.SingleType;
import io.mosip.kernel.core.exception.ExceptionUtils;
import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.registration.api.docscanner.DeviceType;
import io.mosip.registration.api.docscanner.DocScannerFacade;
import io.mosip.registration.api.docscanner.dto.DocScanDevice;
import io.mosip.registration.config.AppConfig;
import io.mosip.registration.constants.RegistrationConstants;
import io.mosip.registration.constants.RegistrationUIConstants;
import io.mosip.registration.context.ApplicationContext;
import io.mosip.registration.context.SessionContext;
import io.mosip.registration.controller.BaseController;
import io.mosip.registration.controller.reg.DocumentScanController;
import io.mosip.registration.controller.settings.SettingsInterface;
import io.mosip.registration.dto.BiometricDeviceInfo;
import io.mosip.registration.dto.ScanDeviceInfo;
import io.mosip.registration.exception.RegBaseCheckedException;
import io.mosip.registration.mdm.dto.MdmBioDevice;
import io.mosip.registration.mdm.service.impl.MosipDeviceSpecificationFactory;
import javafx.concurrent.Service;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import java.util.ArrayList;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

@Controller
public class DeviceSettingsController extends BaseController implements SettingsInterface {

	/**
	 * Instance of {@link Logger}
	 */
	private static final Logger LOGGER = AppConfig.getLogger(DeviceSettingsController.class);

	@FXML
	private Label headerLabel;

	@FXML
	private GridPane subContentGridPane;

	@FXML
	private VBox contentPane;

	// SamaID: "N devices ready" line of the detection card
	@FXML
	private Label ceinDeviceSummary;
	private int ceinReady;
	private int ceinMissing;

	@FXML
	private TextField fromPort;

	@FXML
	private TextField toPort;

	@FXML
	private Button submit;

	@FXML
	private StackPane progressIndicatorPane;

	@FXML
	private ProgressIndicator progressIndicator;

	@Autowired
	private MosipDeviceSpecificationFactory mosipDeviceSpecificationFactory;

	@Autowired
	private DocScannerFacade docScannerFacade;

	@Autowired
	private DocumentScanController documentScanController;

	@Override
	public void setHeaderLabel(String headerLabel) {
		LOGGER.info("Setting header label as {}", headerLabel);

		this.headerLabel.setText(headerLabel);
		setContent();
	}

	@Override
	public HBox getShortCut(String shortcutIcon) {
		try {
			HBox shortCutHbox = new HBox();
			shortCutHbox.setAlignment(Pos.TOP_CENTER);

			HBox devicesHBox = new HBox();
			devicesHBox.setAlignment(Pos.CENTER);
			devicesHBox.setSpacing(10);
			devicesHBox.getStyleClass().add("deviceDetailsHBox");

			ImageView fpDeviceImage = new ImageView(
					getImage(getImageByDeviceStatus(RegistrationConstants.FINGERPRINT_DEVICE_KEY), true));
			fpDeviceImage.setFitHeight(35);
			fpDeviceImage.setFitWidth(35);

			ImageView irisDeviceImage = new ImageView(
					getImage(getImageByDeviceStatus(RegistrationConstants.IRIS_DEVICE_KEY), true));
			irisDeviceImage.setFitHeight(35);
			irisDeviceImage.setFitWidth(35);

			ImageView faceDeviceImage = new ImageView(
					getImage(getImageByDeviceStatus(RegistrationConstants.FACE_DEVICE_KEY), true));
			faceDeviceImage.setFitHeight(35);
			faceDeviceImage.setFitWidth(35);

			devicesHBox.getChildren().addAll(fpDeviceImage, irisDeviceImage, faceDeviceImage);

			ImageView refreshImage = new ImageView(getImage(RegistrationConstants.REFRESH_ICON, true));
			refreshImage.setFitHeight(15);
			refreshImage.setFitWidth(15);
			refreshImage.setOnMouseClicked(event -> {
				refreshDeviceStatus(fpDeviceImage, irisDeviceImage, faceDeviceImage);
			});
			Tooltip tooltip = new Tooltip(
					applicationContext.getApplicationLanguageLabelBundle().getString("refreshStatus"));
			Tooltip.install(refreshImage, tooltip);

			shortCutHbox.getChildren().addAll(devicesHBox, refreshImage);
			return shortCutHbox;
		} catch (RegBaseCheckedException e) {
			LOGGER.error("Exception while getting image");
		}
		return null;
	}

	private String getImageByDeviceStatus(String deviceType) {
		switch (deviceType.toLowerCase()) {
		case RegistrationConstants.FINGERPRINT_DEVICE_KEY:
			if (isDeviceAvailable(deviceType)) {
				return RegistrationConstants.FP_DEVICE_CONNECTED_IMG;
			} else {
				return RegistrationConstants.FP_DEVICE_DISCONNECTED_IMG;
			}
		case RegistrationConstants.IRIS_DEVICE_KEY:
			if (isDeviceAvailable(deviceType)) {
				return RegistrationConstants.IRIS_DEVICE_CONNECTED_IMG;
			} else {
				return RegistrationConstants.IRIS_DEVICE_DISCONNECTED_IMG;
			}
		case RegistrationConstants.FACE_DEVICE_KEY:
			if (isDeviceAvailable(deviceType)) {
				return RegistrationConstants.FACE_DEVICE_CONNECTED_IMG;
			} else {
				return RegistrationConstants.FACE_DEVICE_DISCONNECTED_IMG;
			}
		}
		return null;
	}

	private boolean isDeviceAvailable(String deviceType) {
		try {
			return mosipDeviceSpecificationFactory.isDeviceAvailable(deviceType);
		} catch (RegBaseCheckedException exception) {
			LOGGER.error("Exception in searching for device", exception);
			return false;
		}
	}

	private void refreshDeviceStatus(ImageView fpDeviceImage, ImageView irisDeviceImage, ImageView faceDeviceImage) {
		try {
			fpDeviceImage
					.setImage(getImage(getImageByDeviceStatus(RegistrationConstants.FINGERPRINT_DEVICE_KEY), true));
			irisDeviceImage.setImage(getImage(getImageByDeviceStatus(RegistrationConstants.IRIS_DEVICE_KEY), true));
			faceDeviceImage.setImage(getImage(getImageByDeviceStatus(RegistrationConstants.FACE_DEVICE_KEY), true));
		} catch (RegBaseCheckedException exception) {
			LOGGER.error("Exception in searching for device", exception);
		}
	}

	public void modifyPortRange() {
		if (validatePort(fromPort.getText()) && validatePort(toPort.getText())
				&& Integer.parseInt(toPort.getText()) > Integer.parseInt(fromPort.getText())) {
			ApplicationContext.setGlobalConfigValueOf(RegistrationConstants.MDM_START_PORT_RANGE, fromPort.getText());
			ApplicationContext.setGlobalConfigValueOf(RegistrationConstants.MDM_END_PORT_RANGE, toPort.getText());
			io.mosip.registration.cein.CeinSettings.portRangeChangedByOperator();
			SessionContext.map().put(RegistrationConstants.ISPAGE_NAVIGATION_ALERT_REQ,
					RegistrationConstants.ENABLE);
			generateAlert(RegistrationConstants.ALERT_INFORMATION,
					RegistrationUIConstants.getMessageLanguageSpecific("PORT_RANGE_MODIFIED_SUCCESSFULLY"));
		} else {
			generateAlert(RegistrationConstants.ERROR,
					RegistrationUIConstants.getMessageLanguageSpecific("INVALID_PORT_RANGE"));
			fromPort.setText((String) ApplicationContext.map().get(RegistrationConstants.MDM_START_PORT_RANGE));
			toPort.setText((String) ApplicationContext.map().get(RegistrationConstants.MDM_END_PORT_RANGE));
		}
	}

	public void scanForDevices() {
		getStage().getScene().getRoot().setDisable(true);
		progressIndicatorPane.setVisible(true);

		Service<Boolean> taskService = new Service<Boolean>() {
			@Override
			protected Task<Boolean> createTask() {
				return new Task<Boolean>() {
					/*
					 * (non-Javadoc)
					 * 
					 * @see javafx.concurrent.Task#call()
					 */
					@Override
					protected Boolean call() {
						try {
							mosipDeviceSpecificationFactory.initializeDeviceMap(false);
							return true;
						} catch (Exception exception) {
							LOGGER.error("Exception while scanning for devices", exception);
							return false;
						}
					}
				};
			}
		};

		progressIndicator.progressProperty().bind(taskService.progressProperty());
		taskService.start();
		taskService.setOnSucceeded(event -> {
			if (taskService.getValue()) {
				contentPane.getChildren().clear();
				setContent();
			}
			getStage().getScene().getRoot().setDisable(false);
			progressIndicatorPane.setVisible(false);
			LOGGER.info("Device search completed");
		});
		taskService.setOnFailed(event -> {
			getStage().getScene().getRoot().setDisable(false);
			progressIndicatorPane.setVisible(false);
			LOGGER.info("Device search failed and stopped");
		});
	}

	private boolean validatePort(String text) {
		return text.matches(RegistrationConstants.PORT_RANGE_REGEX);
	}

	private void setContent() {
		try {
			int columnsCount = 0;
			fromPort.setText((String) ApplicationContext.map().get(RegistrationConstants.MDM_START_PORT_RANGE));
			toPort.setText((String) ApplicationContext.map().get(RegistrationConstants.MDM_END_PORT_RANGE));
			fromPort.textProperty().addListener((observable, oldValue, newValue) -> {
				SessionContext.map().put(RegistrationConstants.ISPAGE_NAVIGATION_ALERT_REQ,
						RegistrationConstants.DISABLE);
				submit.setVisible(true);
			});
			toPort.textProperty().addListener((observable, oldValue, newValue) -> {
				SessionContext.map().put(RegistrationConstants.ISPAGE_NAVIGATION_ALERT_REQ,
						RegistrationConstants.DISABLE);
				submit.setVisible(true);
			});
			Map<String, List<MdmBioDevice>> biometricDevices = MosipDeviceSpecificationFactory.getAvailableDeviceInfo();
			columnsCount = biometricDevices.size();
			List<DocScanDevice> scannerDevices = docScannerFacade.getConnectedDevices();
			if (!scannerDevices.isEmpty()) {
				++columnsCount;
			}
			if (applicationContext.isPrimaryLanguageRightToLeft()) {
				subContentGridPane.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
			}
			GridPane gridPane = createGridPane(columnsCount);
			addContentToGridPane(gridPane, biometricDevices, scannerDevices);
			contentPane.getChildren().setAll(gridPane);
			
			SessionContext.map().put(RegistrationConstants.ISPAGE_NAVIGATION_ALERT_REQ,
					RegistrationConstants.ENABLE);
		} catch (RegBaseCheckedException exception) {
			LOGGER.error(String.format("%s -> Exception while Opening Settings page  %s -> %s",
					RegistrationConstants.USER_REG_SCAN_EXP, exception.getMessage(),
					ExceptionUtils.getStackTrace(exception)));

			generateAlert(RegistrationConstants.ERROR,
					RegistrationUIConstants.getMessageLanguageSpecific("UNABLE_LOAD_SETTINGS_PAGE"));
		}
	}

	private GridPane createGridPane(int size) {
		// SamaID (design "Peripheriques"): device cards, two per row
		GridPane gridPane = new GridPane();
		gridPane.setAlignment(Pos.TOP_CENTER);
		gridPane.setHgap(16);
		gridPane.setVgap(16);
		for (int i = 0; i < 2; i++) {
			ColumnConstraints column = new ColumnConstraints();
			column.setPercentWidth(50);
			column.setHgrow(javafx.scene.layout.Priority.ALWAYS);
			gridPane.getColumnConstraints().add(column);
		}
		return gridPane;
	}

	private void addContentToGridPane(GridPane gridPane, Map<String, List<MdmBioDevice>> biometricDevices,
			List<DocScanDevice> scannerDevices) throws RegBaseCheckedException {
		int index = 0;
		ceinReady = 0;
		ceinMissing = 0;
		for (Entry<String, List<MdmBioDevice>> entry : biometricDevices.entrySet()) {
			index = addCard(gridPane, index, createDevicePane("biometricDevice", entry.getKey(), entry.getValue(), null));
		}
		// a card for each kind of device that was not detected, so that the operator sees what is missing
		for (String kind : new String[] { SingleType.FINGER.value(), SingleType.IRIS.value(), SingleType.FACE.value() }) {
			boolean present = biometricDevices.keySet().stream().anyMatch(k -> k.toLowerCase().contains(kind.toLowerCase()));
			if (!present) {
				index = addCard(gridPane, index, createDevicePane("biometricDevice", kind, new ArrayList<>(), null));
			}
		}
		addCard(gridPane, index, createDevicePane("scannerDevice", "scanner", null, scannerDevices));
		if (ceinDeviceSummary != null) {
			java.util.ResourceBundle labels = applicationContext.getApplicationLanguageLabelBundle();
			ceinDeviceSummary.setText(java.text.MessageFormat.format(labels.getString(ceinMissing == 0 ? "ceinDevSummaryAll" : "ceinDevSummary"),
					ceinReady, ceinMissing));
			ceinDeviceSummary.getStyleClass().removeAll("ceinDeviceOk", "ceinDeviceMissing");
			ceinDeviceSummary.getStyleClass().add(ceinMissing == 0 ? "ceinDeviceOk" : "ceinDeviceMissing");
		}
	}

	private static String deviceIcon(String titleKey) {
		switch (titleKey) {
		case "ceinDevFinger":
			return "M12 11v2.5c0 3-1 5.5-2.5 7.5M8 5.6A7 7 0 0 1 19 11v2M5 9a7 7 0 0 0-.4 2.3v2M15.5 13c0 3-.6 5.5-1.8 7.6M8.6 11a3.5 3.5 0 0 1 6.9 0";
		case "ceinDevIris":
			return "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0";
		case "ceinDevFace":
			return "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM8.5 10v1M15.5 10v1M8.5 15c1 1 2.2 1.5 3.5 1.5s2.5-.5 3.5-1.5";
		default:
			return "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M4 12h16";
		}
	}

	private int addCard(GridPane gridPane, int index, VBox card) {
		if (applicationContext.isPrimaryLanguageRightToLeft()) {
			card.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
		}
		gridPane.add(card, index % 2, index / 2);
		return index + 1;
	}

	private String deviceTitleKey(String key) {
		String k = key.toLowerCase();
		if (k.contains(SingleType.FINGER.value().toLowerCase())) {
			return "ceinDevFinger";
		} else if (k.contains(SingleType.IRIS.value().toLowerCase())) {
			return "ceinDevIris";
		} else if (k.contains(SingleType.FACE.value().toLowerCase())) {
			return "ceinDevFace";
		}
		return "ceinDevScanner";
	}

	private VBox createDevicePane(String type, String key, List<MdmBioDevice> bioDevices,
			List<DocScanDevice> scannerDevices) throws RegBaseCheckedException {
		java.util.ResourceBundle labels = applicationContext.getApplicationLanguageLabelBundle();
		boolean biometric = type.equalsIgnoreCase("biometricDevice");
		int detected = biometric ? (bioDevices == null ? 0 : bioDevices.size()) : (scannerDevices == null ? 0 : scannerDevices.size());

		VBox card = new VBox(12);
		card.getStyleClass().addAll("ceinCard", "ceinDeviceCard", RegistrationConstants.SYNC_JOB_STYLE);
		card.setMaxWidth(Double.MAX_VALUE);

		if (detected > 0) {
			ceinReady++;
		} else {
			ceinMissing++;
		}
		javafx.scene.shape.SVGPath deviceIcon = new javafx.scene.shape.SVGPath();
		deviceIcon.setContent(deviceIcon(deviceTitleKey(key)));
		deviceIcon.getStyleClass().addAll("ceinIconStroke", detected > 0 ? "ceinIconGreen" : "ceinIconMuted", "ceinDeviceIcon");
		Label title = new Label(labels.getString(deviceTitleKey(key)));
		title.getStyleClass().add("ceinDeviceTitle");
		Label subtitle = new Label(labels.getString(deviceTitleKey(key) + "Text"));
		subtitle.getStyleClass().add("ceinMuted");
		VBox titles = new VBox(2, title, subtitle);
		Label status = new Label(labels.getString(detected > 0 ? "ceinDevReady" : "ceinDevNotDetected"));
		status.getStyleClass().addAll("ceinDeviceStatus", detected > 0 ? "ceinDeviceOk" : "ceinDeviceMissing");
		javafx.scene.shape.SVGPath statusIcon = new javafx.scene.shape.SVGPath();
		statusIcon.setContent(detected > 0 ? "M5 12l5 5 9-10" : "M12 3l10 18H2zM12 10v5M12 18h.01");
		statusIcon.getStyleClass().addAll("ceinIconStroke", detected > 0 ? "ceinIconGreen" : "ceinIconWarn");
		status.setGraphic(statusIcon);
		status.setGraphicTextGap(6);
		javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
		HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
		HBox header = new HBox(14, deviceIcon, titles, spacer, status);
		header.setAlignment(Pos.TOP_LEFT);
		card.getChildren().add(header);

		VBox deviceDetailsVbox = new VBox(8);
		if (detected == 0) {
			Label help = new Label(labels.getString("ceinDevNotDetectedHelp"));
			help.setWrapText(true);
			help.getStyleClass().add("ceinDeviceHelp");
			deviceDetailsVbox.getChildren().add(help);
		} else if (biometric) {
			if (detected > 1) {
				Label used = new Label(java.text.MessageFormat.format(labels.getString("ceinDevUsed"), detected));
				used.getStyleClass().add("ceinFieldLabel");
				deviceDetailsVbox.getChildren().add(used);
				addDeviceDetails(deviceDetailsVbox, key, bioDevices);
			} else {
				BiometricDeviceInfo info = convertToBiometricDeviceInfo(key, bioDevices.get(0));
				addDetailRow(deviceDetailsVbox, labels.getString("ceinDevMake"), info.getMake());
				addDetailRow(deviceDetailsVbox, labels.getString("ceinDevModel"), info.getModel());
				addDetailRow(deviceDetailsVbox, labels.getString("ceinDevSerial"), info.getSerialNumber());
			}
		} else {
			if (detected > 1) {
				Label used = new Label(java.text.MessageFormat.format(labels.getString("ceinDevUsed"), detected));
				used.getStyleClass().add("ceinFieldLabel");
				deviceDetailsVbox.getChildren().add(used);
				addScannerDetails(deviceDetailsVbox, scannerDevices);
			} else {
				ScanDeviceInfo info = convertToScanDeviceInfo(scannerDevices.get(0));
				addDetailRow(deviceDetailsVbox, labels.getString("ceinDevName"), info.getName());
				addDetailRow(deviceDetailsVbox, labels.getString("ceinDevModel"), info.getModel());
			}
		}
		card.getChildren().add(deviceDetailsVbox);
		return card;
	}

	private void addDetailRow(VBox box, String term, String value) {
		Label termLabel = new Label(term);
		termLabel.getStyleClass().add("ceinDeviceTerm");
		termLabel.setMinWidth(110);
		Label valueLabel = new Label(value == null || value.isBlank() ? RegistrationConstants.HYPHEN : value);
		valueLabel.getStyleClass().add("ceinDeviceValue");
		valueLabel.setWrapText(true);
		HBox row = new HBox(12, termLabel, valueLabel);
		box.getChildren().add(row);
	}

	private void addDeviceDetails(VBox deviceDetailsVbox, String key, List<MdmBioDevice> devices) {
		if (devices.size() > 1) {
			ComboBox<BiometricDeviceInfo> comboBox = new ComboBox<>();
			comboBox.getStyleClass().add("deviceDetailsComboBox");

			for (MdmBioDevice device : devices) {
				comboBox.getItems().add(convertToBiometricDeviceInfo(key, device));
			}
			comboBox.getSelectionModel().select(getSelectedDeviceInfo(key));
			// Create our custom cells for the ComboBox
			comboBox.setCellFactory(param -> new ListCell<BiometricDeviceInfo>() {
				@Override
				protected void updateItem(BiometricDeviceInfo item, boolean empty) {
					super.updateItem(item, empty);
					// Create a Label to store our text. We'll set it to wrap text and it's preferred width
					Label label = new Label();
					label.setWrapText(true);
					label.setPrefWidth(280);

					if (item == null || empty) {
						setGraphic(null);
					} else {
						// Add our text to the Label
						label.setText(item.toString());
						setGraphic(label);
						mosipDeviceSpecificationFactory.modifySelectedDeviceInfo(item.getDeviceType(),
								item.getSerialNumber());
					}
				}
			});
			deviceDetailsVbox.getChildren().add(comboBox);
		} else {
			Label deviceDetailsLabel = new Label(convertToBiometricDeviceInfo(key, devices.get(0)).toString());
			deviceDetailsLabel.getStyleClass().add("deviceDetailsLabel");
			deviceDetailsLabel.setWrapText(true);

			deviceDetailsVbox.getChildren().add(deviceDetailsLabel);
		}
	}

	private BiometricDeviceInfo getSelectedDeviceInfo(String key) {
		MdmBioDevice selectedBioDevice = MosipDeviceSpecificationFactory.getDeviceRegistryInfo().get(key);
		return convertToBiometricDeviceInfo(key, selectedBioDevice);
	}

	private BiometricDeviceInfo convertToBiometricDeviceInfo(String key, MdmBioDevice device) {
		BiometricDeviceInfo deviceInfo = new BiometricDeviceInfo();
		deviceInfo.setDeviceType(key);
		deviceInfo.setSerialNumber(device.getSerialNumber());
		deviceInfo.setMake(device.getDeviceMake());
		deviceInfo.setModel(device.getDeviceModel());
		return deviceInfo;
	}

	private String getImageByDeviceType(String key) {
		if (key.toLowerCase().contains(SingleType.FINGER.value().toLowerCase())) {
			return RegistrationConstants.FINGERPRINT_DEVICE_IMG;
		} else if (key.toLowerCase().contains(SingleType.IRIS.value().toLowerCase())) {
			return RegistrationConstants.IRIS_DEVICE_IMG;
		} else if (key.toLowerCase().contains(SingleType.FACE.value().toLowerCase())) {
			return RegistrationConstants.FACE_DEVICE_IMG;
		} else if (key.equalsIgnoreCase("scanner")) {
			return RegistrationConstants.DOC_SCANNER_DEVICE;
		}
		return null;
	}

	private void addScannerDetails(VBox deviceDetailsVbox, List<DocScanDevice> scannerDevices) {
		if (scannerDevices.size() > 1) {
			ComboBox<ScanDeviceInfo> comboBox = new ComboBox<>();
			comboBox.getStyleClass().add("deviceDetailsComboBox");

			for (DocScanDevice device : scannerDevices) {
				comboBox.getItems().add(convertToScanDeviceInfo(device));
			}
			comboBox.getSelectionModel().select(getSelectedScanDevice(scannerDevices));
			// Create our custom cells for the ComboBox
			comboBox.setCellFactory(param -> new ListCell<ScanDeviceInfo>() {
				@Override
				protected void updateItem(ScanDeviceInfo item, boolean empty) {
					super.updateItem(item, empty);
					// Create a Label to store our text. We'll set it to wrap text and it's preferred width
					Label label = new Label();
					label.setWrapText(true);
					label.setPrefWidth(280);
					
					if (item == null || empty) {
						setGraphic(null);
					} else {
						// Add our text to the Label
						label.setText(item.toString());
						setGraphic(label);
						documentScanController.setSelectedScanDeviceName(item.getId());
					}
				}
			});
			deviceDetailsVbox.getChildren().add(comboBox);
		} else {
			Label deviceDetailsLabel = new Label(convertToScanDeviceInfo(scannerDevices.get(0)).toString());
			deviceDetailsLabel.getStyleClass().add("deviceDetailsLabel");
			deviceDetailsLabel.setWrapText(true);

			deviceDetailsVbox.getChildren().add(deviceDetailsLabel);
		}
	}

	private ScanDeviceInfo getSelectedScanDevice(List<DocScanDevice> scannerDevices) {
		String selectedScanDevice = documentScanController.getSelectedScanDeviceName();
		if (selectedScanDevice != null && !selectedScanDevice.isBlank()) {
			Optional<DocScanDevice> docScanDevice = scannerDevices.stream().filter(device -> device.getId().equalsIgnoreCase(selectedScanDevice)).findFirst();
			if (docScanDevice.isPresent()) 
				return convertToScanDeviceInfo(docScanDevice.get());
		}
		documentScanController.setSelectedScanDeviceName(scannerDevices.get(0).getName());
		return convertToScanDeviceInfo(scannerDevices.get(0));
	}

	private ScanDeviceInfo convertToScanDeviceInfo(DocScanDevice device) {
		ScanDeviceInfo deviceInfo = new ScanDeviceInfo();
		deviceInfo.setId(device.getId());
		deviceInfo.setName(device.getName());
		if (device.getDeviceType().equals(DeviceType.CAMERA)) {
			deviceInfo.setModel(applicationContext.getApplicationLanguageLabelBundle().getString("webcam"));
		} else {
			deviceInfo.setModel(RegistrationConstants.HYPHEN);
		}
		return deviceInfo;
	}

}
