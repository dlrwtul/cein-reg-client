package io.mosip.registration.controller.reg;

import java.net.URL;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.kernel.core.util.DateUtils;
import io.mosip.registration.cein.CeinStatus;
import io.mosip.registration.config.AppConfig;
import io.mosip.registration.constants.RegistrationClientStatusCode;
import io.mosip.registration.constants.RegistrationConstants;
import io.mosip.registration.context.ApplicationContext;
import io.mosip.registration.context.SessionContext;
import io.mosip.registration.controller.BaseController;
import io.mosip.registration.controller.ClientApplication;
import io.mosip.registration.entity.Registration;
import io.mosip.registration.entity.SyncControl;
import io.mosip.registration.entity.SyncJobDef;
import io.mosip.registration.entity.UserDetail;
import io.mosip.registration.enums.Role;
import io.mosip.registration.service.IdentitySchemaService;
import io.mosip.registration.service.config.JobConfigurationService;
import io.mosip.registration.service.operator.UserDetailService;
import io.mosip.registration.service.operator.UserMachineMappingService;
import io.mosip.registration.service.packet.PacketHandlerService;
import io.mosip.registration.service.packet.RegistrationApprovalService;
import io.mosip.registration.service.sync.MasterSyncService;
import io.mosip.registration.service.sync.PacketSynchService;
import io.mosip.registration.update.SoftwareUpdateHandler;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/**
 * SamaID dashboard. Same information as the MOSIP dashboard page (counters, users, synchronisation
 * jobs, versions) but drawn with native controls, built from the services the template generator
 * used. Data is read off the UI thread; a failing block never prevents the others from showing.
 */
@Component
public class DashBoardController extends BaseController implements Initializable {

	private static final Logger LOGGER = AppConfig.getLogger(DashBoardController.class);

	private static final String ICON_PACKETS = "M7 3h7l5 5v13H7zM14 3v5h5M10 13h6M10 17h6";
	private static final String ICON_APPROVE = "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM8 12l3 3 5-6";
	private static final String ICON_UPLOAD = "M12 16V4M7 9l5-5 5 5M5 20h14";
	private static final String ICON_REFRESH = "M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7";
	private static final String ICON_USERS = "M16 20v-1a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v1M10 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7M20 20v-1a4 4 0 0 0-3-3.8M15 4.2a3.5 3.5 0 0 1 0 6.6";
	private static final String ICON_SOFTWARE = "M4 6h16v10H4zM8 20h8M12 16v4";
	private static final String[] SEGMENTS = { "REGISTERED", "APPROVED", "REJECTED", "SYNCED", "PUSHED", "OTHER" };

	@FXML
	private VBox dashboardContent;

	@Autowired
	private PacketHandlerService dashPacketHandlerService;
	@Autowired
	private RegistrationApprovalService dashApprovalService;
	@Autowired
	private PacketSynchService dashPacketSynchService;
	@Autowired
	private MasterSyncService dashMasterSyncService;
	@Autowired
	private JobConfigurationService dashJobConfigurationService;
	@Autowired
	private UserDetailService dashUserDetailService;
	@Autowired
	private UserMachineMappingService dashUserMachineMappingService;
	@Autowired
	private IdentitySchemaService dashIdentitySchemaService;
	@Autowired
	private SoftwareUpdateHandler dashSoftwareUpdateHandler;

	private ResourceBundle labels;
	private boolean loading;

	/** What the page shows, read once per refresh. Null parts are shown as unavailable. */
	static final class Snapshot {
		Integer total;
		Integer toApprove;
		Integer toUpload;
		Map<String, Integer> breakdown;
		List<String[]> users; // name, id, roleKey, statusKey
		Map<String, List<String[]>> sync; // group -> (name, time)
		List<String[]> software; // label, value
		boolean partial;
	}

	@Override
	public void initialize(URL location, ResourceBundle resources) {
		SessionContext.map().put(RegistrationConstants.ISPAGE_NAVIGATION_ALERT_REQ, RegistrationConstants.ENABLE);
		labels = ApplicationContext.getInstance().getApplicationLanguageLabelBundle();
		refresh();
	}

