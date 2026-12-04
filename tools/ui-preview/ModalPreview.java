import java.io.File;
import java.util.concurrent.CountDownLatch;

import javax.imageio.ImageIO;

import io.mosip.registration.cein.CeinModal;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/** Renders the biometric exceptions modal (CeinModal) with a mock hand. usage: ModalPreview <resDir> <css> <out.png> */
public class ModalPreview {
	public static void main(String[] args) throws Exception {
		File fonts = new File(args[0], "fonts");
		for (File f : fonts.listFiles((d, n) -> n.endsWith(".ttf"))) {
			Font.loadFont(f.toURI().toString(), 12);
		}
		CountDownLatch started = new CountDownLatch(1);
		Platform.startup(started::countDown);
		started.await();
		CountDownLatch done = new CountDownLatch(1);
		Platform.runLater(() -> {
			try {
				Pane hand = new Pane();
				double[][] f = { { 10, 70, 38, 110 }, { 62, 30, 38, 150 }, { 114, 14, 38, 166 }, { 166, 40, 38, 140 } };
				for (int i = 0; i < f.length; i++) {
					Rectangle r = new Rectangle(f[i][0], f[i][1], f[i][2], f[i][3]);
					r.setArcWidth(36);
					r.setArcHeight(36);
					r.setFill(i == 1 ? Color.WHITE : Color.web("#2E3B47"));
					if (i == 1) {
						r.setStroke(Color.web("#B3261E"));
						r.getStrokeDashArray().addAll(5.0, 5.0);
						r.setStrokeWidth(1.6);
					}
					hand.getChildren().add(r);
				}
				Rectangle palm = new Rectangle(10, 150, 194, 80);
				palm.setArcWidth(40);
				palm.setArcHeight(40);
				palm.setFill(Color.web("#2E3B47"));
				hand.getChildren().add(palm);
				hand.setPrefSize(214, 232);
				hand.setMinSize(214, 232);
				hand.setMaxSize(214, 232);
				VBox body = new VBox(hand);
				body.setAlignment(Pos.CENTER);

				Label counter = new Label("1 exception");
				counter.getStyleClass().add("ceinModalCounterOn");
				Label ok = new Label("Capturé normalement");
				ok.getStyleClass().add("ceinExceptionLegend");
				Rectangle s1 = new Rectangle(10, 16, Color.web("#2E3B47"));
				s1.setArcWidth(8);
				s1.setArcHeight(8);
				ok.setGraphic(s1);
				ok.setGraphicTextGap(8);
				Label ex = new Label("Exception (absent, blessé)");
				ex.getStyleClass().add("ceinExceptionLegend");
				Rectangle s2 = new Rectangle(10, 16, Color.WHITE);
				s2.setStroke(Color.web("#B3261E"));
				s2.getStrokeDashArray().addAll(3.0, 3.0);
				s2.setArcWidth(8);
				s2.setArcHeight(8);
				ex.setGraphic(s2);
				ex.setGraphicTextGap(8);
				HBox legend = new HBox(18, ok, ex);
				legend.setAlignment(Pos.CENTER);

				StackPane root = CeinModal.buildRoot(() -> {}, "M12 8v5M12 16.5v.01M10.3 3.9 2.5 17.4A2 2 0 0 0 4.2 20.4h15.6a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z",
						"Exceptions biométriques",
						"Cliquez sur un doigt ou un œil pour le déclarer en exception (absent, blessé). Une exception impose la photo d'exception et l'approbation du superviseur.",
						body, legend, counter, "Terminer");
				root.setStyle("-fx-background-color: #D9DEE2;");
				Scene scene = new Scene(root, 640, 560);
				scene.getStylesheets().add(new File(args[0], args[1]).toURI().toString());
				Stage stage = new Stage();
				stage.setScene(scene);
				stage.show();
				root.applyCss();
				root.layout();
				ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png", new File(args[2]));
				System.out.println("OK");
			} catch (Throwable t) {
				t.printStackTrace();
			} finally {
				done.countDown();
			}
		});
		done.await();
		Platform.exit();
	}
}
