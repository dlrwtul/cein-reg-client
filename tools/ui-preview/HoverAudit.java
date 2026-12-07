import java.util.*;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Shape;
import javafx.scene.text.Text;

/**
 * Forces the hover / pressed / focused states of every button-like control of a screen and reports the
 * ones whose text or icon is unreadable on the background of that state (contrast below 3:1).
 */
public class HoverAudit {
	static double lum(Color c) {
		double[] v = { c.getRed(), c.getGreen(), c.getBlue() };
		for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
		return .2126 * v[0] + .7152 * v[1] + .0722 * v[2];
	}
	static double contrast(Color a, Color b) {
		double l1 = lum(a), l2 = lum(b);
		return (Math.max(l1, l2) + .05) / (Math.min(l1, l2) + .05);
	}
	static Color over(Color top, Color base) {
		double a = top.getOpacity();
		return new Color(base.getRed() * (1 - a) + top.getRed() * a, base.getGreen() * (1 - a) + top.getGreen() * a, base.getBlue() * (1 - a) + top.getBlue() * a, 1);
	}
	/** Colour seen behind the node: its own fills, then its ancestors'. */
	static Color backdrop(Node n) {
		List<Color> layers = new ArrayList<>();
		for (Node p = n; p != null; p = p.getParent()) {
			if (p instanceof Region) {
				Background b = ((Region) p).getBackground();
				if (b != null) {
					for (BackgroundFill f : b.getFills()) {
						if (f.getFill() instanceof Color && f.getInsets().getTop() == 0 && ((Color) f.getFill()).getOpacity() > 0) layers.add((Color) f.getFill());
					}
				}
			}
			if (!layers.isEmpty() && layers.get(layers.size() - 1).getOpacity() >= 0.99) break;
		}
		Color base = Color.WHITE;
		for (int i = layers.size() - 1; i >= 0; i--) base = over(layers.get(i), base);
		return base;
	}
	static final String[] PS = { "hover", "armed", "pressed", "focused", "selected", "disabled" };
	static void set(Node n, String... on) {
		for (String ps : PS) n.pseudoClassStateChanged(PseudoClass.getPseudoClass(ps), false);
		for (String ps : on) n.pseudoClassStateChanged(PseudoClass.getPseudoClass(ps), true);
	}
	static List<Node> all(Node root, List<Node> out) {
		if (root instanceof ButtonBase || root instanceof MenuButton) out.add(root);
		if (root instanceof Parent) for (Node c : ((Parent) root).getChildrenUnmodifiable()) all(c, out);
		return out;
	}
	public static void audit(String screen, Parent root) {
		Set<String> seen = new HashSet<>();
		String[][] states = { {}, { "hover" }, { "hover", "armed", "pressed" } };
		int buttons = 0;
		for (Node n : all(root, new ArrayList<>())) {
			if (!n.isVisible() || n.getScene() == null) continue;
			buttons++;
			boolean[] toggled = {};
			for (String[] s : states) {
				if (n instanceof ToggleButton && s.length == 0) {
					// both the unselected and the selected look matter
				}
				set(n, s);
				n.applyCss();
				check(screen, n, s, seen);
				if (n instanceof ToggleButton) {
					String[] sel = Arrays.copyOf(s, s.length + 1);
					sel[s.length] = "selected";
					set(n, sel);
					n.applyCss();
					check(screen, n, sel, seen);
				}
			}
			set(n);
			n.applyCss();
		}
		System.out.println("AUDIT " + screen + ": " + buttons + " buttons");
	}
	static void check(String screen, Node n, String[] s, Set<String> seen) {
		Color bg = backdrop(n);
		List<Color> fg = new ArrayList<>();
		for (Node t : n.lookupAll(".text")) {
			if (t instanceof Text && !((Text) t).getText().isEmpty() && t.isVisible() && ((Text) t).getFill() instanceof Color) fg.add((Color) ((Text) t).getFill());
		}
		Node g = n instanceof Labeled ? ((Labeled) n).getGraphic() : null;
		if (g != null) {
			List<Node> shapes = new ArrayList<>();
			collect(g, shapes);
			for (Node sh : shapes) {
				Shape sp = (Shape) sh;
				if (sp.getParent() != null && !sp.isVisible()) continue;
				Paint p = sp.getFill() instanceof Color && ((Color) sp.getFill()).getOpacity() > 0.3 ? sp.getFill() : sp.getStroke();
				if (p instanceof Color && ((Color) p).getOpacity() > 0.3) fg.add((Color) p);
			}
		}
		String key = n.getStyleClass() + String.join("+", s) + (n.getId() == null ? "" : "");
		for (Color f : fg) {
			Color eff = f.getOpacity() < 1 ? over(f, bg) : f;
			double k = contrast(eff, bg);
			if (k < 3.0 && seen.add(key)) {
				System.out.printf("LOW  %-14s id=%-22s %-40s state=%-22s contrast=%.2f fg=%s bg=%s%n", screen, n.getId(), n.getStyleClass(), s.length == 0 ? "normal" : String.join("+", s), k, f, bg);
			}
		}
	}
	static void collect(Node n, List<Node> out) {
		if (n instanceof SVGPath || (n instanceof Shape && !(n instanceof Text))) out.add(n);
		if (n instanceof Parent) for (Node c : ((Parent) n).getChildrenUnmodifiable()) collect(c, out);
	}
}