	@FXML
	public void refresh() {
		if (loading) {
			return;
		}
		loading = true;
		showLoading();
		Task<Snapshot> task = new Task<Snapshot>() {
			@Override
			protected Snapshot call() {
				return collect();
			}
		};
		task.setOnSucceeded(event -> {
			loading = false;
			render(task.getValue());
		});
		task.setOnFailed(event -> {
			loading = false;
			LOGGER.error("Dashboard could not be loaded", task.getException());
			Snapshot empty = new Snapshot();
			empty.partial = true;
			render(empty);
		});
		Thread thread = new Thread(task, "cein-dashboard");
		thread.setDaemon(true);
		thread.start();
	}

	// ------------------------------------------------------------------ data

	private Snapshot collect() {
		Snapshot s = new Snapshot();
		try {
			List<Registration> all = dashPacketHandlerService.getAllRegistrations();
			s.total = all.size();
			Map<String, Integer> counts = new LinkedHashMap<>();
			for (String key : SEGMENTS) {
				counts.put(key, 0);
			}
			for (Registration registration : all) {
				String key = segmentOf(registration.getClientStatusCode());
				counts.put(key, counts.get(key) + 1);
			}
			s.breakdown = counts;
		} catch (RuntimeException exception) {
			fail(s, "packets", exception);
		}
		try {
			s.toApprove = dashApprovalService.getEnrollmentByStatus(RegistrationClientStatusCode.CREATED.getCode()).size();
		} catch (Exception exception) {
			fail(s, "approval", exception);
		}
		try {
			s.toUpload = dashPacketSynchService.fetchPacketsToBeSynched().size();
		} catch (RuntimeException exception) {
			fail(s, "upload", exception);
		}
		try {
			s.users = new ArrayList<>();
			for (UserDetail user : dashUserDetailService.getAllUsers()) {
				List<String> roles = dashUserDetailService.getUserRoleByUserId(user.getId());
				String role = Role.hasSupervisorRole(roles) ? "Supervisor" : Role.hasOperatorRole(roles) ? "Operator" : "Other";
				String status;
				if (dashUserMachineMappingService.isUserNewToMachine(user.getId()).getErrorResponseDTOs() != null) {
					status = "New";
				} else {
					status = user.getIsActive() ? "Active" : "Inactive";
				}
				s.users.add(new String[] { user.getName() == null ? user.getId() : user.getName(), user.getId(), role, status });
			}
		} catch (RuntimeException exception) {
			fail(s, "users", exception);
		}
		try {
			s.sync = new LinkedHashMap<>();
			for (SyncJobDef job : dashMasterSyncService.getSyncJobs()) {
				SyncControl control = dashJobConfigurationService.getSyncControlOfJob(job.getId());
				if (control != null && control.getLastSyncDtimes() != null) {
					String group = job.getJobType() == null ? text("syncactivities") : job.getJobType();
					s.sync.computeIfAbsent(group, k -> new ArrayList<>())
							.add(new String[] { job.getName(), localTime(control.getLastSyncDtimes().toString()) });
				}
			}
		} catch (RuntimeException exception) {
			fail(s, "sync", exception);
		}
		s.software = new ArrayList<>();
		try {
			s.software.add(new String[] { text("regclient"), dashSoftwareUpdateHandler.getCurrentVersion() });
			s.software.add(new String[] { text("idschema"), String.valueOf(dashIdentitySchemaService.getLatestEffectiveSchemaVersion()) });
		} catch (Exception exception) {
			fail(s, "versions", exception);
		}
		String installed = ApplicationContext.map().containsKey(RegistrationConstants.REGCLIENT_INSTALLED_TIME)
				? localTime(ApplicationContext.getStringValueFromApplicationMap(RegistrationConstants.REGCLIENT_INSTALLED_TIME))
				: "-";
		String updated = ApplicationContext.map().containsKey(RegistrationConstants.LAST_SOFTWARE_UPDATE)
				? localTime(ApplicationContext.getStringValueFromApplicationMap(RegistrationConstants.LAST_SOFTWARE_UPDATE))
				: localTime(ClientApplication.getApplicationStartTime());
		s.software.add(new String[] { text("installedTime"), installed });
		s.software.add(new String[] { text("lastSWUpdate"), updated });
		return s;
	}

