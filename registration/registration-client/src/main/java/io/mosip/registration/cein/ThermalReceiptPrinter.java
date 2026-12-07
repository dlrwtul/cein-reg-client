package io.mosip.registration.cein;

import java.util.Comparator;
import java.util.Optional;

import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.registration.config.AppConfig;
import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Paper;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.web.WebEngine;

/**
 * Prints the acknowledgement receipt on a thermal roll printer (58 mm or 80 mm).
 *
 * <ol>
 * <li>Printer: the one whose name contains {@code mosip.registration.cein.receipt.printer-name},
 * otherwise the system default printer.</li>
 * <li>Paper: among the papers exposed by the driver, the one whose width is closest to the
 * roll width (within {@value #PAPER_WIDTH_TOLERANCE_MM} mm), the longest one first so that the
 * receipt is not split in several pages; hardware minimum margins.</li>
 * <li>Layout: a print-only stylesheet is injected in the receipt page so that the HTML template
 * (designed for A4) reflows on the narrow printable width: fluid tables, scaled images, compact
 * fonts. The on-screen preview is not affected ({@code @media print}).</li>
 * </ol>
 */
public final class ThermalReceiptPrinter {

	private static final String RECEIPT_SHIFT_MM = "mosip.registration.cein.receipt.shift-mm";
	private static final Logger LOGGER = AppConfig.getLogger(ThermalReceiptPrinter.class);

	public static final String PRINTER_NAME = "mosip.registration.cein.receipt.printer-name";

	private static final double PAPER_WIDTH_TOLERANCE_MM = 6;
	private static final double POINTS_PER_MM = 72d / 25.4d;
	private static final String STYLE_ID = "cein-thermal-print";

	private ThermalReceiptPrinter() {
	}

	/**
	 * @return true when the job was sent to the printer, false when no printer is available.
	 */
	public static boolean print(WebEngine engine, String jobName) {
		int rollWidthMm = CeinSettings.getReceiptRollWidthMm();
		Printer printer = findPrinter();
		if (printer == null) {
			LOGGER.error("SamaID receipt: no printer available");
			return false;
		}

		PrinterJob job = PrinterJob.createPrinterJob(printer);
		if (job == null) {
			LOGGER.error("SamaID receipt: unable to create a print job on {}", printer.getName());
			return false;
		}

		Paper paper = findRollPaper(printer, rollWidthMm).orElseGet(() -> {
			LOGGER.warn("SamaID receipt: no {} mm paper exposed by driver of {}, using its default paper",
					rollWidthMm, printer.getName());
			return printer.getDefaultPageLayout().getPaper();
		});
		PageLayout layout = printer.createPageLayout(paper, PageOrientation.PORTRAIT, Printer.MarginType.HARDWARE_MINIMUM);

		job.getJobSettings().setJobName(jobName);
		job.getJobSettings().setPageLayout(layout);

		injectThermalStyle(engine, CeinSettings.getReceiptPrintableWidthMm(), rollWidthMm, layout.getPrintableWidth());

		LOGGER.info("SamaID receipt: printing on {} - paper {} ({} x {} mm), printable width {} mm",
				printer.getName(), paper.getName(), Math.round(paper.getWidth() / POINTS_PER_MM),
				Math.round(paper.getHeight() / POINTS_PER_MM), Math.round(layout.getPrintableWidth() / POINTS_PER_MM));

		engine.print(job);
		return job.endJob();
	}

	private static Printer findPrinter() {
		String wanted = CeinSettings.getString(PRINTER_NAME, "");
		if (!wanted.isEmpty()) {
			for (Printer printer : Printer.getAllPrinters()) {
				if (printer.getName().toLowerCase().contains(wanted.toLowerCase())) {
					return printer;
				}
			}
			LOGGER.warn("SamaID receipt: printer \"{}\" not found, using the default printer", wanted);
		}
		return Printer.getDefaultPrinter();
	}

	static Optional<Paper> findRollPaper(Printer printer, int rollWidthMm) {
		return printer.getPrinterAttributes().getSupportedPapers().stream()
				.filter(p -> Math.abs(p.getWidth() / POINTS_PER_MM - rollWidthMm) <= PAPER_WIDTH_TOLERANCE_MM)
				.min(Comparator.<Paper>comparingDouble(p -> Math.abs(p.getWidth() / POINTS_PER_MM - rollWidthMm))
						.thenComparing(Comparator.comparingDouble(Paper::getHeight).reversed()));
	}

