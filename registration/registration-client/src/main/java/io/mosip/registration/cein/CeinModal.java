package io.mosip.registration.cein;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * SamaID modal dialog (rounded card with a soft shadow on a transparent window): icon badge, title,
 * subtitle, content, optional legend, footer with a counter and a "Done" button. Used for rare
 * operations that would otherwise overload a page (biometric exceptions).
 */
public final class CeinModal {

	private CeinModal() {
	}

	/** The card, inside a padded transparent root (room for the shadow). */
	public static StackPane buildRoot(Runnable close, String iconPath, String title, String subtitle, Node body,
			Node legend, Label counter, String doneText) {
		SVGPath icon = new SVGPath();
		icon.setContent(iconPath);
		icon.getStyleClass().addAll("ceinIconStroke", "ceinIconWarn");
		StackPane badge = new StackPane(icon);
		badge.getStyleClass().add("ceinModalBadge");

		Label titleLabel = new Label(title);
		titleLabel.getStyleClass().add("ceinModalTitle");
		Label subtitleLabel = new Label(subtitle);
		subtitleLabel.getStyleClass().add("ceinModalSubtitle");
		subtitleLabel.setWrapText(true);
		subtitleLabel.setMinHeight(Region.USE_PREF_SIZE);
		VBox titles = new VBox(4, titleLabel, subtitleLabel);
		HBox.setHgrow(titles, Priority.ALWAYS);

		SVGPath cross = new SVGPath();
		cross.setContent("M6 6l12 12M18 6L6 18");
		cross.getStyleClass().add("ceinIconStroke");
		Button closeButton = new Button();
		closeButton.setGraphic(cross);
		closeButton.getStyleClass().add("ceinIconButton");
		closeButton.setOnAction(e -> close.run());
		HBox header = new HBox(14, badge, titles, closeButton);
		header.getStyleClass().add("ceinModalHeader");

		StackPane stage = new StackPane(body);
		stage.getStyleClass().add("ceinBioStage");
		stage.setMinHeight(230);
		VBox bodyBox = new VBox(14, stage);
		bodyBox.getStyleClass().add("ceinModalBody");
		if (legend != null) {
			bodyBox.getChildren().add(legend);
		}

		counter.getStyleClass().add("ceinModalCounter");
		Button done = new Button(doneText);
		done.getStyleClass().addAll("contiuneButton", "ceinListAction");
		done.setDefaultButton(true);
		done.setOnAction(e -> close.run());
		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		HBox footer = new HBox(12, counter, spacer, done);
		footer.setAlignment(Pos.CENTER_LEFT);
		footer.getStyleClass().add("ceinModalFooter");

		VBox card = new VBox(header, bodyBox, footer);
		card.getStyleClass().add("ceinModalCard");
		card.setMinWidth(480);
		card.setPrefWidth(560);
		card.setMaxWidth(640);
		StackPane root = new StackPane(card);
		root.getStyleClass().add("ceinModalRoot");
		return root;
	}

	/** Shows the modal on its owner and waits. {@code body} is re-parented by the caller afterwards. */
	public static void showAndWait(Stage owner, String iconPath, String title, String subtitle, Node body, Node legend,
			Label counter, String doneText, Runnable onShown) {
		Stage modal = new Stage(StageStyle.TRANSPARENT);
		modal.initOwner(owner);
		modal.initModality(Modality.WINDOW_MODAL);
		StackPane root = buildRoot(modal::close, iconPath, title, subtitle, body, legend, counter, doneText);
		Scene scene = new Scene(root);
		scene.setFill(Color.TRANSPARENT);
		scene.getStylesheets().addAll(owner.getScene().getStylesheets());
		scene.setOnKeyPressed(e -> {
			if (e.getCode() == KeyCode.ESCAPE) {
				modal.close();
			}
		});
		modal.setScene(scene);
		modal.setOnShown(e -> {
			modal.setX(owner.getX() + (owner.getWidth() - modal.getWidth()) / 2);
			modal.setY(owner.getY() + Math.max(24, (owner.getHeight() - modal.getHeight()) / 2));
			if (onShown != null) {
				onShown.run();
			}
		});
		modal.showAndWait();
		root.getChildren().clear();
	}

