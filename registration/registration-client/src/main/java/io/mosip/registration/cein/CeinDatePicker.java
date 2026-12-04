package io.mosip.registration.cein;

import java.time.DateTimeException;
import java.time.LocalDate;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/**
 * Calendar button of the date of birth controls: opens a calendar and writes the chosen day into
 * the DD / MM / YYYY text fields of MOSIP (their listeners keep doing the validation, the age
 * computation and the storage in the registration). Typing stays possible.
 */
public final class CeinDatePicker {

	private static final LocalDate OLDEST = LocalDate.of(1900, 1, 1);

	private CeinDatePicker() {
	}

	/**
	 * @param spacerStyleClass style class of the field labels, so that the button lines up with the
	 *                         text fields placed beside it
	 */
	public static Node create(TextField dd, TextField mm, TextField yyyy, String tooltip, String spacerStyleClass) {
		DatePicker picker = new DatePicker();
		picker.setOpacity(0);
		picker.setMouseTransparent(true);
		picker.setFocusTraversable(false);
		picker.setPrefSize(44, 44);
		picker.setMaxSize(44, 44);
		picker.setEditable(false);
		picker.setDayCellFactory(p -> new DateCell() {
			@Override
			public void updateItem(LocalDate item, boolean empty) {
				super.updateItem(item, empty);
				if (!empty && item != null && (item.isAfter(LocalDate.now()) || item.isBefore(OLDEST))) {
					setDisable(true);
					getStyleClass().add("ceinDayDisabled");
				}
			}
		});

		final boolean[] updating = { false };
		picker.valueProperty().addListener((o, oldValue, date) -> {
			if (updating[0] || date == null) {
				return;
			}
			yyyy.setText(String.format("%04d", date.getYear()));
			mm.setText(String.format("%02d", date.getMonthValue()));
			dd.setText(String.format("%02d", date.getDayOfMonth()));
		});

		SVGPath icon = new SVGPath();
		icon.setContent("M5 6h14a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1z M4 10h16 M8 3v4 M16 3v4");
		icon.getStyleClass().add("ceinIconStroke");
		Button button = new Button();
		button.setGraphic(icon);
		button.setMnemonicParsing(false);
		button.setFocusTraversable(false);
		button.getStyleClass().addAll("ceinSecondary", "ceinCalendarButton");
		if (tooltip != null) {
			button.setTooltip(new javafx.scene.control.Tooltip(tooltip));
		}
		button.setOnAction(event -> {
			updating[0] = true;
			picker.setValue(current(dd, mm, yyyy));
			updating[0] = false;
			picker.show();
		});

		StackPane stack = new StackPane(picker, button);
		Label spacer = new Label("X");
		spacer.getStyleClass().add(spacerStyleClass);
		spacer.setVisible(false);
		VBox box = new VBox(spacer, stack);
		return box;
	}

	private static LocalDate current(TextField dd, TextField mm, TextField yyyy) {
		try {
			LocalDate date = LocalDate.of(Integer.parseInt(yyyy.getText().trim()), Integer.parseInt(mm.getText().trim()),
					Integer.parseInt(dd.getText().trim()));
			return date.isAfter(LocalDate.now()) || date.isBefore(OLDEST) ? null : date;
		} catch (NumberFormatException | DateTimeException exception) {
			return null;
		}
	}
}