	/**
	 * Narrow-roll layout of the server template. Its tables are laid out for A4 (label | value |
	 * label in other language ...) and break letter by letter once squeezed in 48-72 mm, so every
	 * table row becomes a block: the label (first cell) on one line in bold, the values below, with
	 * a dotted rule between rows.
	 */
	static String rollCss(String body, String baseFont) {
		return body
				+ "body{font-family:Arial,Helvetica,sans-serif;font-size:" + baseFont + ";line-height:1.3;color:#000;}"
				+ "*{max-width:100%!important;box-sizing:border-box;}"
				+ ".cr-table{display:block;margin:0 0 4px 0;}"
				+ ".cr-row{display:block;padding:3px 0;border-bottom:1px dotted #000;}"
				+ ".cr-cell{display:block;word-break:normal;overflow-wrap:break-word;word-wrap:break-word;text-align:left;}"
				+ ".cr-cell.cr-first:not(.cr-last){font-size:.82em;font-weight:normal;color:#222;}"
				+ ".cr-row.cr-single .cr-cell{font-size:1em;font-weight:normal;color:#000;text-align:center;}"
				+ ".cr-cell:not(.cr-first){font-weight:bold;font-size:1.06em;}"
				+ ".cr-cell[dir=rtl]{text-align:right;}"
				+ ".cr-cell img{display:block;margin:2px auto;}"
				+ "img{max-width:100%!important;height:auto!important;}"
				+ "h1,h2,h3{font-size:1.15em!important;margin:3px 0!important;text-align:center;}"
				+ "hr{border:0;border-top:1px dashed #000;}";
	}

	/**
	 * Replaces every table of the template by blocks (table > row > cell become div.cr-table >
	 * div.cr-row > div.cr-cell, innermost tables first). Forcing {@code display:block} on cells does
	 * not change the layout in the embedded WebKit, rebuilding the DOM does.
	 */
	static final String STACK_SCRIPT = "(function(){if(document.body.getAttribute('data-cr'))return;document.body.setAttribute('data-cr','1');"
			+ "var tables=[].slice.call(document.getElementsByTagName('table')).reverse();"
			+ "tables.forEach(function(t){var box=document.createElement('div');box.className='cr-table';"
			+ "for(var r=0;r<t.rows.length;r++){var row=document.createElement('div');row.className='cr-row';"
			+ "var n=0;for(var c=0;c<t.rows[r].cells.length;c++){var cell=t.rows[r].cells[c];"
			+ "var txt=cell.textContent.replace(/\\s+/g,'');if(!txt&&!cell.getElementsByTagName('img').length)continue;"
			+ "var d=document.createElement('div');d.className='cr-cell'+(n==0?' cr-first':'');d.innerHTML=cell.innerHTML;"
			+ "if(cell.getAttribute('dir'))d.setAttribute('dir',cell.getAttribute('dir'));"
			+ "row.appendChild(d);n++;}"
			+ "if(n==1)row.className+=' cr-single';if(n>0)box.appendChild(row);}"
			+ "t.parentNode.replaceChild(box,t);});})();";

	private static void stackTables(WebEngine engine) {
		try {
			engine.executeScript(STACK_SCRIPT);
		} catch (RuntimeException e) {
			LOGGER.error("SamaID receipt: unable to stack the receipt tables", e);
		}
	}

	private static void injectStyle(WebEngine engine, String css, String styleId) {
		String script = "(function(){var s=document.getElementById('" + styleId + "');"
				+ "if(!s){s=document.createElement('style');s.id='" + styleId + "';"
				+ "(document.head||document.documentElement).appendChild(s);}"
				+ "s.textContent=" + jsString(css) + ";})();";
		try {
			engine.executeScript(script);
		} catch (RuntimeException e) {
			LOGGER.error("SamaID receipt: unable to inject the thermal stylesheet", e);
		}
		stackTables(engine);
	}

	/** On-screen preview: same narrow-roll layout as the printed receipt. */
	public static void applyPreviewStyle(WebEngine engine) {
		int rollWidthMm = CeinSettings.getReceiptRollWidthMm();
		if (rollWidthMm <= 0) {
			return;
		}
		String baseFont = rollWidthMm <= 58 ? "10px" : "12px";
		injectStyle(engine, rollCss("html,body{margin:0!important;}body{padding:8px 10px!important;min-width:0!important;}", baseFont), STYLE_ID + "-preview");
	}

	private static void injectThermalStyle(WebEngine engine, int printableWidthMm, int rollWidthMm, double layoutPrintablePts) {
		// 1 CSS px = 1 printer point while printing, so the font size in points is written in px
		String baseFont = rollWidthMm <= 58 ? "7.5px" : "9px";
		// WebEngine.print() lays the page out with 1 CSS px = 1 printer point, so the printable
		// width is expressed in px. This also keeps the receipt inside the roll when the driver
		// only exposes a wider (A4) paper.
		long bodyWidthPx = Math.round(printableWidthMm * POINTS_PER_MM);
		if (layoutPrintablePts > 0 && layoutPrintablePts < bodyWidthPx) {
			bodyWidthPx = Math.round(layoutPrintablePts);
		}
		// centred on the printable width (equal left and right space), optionally shifted for printers whose
		// roll is not fed straight: positive = to the right, negative = to the left
		long shiftPx = Math.round(CeinSettings.getInt(RECEIPT_SHIFT_MM, 0) * POINTS_PER_MM);
		String body = "@page{margin:0;}"
				+ "html{margin:0!important;padding:0!important;}"
				+ "body{margin:0 auto!important;padding:0 " + (shiftPx < 0 ? -shiftPx : 0) + "px 0 " + (shiftPx > 0 ? shiftPx : 0) + "px!important;"
				+ "min-width:0!important;width:" + bodyWidthPx + "px!important;text-align:center;}";
		injectStyle(engine, "@media print {" + rollCss(body, baseFont) + "}", STYLE_ID);
	}

	private static String jsString(String value) {
		return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
	}
}