	/**
	 * Large dialog for reading content (a dossier preview): header with icon, title, subtitle and a
	 * close cross, the body filling the card, and a footer with the given actions on the right. The
	 * size follows the owner window.
	 */
	public static void showLarge(Stage owner, String iconPath, String title, String subtitle, Node body,
			java.util.List<Node> actions, Runnable afterClose) {
		Stage modal = new Stage(StageStyle.TRANSPARENT);
		modal.initOwner(owner);
		modal.initModality(Modality.WINDOW_MODAL);

		SVGPath icon = new SVGPath();
		icon.setContent(iconPath);
		icon.getStyleClass().addAll("ceinIconStroke", "ceinIconGreen");
		StackPane badge = new StackPane(icon);
		badge.getStyleClass().addAll("ceinModalBadge", "ceinModalBadgeGreen");
		Label titleLabel = new Label(title);
		titleLabel.getStyleClass().add("ceinModalTitle");
		Label subtitleLabel = new Label(subtitle);
		subtitleLabel.getStyleClass().add("ceinModalSubtitle");
		VBox titles = new VBox(4, titleLabel, subtitleLabel);
		HBox.setHgrow(titles, Priority.ALWAYS);
		SVGPath cross = new SVGPath();
		cross.setContent("M6 6l12 12M18 6L6 18");
		cross.getStyleClass().add("ceinIconStroke");
		Button closeButton = new Button();
		closeButton.setGraphic(cross);
		closeButton.getStyleClass().add("ceinIconButton");
		closeButton.setOnAction(e -> modal.close());
		HBox header = new HBox(14, badge, titles, closeButton);
		header.getStyleClass().add("ceinModalHeader");

		StackPane page = new StackPane(body);
		page.getStyleClass().add("ceinLargePage");
		VBox.setVgrow(page, Priority.ALWAYS);
		VBox bodyBox = new VBox(page);
		bodyBox.getStyleClass().add("ceinModalBody");
		VBox.setVgrow(bodyBox, Priority.ALWAYS);

		Region spacer = new Region();
		HBox.setHgrow(spacer, Priority.ALWAYS);
		HBox footer = new HBox(12);
		footer.getChildren().add(spacer);
		footer.getChildren().addAll(actions);
		footer.setAlignment(Pos.CENTER_RIGHT);
		footer.getStyleClass().add("ceinModalFooter");

		VBox card = new VBox(header, bodyBox, footer);
		card.getStyleClass().add("ceinModalCard");
		card.setPrefWidth(Math.min(1100, Math.max(640, owner.getWidth() * 0.86)));
		card.setPrefHeight(Math.max(480, owner.getHeight() * 0.88));
		card.setMinWidth(560);
		card.setMaxWidth(1100);
		StackPane root = new StackPane(card);
		root.getStyleClass().add("ceinModalRoot");

		Scene scene = new Scene(root);
		scene.setFill(Color.TRANSPARENT);
		scene.getStylesheets().addAll(owner.getScene().getStylesheets());
		scene.setOnKeyPressed(e -> {
			if (e.getCode() == KeyCode.ESCAPE) {
				modal.close();
			}
		});
		modal.setScene(scene);
		modal.setOnShown(e -> {
			modal.setX(owner.getX() + (owner.getWidth() - modal.getWidth()) / 2);
			modal.setY(owner.getY() + Math.max(8, (owner.getHeight() - modal.getHeight()) / 2));
		});
		modal.showAndWait();
		root.getChildren().clear();
		if (afterClose != null) {
			afterClose.run();
		}
	}
}