	private static String segmentOf(String clientStatus) {
		if (clientStatus == null) {
			return "OTHER";
		}
		for (String key : SEGMENTS) {
			if (key.equals(clientStatus)) {
				return key;
			}
		}
		return "OTHER";
	}

	private void fail(Snapshot s, String part, Exception exception) {
		s.partial = true;
		LOGGER.error("Dashboard: unable to read " + part, exception);
	}

	/** Same conversion as the MOSIP template (stored UTC to local time), shown as dd/MM/yyyy HH:mm. */
	private static String localTime(String time) {
		try {
			String utc = Timestamp.valueOf(time).toLocalDateTime()
					.format(DateTimeFormatter.ofPattern(RegistrationConstants.UTC_PATTERN));
			LocalDateTime local = DateUtils.parseUTCToLocalDateTime(utc);
			return local.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
		} catch (RuntimeException exception) {
			return time == null ? "-" : time;
		}
	}

	// ------------------------------------------------------------------ view

	private String text(String key) {
		try {
			return labels.getString(key);
		} catch (RuntimeException exception) {
			return key;
		}
	}

	private void showLoading() {
		dashboardContent.getChildren().setAll(header(null));
		Label wait = new Label(text("ceinDashLoading"));
		wait.getStyleClass().add("ceinMuted");
		dashboardContent.getChildren().add(wait);
	}

	void render(Snapshot s) {
		List<Node> page = new ArrayList<>();
		page.add(header(s));

		GridPane kpis = new GridPane();
		kpis.setHgap(16);
		kpis.setVgap(16);
		String[] tones = { "Green", "Amber", "Blue" };
		String[] icons = { ICON_PACKETS, ICON_APPROVE, ICON_UPLOAD };
		String[] titles = { "ceinDashPackets", "ceinDashPendingApproval", "ceinDashPendingUpload" };
		String[] hints = { "ceinDashAll", "ceinDashToApproveHint", "ceinDashToUploadHint" };
		Integer[] values = { s.total, s.toApprove, s.toUpload };
		for (int i = 0; i < 3; i++) {
			ColumnConstraints column = new ColumnConstraints();
			column.setPercentWidth(100.0 / 3);
			column.setMinWidth(180);
			kpis.getColumnConstraints().add(column);
			kpis.add(kpi(icons[i], tones[i], values[i], text(titles[i]), text(hints[i])), i, 0);
		}
		page.add(kpis);

		if (s.breakdown != null && s.total != null && s.total > 0) {
			page.add(breakdown(s));
		}

		GridPane columns = new GridPane();
		columns.setHgap(16);
		columns.setVgap(16);
		ColumnConstraints left = new ColumnConstraints();
		left.setPercentWidth(58);
		left.setMinWidth(340);
		left.setHgrow(Priority.ALWAYS);
		ColumnConstraints right = new ColumnConstraints();
		right.setPercentWidth(42);
		right.setMinWidth(280);
		right.setHgrow(Priority.ALWAYS);
		columns.getColumnConstraints().addAll(left, right);
		columns.add(usersCard(s), 0, 0);
		VBox side = new VBox(16, syncCard(s), softwareCard(s));
		columns.add(side, 1, 0);
		page.add(columns);

		dashboardContent.getChildren().setAll(page);
	}

	private Node header(Snapshot s) {
		VBox titles = new VBox(2);
		Label title = new Label(text("dashBoard"));
		title.getStyleClass().add("ceinScreenTitle");
		Label caption = new Label(text("ceinDashboardHint"));
		caption.getStyleClass().add("ceinScreenCaption");
		titles.getChildren().addAll(title, caption);
		HBox.setHgrow(titles, Priority.ALWAYS);

		HBox row = new HBox(14);
		row.setAlignment(Pos.CENTER_LEFT);
		row.getChildren().add(titles);
		if (s != null && s.partial) {
			Label warning = new Label(text("ceinDashLoadError"));
			warning.getStyleClass().add("ceinDashWarning");
			row.getChildren().add(warning);
		}
		Button refresh = new Button(text("ceinDashRefresh"));
		refresh.getStyleClass().addAll("ceinSecondary", "ceinToolbarButton");
		refresh.setGraphic(icon(ICON_REFRESH, "ceinIconStroke"));
		refresh.setGraphicTextGap(8);
		refresh.setMinWidth(Region.USE_PREF_SIZE);
		refresh.setOnAction(event -> refresh());
		row.getChildren().add(refresh);
		return row;
	}

