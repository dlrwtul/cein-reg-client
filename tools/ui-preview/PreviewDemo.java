import java.text.MessageFormat;
import java.util.ResourceBundle;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.TextAlignment;

/**
 * Sample data for FxmlPreview (-Dpreview.demo=true): fills the nodes that the controllers populate
 * at run time, so that the rendering shows a screen in use. Mirrors what the controllers do
 * (style classes, texts); it is only a preview aid.
 */
final class PreviewDemo {

	private PreviewDemo() {
	}

	private static java.util.Map<String, Object> ns;

	static Parent fill(String name, Parent root, ResourceBundle b, java.util.Map<String, Object> namespace) {
		ns = namespace;
		switch (name) {
			case "BiometricsCapture":
				return biometrics(root, b);
			case "Authentication": {
				String mode = System.getProperty("preview.mode", "pwd");
				((Node) find(root, mode + "BasedLogin" )).setVisible(true);
				return root;
			}
			case "Scan":
				scan(root, b);
				return root;
			case "OperatorAuthentication": {
				((Label) find(root, "ceinAuthOperatorId")).setText("operateur.dk01");
				((Label) find(root, "ceinAuthOperatorName")).setText("Awa Ndiaye");
				Label st = find(root, "ceinAuthOperatorStatus");
				st.setText(b.getString("ceinAuthDone_PWD"));
				st.getStyleClass().add("ceinAuthStatusOk");
				((Node) find(root, "ceinAuthOperatorNumber")).setVisible(false);
				Node check = find(root, "ceinAuthOperatorCheck");
				check.setVisible(true);
				check.setManaged(true);
				((Node) find(root, "ceinAuthOperatorBadge")).getStyleClass().add("ceinAuthBadgeDone");
				VBox panes = find(root, "ceinAuthPanes");
				((Pane) panes.getParent()).getChildren().remove(panes);
				((VBox) find(root, "ceinAuthSupervisorSlot")).getChildren().add(panes);
				Node sup = find(root, "ceinAuthSupervisorCard");
				sup.setVisible(true);
				sup.getStyleClass().add("ceinAuthCurrent");
				((Node) find(root, "ceinAuthSupervisorBadge")).getStyleClass().add("ceinAuthBadgeCurrent");
				((Node) find(root, "pwdBasedLogin")).setVisible(true);
				((Label) find(root, "pwdLabel")).setText(b.getString("reviewerPwdAuth"));
				((javafx.scene.control.TextField) find(root, "username")).setText("superviseur.dk");
				((javafx.scene.control.TextField) find(root, "password")).setText("motdepasse");
				((Node) find(root, "backButton")).setVisible(false);
				return root;
			}
			case "RegistrationLogin": {
				Label st = find(root, "ceinStationChip"); st.setText(MessageFormat.format(b.getString("ceinStationChip"), "DK-PLT-014")); st.setVisible(true);
				Label ce = find(root, "ceinCenterChip"); ce.setText("Centre Dakar Plateau"); ce.setVisible(true);
				((Label) find(root, "versionValueLabel")).setText("1.2.0.2-cein");
				return root;
			}
			case "PacketUpload":
				table(root, new String[] { "checkBoxColumn", "slno", "fileNameColumn", "regDate", "regType", "clientStatus", "serverStatus", "operatorId" },
						new String[][] { { "", "1", "10001100010002 20261127101512", "27/11/2026", "Nouvel enregistrement", "Approuvé", "—", "operateur.dk01" },
								{ "", "2", "10001100010002 20261127095108", "27/11/2026", "Nouvel enregistrement", "Rejeté", "—", "operateur.dk02" },
								{ "", "3", "10001100010002 20261126160344", "26/11/2026", "Mise à jour UIN", "Approuvé", "Échec : réessayer", "operateur.dk01" },
								{ "", "4", "10001100010002 20261126151021", "26/11/2026", "Carte perdue", "Envoyé", "Reçu", "operateur.dk02" } });
				setText(root, "ceinSelectedCount", MessageFormat.format(b.getString("ceinPacketsSelected"), 3));
				setText(root, "ceinPageTitle", b.getString("ceinTitlePackets"));
				return root;
			case "RegistrationPendingApproval":
				table(root, new String[] { "slno", "id", "date", "operatorId", "statusComment" },
						new String[][] { { "1", "10001100010002 20261127104230", "27/11 10:42", "operateur.dk01", "" },
								{ "2", "10001100010002 20261127101512", "27/11 10:15", "operateur.dk01", "Approuvé" },
								{ "3", "10001100010002 20261127095108", "27/11 09:51", "operateur.dk02", "Rejeté" },
								{ "4", "10001100010002 20261127092033", "27/11 09:20", "operateur.dk02", "" } });
				((javafx.scene.control.TableColumn) ns.get("id")).setCellFactory(c -> new io.mosip.registration.cein.CeinCopyCell(b.getString("ceinCopyId"), b.getString("ceinCopied")));
				setText(root, "ceinPageTitle", b.getString("ceinTitleApproval"));
				return root;
			case "DeviceSettings": {
				setText(root, "ceinPageTitle", b.getString("ceinTitleSettings"));
				HBox tabs = (HBox) root.lookup("#ceinSettingsTabs");
				String[] names = { "Périphériques", "Tâches planifiées", "Configuration locale" };
				for (int i = 0; i < names.length; i++) {
					Button t = new Button(names[i]);
					t.getStyleClass().add("ceinTabButton");
					if (i == 0) t.getStyleClass().add("ceinTabSelected");
					tabs.getChildren().add(t);
				}
				GridPane g = new GridPane(); g.setHgap(16); g.setVgap(16);
				for (int i = 0; i < 2; i++) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(50); g.getColumnConstraints().add(c); }
				String[][] cards = { { "ceinDevFinger", "ok", "Fabricant|Mantra", "Modèle|MFS500", "N° de série|MS5-2509-00184" }, { "ceinDevFace", "ok", "Fabricant|Logitech", "Modèle|C920", "N° de série|LG-C920-77214" },
						{ "ceinDevIris", "no" }, { "ceinDevScanner", "ok", "Nom|Canon DR-C225 II", "Modèle|TWAIN" } };
				for (int i = 0; i < cards.length; i++) {
					VBox card = new VBox(12); card.getStyleClass().addAll("ceinCard", "ceinDeviceCard"); card.setMaxWidth(Double.MAX_VALUE);
					Label title = new Label(b.getString(cards[i][0])); title.getStyleClass().add("ceinDeviceTitle");
					Label sub = new Label(b.getString(cards[i][0] + "Text")); sub.getStyleClass().add("ceinMuted");
					Label status = new Label(b.getString(cards[i][1].equals("ok") ? "ceinDevReady" : "ceinDevNotDetected"));
					status.getStyleClass().addAll("ceinDeviceStatus", cards[i][1].equals("ok") ? "ceinDeviceOk" : "ceinDeviceMissing");
					Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
					String[] icons = { "M12 11v2.5c0 3-1 5.5-2.5 7.5M8 5.6A7 7 0 0 1 19 11v2M5 9a7 7 0 0 0-.4 2.3v2M15.5 13c0 3-.6 5.5-1.8 7.6M8.6 11a3.5 3.5 0 0 1 6.9 0",
							"M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM8.5 10v1M15.5 10v1M8.5 15c1 1 2.2 1.5 3.5 1.5s2.5-.5 3.5-1.5",
							"M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0",
							"M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M4 12h16" };
					javafx.scene.shape.SVGPath di = new javafx.scene.shape.SVGPath(); di.setContent(icons[i]);
					di.getStyleClass().addAll("ceinIconStroke", cards[i][1].equals("ok") ? "ceinIconGreen" : "ceinIconMuted", "ceinDeviceIcon");
					javafx.scene.shape.SVGPath si = new javafx.scene.shape.SVGPath();
					si.setContent(cards[i][1].equals("ok") ? "M5 12l5 5 9-10" : "M12 3l10 18H2zM12 10v5M12 18h.01");
					si.getStyleClass().addAll("ceinIconStroke", cards[i][1].equals("ok") ? "ceinIconGreen" : "ceinIconWarn");
					status.setGraphic(si); status.setGraphicTextGap(6);
					card.getChildren().add(new HBox(14, di, new VBox(2, title, sub), sp, status));
					if (cards[i][1].equals("no")) {
						Label h = new Label(b.getString("ceinDevNotDetectedHelp")); h.setWrapText(true); h.getStyleClass().add("ceinDeviceHelp"); card.getChildren().add(h);
					} else for (int k = 2; k < cards[i].length; k++) {
						String[] kv = cards[i][k].split("\\|");
						Label t = new Label(kv[0]); t.getStyleClass().add("ceinDeviceTerm"); t.setMinWidth(110);
						Label v = new Label(kv[1]); v.getStyleClass().add("ceinDeviceValue");
						card.getChildren().add(new HBox(12, t, v));
					}
					g.add(card, i % 2, i / 2);
				}
				((VBox) ns.get("contentPane")).getChildren().setAll(g);
				Label sum = (Label) ns.get("ceinDeviceSummary");
				sum.setText(MessageFormat.format(b.getString("ceinDevSummary"), 3, 1));
				sum.getStyleClass().add("ceinDeviceMissing");
				((TextField) ns.get("fromPort")).setText("4501"); ((TextField) ns.get("toPort")).setText("4600");
				return root;
			}
			case "Settings": {
				GridPane g = (GridPane) ns.get("parentGridPane");
				GridPane tiles = new GridPane(); tiles.setHgap(16); tiles.setVgap(16); tiles.setPadding(new javafx.geometry.Insets(24));
				for (int i = 0; i < 4; i++) { ColumnConstraints c = new ColumnConstraints(); c.setPercentWidth(25); tiles.getColumnConstraints().add(c); }
				String[][] t = { { "Périphériques", "M12 11a1 1 0 1 0 0 2 1 1 0 0 0 0-2zM7.8 7.8a6 6 0 0 0 0 8.4M16.2 7.8a6 6 0 0 1 0 8.4M4.9 4.9a10 10 0 0 0 0 14.2M19.1 4.9a10 10 0 0 1 0 14.2" },
						{ "Tâches planifiées", "M12 7v5l3 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0" },
						{ "Configuration locale", "M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M16 4a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM10 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM18 16a2 2 0 1 0 0 4 2 2 0 0 0 0-4z" } };
				for (int i = 0; i < t.length; i++) {
					VBox v = new VBox(12); v.setAlignment(Pos.CENTER); v.getStyleClass().add("ceinSettingTile");
					javafx.scene.shape.SVGPath ic = new javafx.scene.shape.SVGPath(); ic.setContent(t[i][1]); ic.getStyleClass().addAll("ceinIconStroke", "ceinSettingIcon");
					Label l = new Label(t[i][0]); l.getStyleClass().add("settingsLabel"); l.setWrapText(true);
					v.getChildren().addAll(new HBox(ic), l); ((HBox) v.getChildren().get(0)).setAlignment(Pos.CENTER);
					tiles.add(v, i, 0);
				}
				g.add(tiles, 1, 1);
				return root;
			}
			case "ReRegistration":
				table(root, new String[] { "slno", "id", "date", "status" },
						new String[][] { { "1", "10001100010002 20261120113402", "20/11/2026", "Réinscription demandée" },
								{ "2", "10001100010002 20261118094415", "18/11/2026", "Réinscription demandée" } });
				setText(root, "ceinPageTitle", b.getString("ceinTitleReregistration"));
				return root;
			case "SyncDataProcess":
				table(root, new String[] { "syncDataJobId", "syncDataJobNameId", "syncDataStatusId", "syncDataLastUpdTimesId" },
						new String[][] { { "MDS_J00001", "Données de référence", "Réussi", "aujourd'hui 08:12" },
								{ "GPS_J00002", "Configuration du client", "Réussi", "aujourd'hui 08:12" },
								{ "PDS_J00003", "Statut des paquets", "Échec", "aujourd'hui 09:00" } });
				setText(root, "ceinPageTitle", b.getString("ceinTitleSync"));
				return root;
			case "Alert":
				setText(root, "header", "Session sur le point d'expirer");
				setText(root, "context", "Vous serez automatiquement déconnecté dans 00:58. Toutes les données non sauvegardées seront perdues. Cliquez sur OK pour continuer à travailler.");
				((Label) find(root, "header")).getStyleClass().add("ceinAlertNote");
				return root;
			case "RegistrationOfficerLayout":
				home(root, b);
				return root;
			case "AckReceipt":
				((Label) find(root, "ceinAckRid")).setText("10001100010002 20261127104230");
				((Label) find(root, "ceinAckApplicant")).setText("Aminata DIALLO");
				((Label) find(root, "ceinAckPrintNote")).setText(MessageFormat.format(b.getString("ceinAckPrintNoteRoll"), 80));
				((Label) find(root, "ceinAckPreviewTitle")).setText(b.getString("ceinAckPreview") + " \u00B7 80 mm");
				return root;
			default:
				return root;
		}
	}

	private static <T extends Node> T find(Parent root, String id) {
		@SuppressWarnings("unchecked")
		T node = (T) (ns != null && ns.containsKey(id) ? ns.get(id) : root.lookup("#" + id));
		return node;
	}

	private static Parent biometrics(Parent root, ResourceBundle b) {
		((Label) find(root, "biometricType")).setText(b.getString("FINGERPRINT_SLAB_LEFT"));
		((Label) find(root, "ceinBioInstruction")).setText(b.getString("ceinBioHint_FINGERPRINT_SLAB_LEFT"));
		((Label) find(root, "ceinBioQualityTitle")).setText(MessageFormat.format(b.getString("ceinQualityAttempt"), 2));
		((Label) find(root, "qualityText")).setText("72%");
		ProgressBar bar = find(root, "bioProgress");
		bar.setProgress(0.72);
		bar.getStyleClass().add("progress-barGreen");
		((Label) find(root, "thresholdLabel")).setText(MessageFormat.format(b.getString("ceinThresholdRequired"), 60));
		Label verdict = find(root, "ceinBioVerdict");
		verdict.setText(b.getString("ceinAboveThreshold"));
		verdict.getStyleClass().add("labelGreen");
		((Label) find(root, "ceinBioAttemptsTitle")).setText(MessageFormat.format(b.getString("ceinAttemptsUsed"), 2, 3));
		HBox attempts = find(root, "bioRetryBox");
		String[][] data = { { "52", "qualityLabelRed" }, { "72", "qualityLabelGreen" }, { "—", "qualityLabelGrey" } };
		for (int i = 0; i < data.length; i++) {
			Label l = new Label((i + 1) + "  \u00B7  " + data[i][0]);
			l.setMinWidth(72);
			l.setPrefWidth(92);
			l.setMaxWidth(110);
			l.getStyleClass().setAll(data[i][1]);
			if (i == 1) l.getStyleClass().add("qualityLabelBlueBorder");
			l.setTextAlignment(TextAlignment.CENTER);
			attempts.getChildren().add(l);
		}
		GridPane exceptions = find(root, "checkBoxPane");
		Label t = new Label(b.getString("exceptionCheckBoxPaneLabel"));
		t.getStyleClass().add("demoGraphicFieldLabel");
		HBox fingers = new HBox(10);
		for (int i = 0; i < 4; i++) {
			Rectangle r = new Rectangle(34, 70 + (i == 1 || i == 2 ? 20 : 0), Color.web(i == 3 ? "#FFFFFF" : "#2E3B47"));
			r.setArcWidth(30);
			r.setArcHeight(30);
			if (i == 3) {
				r.setStroke(Color.web("#B3261E"));
				r.getStrokeDashArray().addAll(4.0, 4.0);
			}
			fingers.getChildren().add(r);
		}
		fingers.setAlignment(Pos.BOTTOM_LEFT);
		// as in the controller: 200 x 200 area scaled to 78 %
		javafx.scene.layout.Pane hand = new Pane(fingers);
		hand.setPrefSize(156, 156);
		hand.setMinSize(156, 156);
		hand.setMaxSize(156, 156);
		fingers.setLayoutY(60);
		fingers.getTransforms().add(new javafx.scene.transform.Scale(0.78 * 1.6, 0.78 * 1.6, 0, 0));
		exceptions.add(new VBox(6, t, hand), 0, 0);
		Rectangle print = new Rectangle(140, 160, Color.web("#C4CED6"));
		print.setArcWidth(40);
		print.setArcHeight(40);
		((Pane) find(root, "biometricPane")).getChildren().add(print);
		((Label) find(root, "qualityScore")).setText("72%");
		((Label) find(root, "sdkQualityText")).setText("70%");

		// modality rail as built by BiometricFxControl (layout B): icon buttons with a status dot
		VBox list = new VBox(10);
		list.setAlignment(javafx.geometry.Pos.TOP_CENTER);
		list.getStyleClass().add("ceinBioRail");
		String[][] rows = { { "FINGERPRINT_SLAB_LEFT", "ok", "0" }, { "FINGERPRINT_SLAB_RIGHT", "", "1" },
				{ "FINGERPRINT_SLAB_THUMBS", "", "2" }, { "IRIS_DOUBLE", "ok", "3" }, { "FACE", "", "4" } };
		for (String[] row : rows) {
			Button button = new Button();
			button.setMinSize(56, 56);
			button.setPrefSize(56, 56);
			button.setMaxSize(56, 56);
			javafx.scene.Node icon = io.mosip.registration.cein.CeinBioIcons.icon(Integer.parseInt(row[2]));
			icon.setScaleX(1.25);
			icon.setScaleY(1.25);
			StackPane badge = new StackPane(icon);
			badge.getStyleClass().add("ceinModalityIcon");
			javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(6);
			dot.getStyleClass().add("ceinRailDot");
			if (row[1].equals("ok")) dot.getStyleClass().add("ceinRailDotOk");
			StackPane content = new StackPane(badge, dot);
			StackPane.setAlignment(dot, javafx.geometry.Pos.TOP_RIGHT);
			StackPane.setMargin(dot, new Insets(7, 7, 0, 0));
			button.setGraphic(content);
			button.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
			button.getStyleClass().addAll("modalityButtons", "ceinModality");
			if (row[0].equals("FINGERPRINT_SLAB_LEFT")) button.getStyleClass().add("ceinModalitySelected");
			list.getChildren().add(new HBox(button));
		}
		Label count = new Label("2/5");
		count.getStyleClass().add("ceinBioRailCount");
		list.getChildren().add(count);
		// the exceptions pane lives in a modal (moved there by the controller)
		javafx.scene.Node exc = find(root, "ceinBioExceptions");
		if (exc != null && exc.getParent() instanceof Pane) ((Pane) exc.getParent()).getChildren().remove(exc);

		GridPane field = new GridPane();
		field.setHgap(20);
		field.setPadding(new Insets(24, 32, 24, 32));
		field.setStyle("-fx-background-color: #F4F6F5;");
		ColumnConstraints c1 = new ColumnConstraints(64, 64, 64);
		ColumnConstraints c2 = new ColumnConstraints();
		c2.setHgrow(Priority.ALWAYS);
		field.getColumnConstraints().addAll(c1, c2);
		field.add(list, 0, 0);
		field.add(root, 1, 0);
		GridPane.setValignment(list, javafx.geometry.VPos.TOP);
		GridPane.setValignment(root, javafx.geometry.VPos.TOP);
		return field;
	}

	private static void scan(Parent root, ResourceBundle b) {
		((Label) find(root, "ceinScanTitle")).setText("Preuve d'identité — Extrait de naissance");
		((Label) find(root, "ceinScanSubtitle")).setText(MessageFormat.format(b.getString("ceinScanPageCount"), 2, 2));
		((Label) find(root, "ceinScanHint")).setText(MessageFormat.format(b.getString("ceinScanHint"), 5));
		@SuppressWarnings("unchecked")
		ComboBox<String> source = find(root, "ceinSource");
		source.getItems().setAll(b.getString("ceinScanSourceScanner"), b.getString("ceinScanSourceCamera"));
		source.getSelectionModel().select(0);
		HBox thumbs = find(root, "ceinThumbs");
		for (int i = 1; i <= 2; i++) {
			Rectangle page = new Rectangle(38, 50, Color.web("#EEF1F3"));
			Label n = new Label(String.valueOf(i));
			n.getStyleClass().add("ceinScanThumbNumber");
			VBox box = new VBox(2, page, n);
			box.setAlignment(Pos.BOTTOM_CENTER);
			box.getStyleClass().add("ceinScanThumb");
			if (i == 2) box.getStyleClass().add("ceinScanThumbSelected");
			thumbs.getChildren().add(box);
		}
		Rectangle doc = new Rectangle(300, 410, Color.WHITE);
		((javafx.scene.Group) find(root, "imageGroup")).getChildren().setAll(doc);
		((javafx.scene.text.Text) find(root, "scanningMsg")).setText("Fichier chargé : extrait-naissance.pdf (2 pages)");
	}

	private static void setText(Parent root, String id, String text) {
		Node n = root.lookup("#" + id);
		if (n instanceof Label) ((Label) n).setText(text);
	}

	private static void home(Parent root, ResourceBundle b) {
		Node content = root.lookup("#homeContent");
		if (content != null) content.setVisible(true);
		setText(root, "ceinPageTitle", b.getString("ceinHomeTitle"));
		setText(root, "ceinLastSync", MessageFormat.format(b.getString("ceinLastSyncShort"), "08:12"));
		setText(root, "registrationOfficerName", "Awa Ndiaye");
		setText(root, "ceinUserInitials", "AN");
		root.applyCss();
		setText(root, "ceinGreeting", MessageFormat.format(b.getString("ceinGreeting"), "Awa"));
		setText(root, "lastSyncTime", "aujourd'hui 08:12");
		setText(root, "versionValueLabel", "1.2.0.2-cein");
		setText(root, "ceinUploadCount", "12");
		setText(root, "ceinApprovalCount", "3");
		setText(root, "ceinReRegCount", "1");
		GridPane tiles = (GridPane) root.lookup("#registrationGridPane");
		if (tiles == null) return;
		String[][] data = { { "Nouvel enregistrement", "NEW" }, { "Mise à jour UIN", "UPDATE" }, { "Carte perdue", "LOST" }, { "Correction biométrique", "CORRECTION" } };
		for (int i = 0; i < 4; i++) {
			ColumnConstraints c = new ColumnConstraints();
			c.setPercentWidth(25);
			tiles.getColumnConstraints().add(c);
		}
		String[] icons = { "M13 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0 M2 21c0-3.9 3.1-7 7-7s7 3.1 7 7M19 8v6M16 11h6",
				"M3 5h18v14H3z M11 11a2 2 0 1 1-4 0 2 2 0 0 1 4 0 M6 16c.6-1.4 1.7-2 3-2s2.4.6 3 2M15 10h3M15 13h3",
				"M18 11a7 7 0 1 1-14 0 7 7 0 0 1 14 0 M21 21l-4.3-4.3",
				"M12 11v2.5c0 3-1 5.5-2.5 7.5M8 5.6A7 7 0 0 1 19 11v2M5 9a7 7 0 0 0-.4 2.3v2M15.5 13c0 3-.6 5.5-1.8 7.6M8.6 11a3.5 3.5 0 0 1 6.9 0" };
		for (int i = 0; i < data.length; i++) {
			GridPane tile = new GridPane();
			tile.getStyleClass().addAll("operationalPaneDetailsSync", "ceinProcessTile");
			if (i == 0) tile.getStyleClass().add("ceinProcessTilePrimary");
			tile.setMaxWidth(Double.MAX_VALUE);
			javafx.scene.shape.SVGPath icon = new javafx.scene.shape.SVGPath();
			icon.setContent(icons[i]);
			icon.getStyleClass().addAll("ceinIconStroke", "ceinProcessIcon");
			Label t = new Label(data[i][0]);
			t.getStyleClass().addAll("operationalTitle", "ceinProcessTileTitle");
			Label c = new Label(b.getString("ceinProcessHint_" + data[i][1]));
			c.getStyleClass().add("ceinProcessTileCaption");
			VBox v = new VBox(14, new javafx.scene.layout.StackPane(icon), new VBox(4, t, c));
			((javafx.scene.layout.StackPane) v.getChildren().get(0)).setAlignment(Pos.TOP_LEFT);
			tile.add(v, 0, 0);
			GridPane.setHgrow(v, Priority.ALWAYS);
			tiles.add(tile, i, 0);
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void table(Parent root, String[] columns, String[][] rows) {
		javafx.scene.control.TableView table = (javafx.scene.control.TableView) (ns.containsKey("syncDataTableViewId") ? ns.get("syncDataTableViewId") : find(root, "table"));
		for (int c = 0; c < columns.length; c++) {
			javafx.scene.control.TableColumn col = (javafx.scene.control.TableColumn) ns.get(columns[c]);
			final int index = c;
			col.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(((String[]) ((javafx.scene.control.TableColumn.CellDataFeatures) cd).getValue())[index]));
		}
		table.getItems().setAll((Object[]) rows);
		table.getSelectionModel().select(0);
	}
}
