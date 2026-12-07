package io.mosip.registration.cein;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Values shown in the SamaID top bar that are computed elsewhere (e.g. the last synchronisation
 * time computed by the home page). The top bar binds to them.
 */
public final class CeinStatus {

	private static final StringProperty LAST_SYNC = new SimpleStringProperty("");

	private static final java.util.List<String[]> SETTINGS_TABS = new java.util.ArrayList<>();

	private CeinStatus() {
	}

	/** Settings the logged-in user may open: {fxml, label}. */
	public static synchronized void setSettingsTabs(java.util.List<String[]> tabs) {
		SETTINGS_TABS.clear();
		SETTINGS_TABS.addAll(tabs);
	}

	public static synchronized java.util.List<String[]> getSettingsTabs() {
		return new java.util.ArrayList<>(SETTINGS_TABS);
	}

	public static StringProperty lastSyncProperty() {
		return LAST_SYNC;
	}

	public static void setLastSync(String value) {
		if (javafx.application.Platform.isFxApplicationThread()) {
			LAST_SYNC.set(value == null ? "" : value);
		} else {
			javafx.application.Platform.runLater(() -> LAST_SYNC.set(value == null ? "" : value));
		}
	}

	/** Label of a settings screen in the SamaID vocabulary (the server label is only the fallback). */
	public static String settingLabel(String fxml, String serverLabel) {
		String key = settingKey(fxml);
		try {
			java.util.ResourceBundle labels = io.mosip.registration.context.ApplicationContext.getInstance().getApplicationLanguageLabelBundle();
			if (key != null && labels.containsKey(key)) {
				return labels.getString(key);
			}
		} catch (RuntimeException e) {
			// fall back to the server label
		}
		return serverLabel;
	}

	private static String settingKey(String fxml) {
		if (fxml == null) return null;
		if (fxml.startsWith("DeviceSettings")) return "ceinSettingDevices";
		if (fxml.startsWith("ScheduledJobsSettings")) return "ceinSettingJobs";
		if (fxml.startsWith("GlobalConfigSettings")) return "ceinSettingConfig";
		return null;
	}

	/** Line icon (SVG path) of a settings screen. */
	public static String settingIcon(String fxml) {
		String key = settingKey(fxml);
		if ("ceinSettingDevices".equals(key)) {
			return "M12 11a1 1 0 1 0 0 2 1 1 0 0 0 0-2zM7.8 7.8a6 6 0 0 0 0 8.4M16.2 7.8a6 6 0 0 1 0 8.4M4.9 4.9a10 10 0 0 0 0 14.2M19.1 4.9a10 10 0 0 1 0 14.2";
		}
		if ("ceinSettingJobs".equals(key)) {
			return "M12 7v5l3 2M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0";
		}
		return "M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M16 4a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM10 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM18 16a2 2 0 1 0 0 4 2 2 0 0 0 0-4z";
	}

	/** Two-letter initials of a person's name ("Awa Ndiaye" -> "AN"). */
	public static String initials(String name) {
		if (name == null || name.isBlank()) {
			return "";
		}
		String[] parts = name.trim().split("\\s+");
		String first = parts[0].substring(0, 1);
		String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : (parts[0].length() > 1 ? parts[0].substring(1, 2) : "");
		return (first + last).toUpperCase();
	}

	/** First given name, for the greeting of the home page. */
	public static String firstName(String name) {
		if (name == null || name.isBlank()) {
			return "";
		}
		return name.trim().split("\\s+")[0];
	}
}