	private Node kpi(String iconPath, String tone, Integer value, String title, String hint) {
		SVGPath icon = icon(iconPath, "ceinIconStroke");
		icon.getStyleClass().add("ceinDashIcon" + tone);
		StackPane badge = new StackPane(icon);
		badge.getStyleClass().addAll("ceinDashBadge", "ceinDashBadge" + tone);

		Label number = new Label(value == null ? "–" : String.valueOf(value));
		number.getStyleClass().add("ceinDashKpiValue");
		Label name = new Label(title);
		name.getStyleClass().add("ceinDashKpiTitle");
		Label sub = new Label(hint);
		sub.getStyleClass().add("ceinMuted");
		sub.setWrapText(true);
		VBox text = new VBox(2, number, name, sub);
		HBox.setHgrow(text, Priority.ALWAYS);

		HBox card = new HBox(16, badge, text);
		card.setAlignment(Pos.CENTER_LEFT);
		card.getStyleClass().addAll("ceinCard", "ceinDashCard", "ceinDashKpi");
		card.setMaxWidth(Double.MAX_VALUE);
		return card;
	}

	private Node breakdown(Snapshot s) {
		GridPane bar = new GridPane();
		bar.getStyleClass().add("ceinDashBar");
		FlowPane legend = new FlowPane(20, 8);
		int index = 0;
		int visible = 0;
		for (String key : SEGMENTS) {
			if (s.breakdown.get(key) > 0) {
				visible++;
			}
		}
		for (String key : SEGMENTS) {
			int count = s.breakdown.get(key);
			if (count <= 0) {
				continue;
			}
			ColumnConstraints column = new ColumnConstraints();
			column.setPercentWidth(count * 100.0 / s.total);
			bar.getColumnConstraints().add(column);
			Region segment = new Region();
			segment.setMinHeight(14);
			segment.setPrefHeight(14);
			segment.setMaxWidth(Double.MAX_VALUE);
			segment.getStyleClass().addAll("ceinDashSeg", "ceinDashSeg_" + key);
			if (visible == 1) {
				segment.getStyleClass().add("ceinDashSegOnly");
			} else if (index == 0) {
				segment.getStyleClass().add("ceinDashSegFirst");
			} else if (index == visible - 1) {
				segment.getStyleClass().add("ceinDashSegLast");
			}
			bar.add(segment, index++, 0);

			Region dot = new Region();
			dot.getStyleClass().addAll("ceinDashDot", "ceinDashSeg_" + key);
			Label label = new Label(text("ceinDashSt_" + key));
			label.getStyleClass().add("ceinDashLegend");
			Label number = new Label(String.valueOf(count));
			number.getStyleClass().add("ceinDashLegendCount");
			HBox item = new HBox(8, dot, label, number);
			item.setAlignment(Pos.CENTER_LEFT);
			legend.getChildren().add(item);
		}
		Label title = new Label(text("ceinDashBreakdown"));
		title.getStyleClass().add("ceinCardTitle");
		VBox card = new VBox(14, title, bar, legend);
		card.getStyleClass().addAll("ceinCard", "ceinDashCard");
		return card;
	}

	private Node usersCard(Snapshot s) {
		VBox rows = new VBox();
		if (s.users == null || s.users.isEmpty()) {
			rows.getChildren().add(empty(text("ceinDashNoUsers")));
		} else {
			for (String[] user : s.users) {
				rows.getChildren().add(userRow(user));
			}
		}
		return card(ICON_USERS, text("ceinDashUsers"), s.users == null ? null : s.users.size(), rows);
	}

