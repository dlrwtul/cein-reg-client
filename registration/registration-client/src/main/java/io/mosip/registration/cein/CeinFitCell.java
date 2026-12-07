package io.mosip.registration.cein;

import javafx.scene.control.TableCell;
import javafx.scene.text.Text;

/**
 * SamaID: plain text cell that widens its column to the full text (dates, statuses, operator ids are
 * never cut with an ellipsis). The column keeps the largest width seen so far.
 */
public class CeinFitCell<S, T> extends TableCell<S, T> {

	@Override
	protected void updateItem(T value, boolean empty) {
		super.updateItem(value, empty);
		if (empty || value == null) {
			setText(null);
			return;
		}
		String item = String.valueOf(value);
		setText(item);
		if (getTableColumn() == null) {
			return;
		}
		double widest = 0;
		for (String line : item.split("\n")) {
			Text measure = new Text(line);
			measure.setFont(getFont());
			widest = Math.max(widest, measure.getLayoutBounds().getWidth());
		}
		double needed = Math.ceil(widest) + getPadding().getLeft() + getPadding().getRight() + 8;
		if (getTableColumn().getMinWidth() < needed) {
			getTableColumn().setMinWidth(needed);
		}
	}
}
