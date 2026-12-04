package io.mosip.registration.cein;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/**
 * Table cell for an application / registration id: the id, and a "copy" icon at the end of the
 * cell that copies the id to the clipboard (shown while the row is hovered or selected, the icon
 * turns into a check mark for a moment once copied).
 */
public class CeinCopyCell<S> extends TableCell<S, String> {

	private static final String ICON_COPY = "M9 9h10v10H9zM5 15V5h10";
	private static final String ICON_DONE = "M5 12l5 5 9-10";

	private final Label text = new Label();
	private final SVGPath icon = new SVGPath();
	private final Button copy = new Button();
	private final Tooltip tooltip = new Tooltip();
	private final HBox box;
	private final String copyLabel;
	private final String copiedLabel;
	private final PauseTransition reset = new PauseTransition(Duration.millis(1400));

	public CeinCopyCell(String copyLabel, String copiedLabel) {
		this.copyLabel = copyLabel;
		this.copiedLabel = copiedLabel;
		getStyleClass().add("ceinCopyCell");
		text.getStyleClass().add("ceinCopyText");
		icon.setContent(ICON_COPY);
		icon.getStyleClass().addAll("ceinIconStroke", "ceinCopyIcon");
		copy.setGraphic(icon);
		copy.getStyleClass().add("ceinCopyButton");
		copy.setFocusTraversable(false);
		tooltip.setText(copyLabel);
		copy.setTooltip(tooltip);
		copy.setOnAction(event -> {
			String value = getItem();
			if (value != null) {
				ClipboardContent content = new ClipboardContent();
				content.putString(value);
				Clipboard.getSystemClipboard().setContent(content);
				icon.setContent(ICON_DONE);
				copy.getStyleClass().add("ceinCopyDone");
				tooltip.setText(copiedLabel);
				reset.playFromStart();
			}
			event.consume();
		});
		reset.setOnFinished(event -> resetIcon());

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		// the id is always shown in full: never ellipsised, the column grows to fit it
		text.setMinWidth(Region.USE_PREF_SIZE);
		text.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
		text.fontProperty().addListener((observable, oldFont, newFont) -> fitColumn());
		box = new HBox(6, text, spacer, copy);
		box.setAlignment(Pos.CENTER_LEFT);
		setContentDisplay(ContentDisplay.GRAPHIC_ONLY);

		// visible while the row is hovered or selected
		tableRowProperty().addListener((observable, oldRow, newRow) -> {
			copy.visibleProperty().unbind();
			if (newRow != null) {
				copy.visibleProperty().bind(newRow.hoverProperty().or(newRow.selectedProperty()));
			} else {
				copy.setVisible(false);
			}
		});
		copy.setVisible(false);
	}

	private void resetIcon() {
		icon.setContent(ICON_COPY);
		copy.getStyleClass().remove("ceinCopyDone");
		tooltip.setText(copyLabel);
	}

	/** Text shown for the id; override to add details (second line...). */
	protected String display(String item) {
		return item;
	}

	@Override
	protected void updateItem(String item, boolean empty) {
		super.updateItem(item, empty);
		resetIcon();
		if (empty || item == null) {
			setGraphic(null);
			setText(null);
		} else {
			text.setText(display(item));
			setText(null);
			setGraphic(box);
			fitColumn();
		}
	}

	/** Grows the column so that the longest line of the id fits next to the copy icon. */
	private void fitColumn() {
		if (getTableColumn() == null || text.getText() == null) {
			return;
		}
		double widest = 0;
		for (String line : text.getText().split("\n")) {
			javafx.scene.text.Text measure = new javafx.scene.text.Text(line);
			measure.setFont(text.getFont());
			widest = Math.max(widest, measure.getLayoutBounds().getWidth());
		}
		// text + gap + icon button (28) + cell padding (14) + margin
		double needed = Math.ceil(widest) + 6 + 28 + 14 + 6;
		if (getTableColumn().getMinWidth() < needed) {
			getTableColumn().setMinWidth(needed);
		}
	}

	/** Row of the cell, for subclasses. */
	protected TableRow<S> row() {
		return getTableRow();
	}
}