	private Node userRow(String[] user) {
		Label initials = new Label(CeinStatus.initials(user[0]));
		initials.getStyleClass().add("ceinDashAvatarText");
		StackPane avatar = new StackPane(initials);
		avatar.getStyleClass().addAll("ceinDashAvatar", "ceinDashAvatar" + user[2]);

		Label name = new Label(user[0]);
		name.getStyleClass().add("ceinDashUserName");
		Label id = new Label(user[1]);
		id.getStyleClass().add("ceinMuted");
		VBox who = new VBox(1, name, id);
		HBox.setHgrow(who, Priority.ALWAYS);

		Label role = new Label(text("ceinDashRole" + user[2]));
		role.getStyleClass().addAll("ceinDashChip", "ceinDashRole" + user[2]);
		Label status = new Label(text("ceinDashStatus" + user[3]));
		status.getStyleClass().addAll("ceinDashChip", "ceinDashStatus" + user[3]);
		Region dot = new Region();
		dot.getStyleClass().addAll("ceinDashDot", "ceinDashStatusDot" + user[3]);
		HBox statusBox = new HBox(6, dot, status);
		statusBox.setAlignment(Pos.CENTER_LEFT);
		statusBox.setMinWidth(Region.USE_PREF_SIZE);
		role.setMinWidth(Region.USE_PREF_SIZE);

		HBox row = new HBox(14, avatar, who, role, statusBox);
		row.setAlignment(Pos.CENTER_LEFT);
		row.getStyleClass().add("ceinDashRow");
		return row;
	}

	private Node syncCard(Snapshot s) {
		VBox rows = new VBox();
		if (s.sync == null || s.sync.isEmpty()) {
			rows.getChildren().add(empty(text("ceinDashNoSync")));
		} else {
			for (Map.Entry<String, List<String[]>> group : s.sync.entrySet()) {
				Label heading = new Label(group.getKey().toUpperCase());
				heading.getStyleClass().add("ceinDashGroup");
				rows.getChildren().add(heading);
				for (String[] job : group.getValue()) {
					rows.getChildren().add(pair(job[0], job[1]));
				}
			}
		}
		return card(ICON_REFRESH, text("ceinDashSync"), null, rows);
	}

	private Node softwareCard(Snapshot s) {
		VBox rows = new VBox();
		for (String[] line : s.software) {
			rows.getChildren().add(pair(line[0], line[1]));
		}
		return card(ICON_SOFTWARE, text("ceinDashSoftware"), null, rows);
	}

	private Node pair(String name, String value) {
		Label left = new Label(name);
		left.getStyleClass().add("ceinDashPairName");
		left.setWrapText(true);
		left.setMaxWidth(Double.MAX_VALUE);
		HBox.setHgrow(left, Priority.ALWAYS);
		Label right = new Label(value);
		right.getStyleClass().add("ceinDashPairValue");
		right.setMinWidth(Region.USE_PREF_SIZE);
		HBox row = new HBox(12, left, right);
		row.setAlignment(Pos.CENTER_LEFT);
		row.getStyleClass().add("ceinDashRow");
		return row;
	}

	private Node card(String iconPath, String title, Integer count, Node body) {
		Label heading = new Label(title);
		heading.getStyleClass().add("ceinCardTitle");
		HBox.setHgrow(heading, Priority.ALWAYS);
		heading.setMaxWidth(Double.MAX_VALUE);
		HBox head = new HBox(10, icon(iconPath, "ceinIconStroke"), heading);
		head.setAlignment(Pos.CENTER_LEFT);
		head.getStyleClass().add("ceinDashCardHead");
		if (count != null) {
			Label chip = new Label(String.valueOf(count));
			chip.getStyleClass().addAll("ceinChip", "ceinChipGreen");
			head.getChildren().add(chip);
		}
		VBox box = new VBox(head, body);
		box.getStyleClass().addAll("ceinCard", "ceinDashCard", "ceinDashList");
		return box;
	}

	private Node empty(String message) {
		Label label = new Label(message);
		label.getStyleClass().addAll("ceinMuted", "ceinDashEmpty");
		return label;
	}

	private static SVGPath icon(String content, String styleClass) {
		SVGPath path = new SVGPath();
		path.setContent(content);
		path.getStyleClass().add(styleClass);
		return path;
	}
}
