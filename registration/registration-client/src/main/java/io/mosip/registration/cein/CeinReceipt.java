package io.mosip.registration.cein;

import java.util.List;
import java.util.ResourceBundle;

/**
 * SamaID: compact acknowledgement receipt shown and printed after a registration. Only five items:
 * the QR code, the registration id, the applicant's first and last name, the phone number and the
 * registration centre. The full server template stays in the packet (approval, upload); this page is
 * what the applicant takes away, sized for a 58/80 mm roll.
 */
public final class CeinReceipt {

	public static final String PHONE_FIELDS = "mosip.registration.cein.receipt.phone-fields";
	public static final String DEFAULT_PHONE_FIELDS = "phone";

	private CeinReceipt() {
	}

	/** First value found among the comma separated demographic field ids of {@code fields}. */
	public static String join(java.util.Map<String, Object> demographics, String[] fields, boolean all) {
		StringBuilder text = new StringBuilder();
		for (String field : fields) {
			String value = text(demographics.get(field));
			if (value.isEmpty()) {
				continue;
			}
			if (!all) {
				return value;
			}
			text.append(text.length() > 0 ? " " : "").append(value);
		}
		return text.toString();
	}

	private static String text(Object value) {
		if (value instanceof String) {
			return ((String) value).trim();
		}
		if (value instanceof List && !((List<?>) value).isEmpty()) {
			Object first = ((List<?>) value).get(0);
			try {
				Object v = first.getClass().getMethod("getValue").invoke(first);
				return v == null ? "" : v.toString().trim();
			} catch (ReflectiveOperationException exception) {
				return "";
			}
		}
		return "";
	}

	private static final String[] NOT_A_PERSON = { "father", "mother", "parent", "guardian", "relation", "introducer", "spouse",
			"user", "nationality", "residence", "place", "country", "document", "proof", "biometric", "case", "blood" };

	private static boolean excluded(String key) {
		for (String word : NOT_A_PERSON) {
			if (key.contains(word)) {
				return true;
			}
		}
		return false;
	}

	/** Value of the first demographic field whose id contains one of the {@code words} (ids lower-cased). */
	private static String find(java.util.Map<String, Object> demographics, String... words) {
		for (String word : words) {
			for (java.util.Map.Entry<String, Object> entry : demographics.entrySet()) {
				String key = entry.getKey() == null ? "" : entry.getKey().toLowerCase();
				if (key.contains(word) && !excluded(key)) {
					String value = text(entry.getValue());
					if (!value.isEmpty()) {
						return value;
					}
				}
			}
		}
		return "";
	}

	/**
	 * Applicant name: the configured fields, else whatever looks like a first name + last name, else a
	 * full name field (the ids of the identity schema differ from one deployment to the other).
	 */
	public static String applicantName(java.util.Map<String, Object> demographics, String[] configured) {
		String name = join(demographics, configured, true);
		if (!name.isEmpty()) {
			return name;
		}
		String first = find(demographics, "firstname", "givenname", "forename", "prenom", "first");
		String last = find(demographics, "lastname", "surname", "familyname", "last", "nom");
		name = (first + " " + last).trim();
		if (!name.isEmpty() && !first.equals(last)) {
			return name;
		}
		return find(demographics, "fullname", "name");
	}

	/** Phone number: the configured fields, else a field whose id says phone / mobile / tel. */
	public static String applicantPhone(java.util.Map<String, Object> demographics) {
		String phone = join(demographics, phoneFields(), false);
		return phone.isEmpty() ? find(demographics, "phone", "mobile", "gsm", "tel", "cell") : phone;
	}

	public static String[] phoneFields() {
		return CeinSettings.getString(PHONE_FIELDS, DEFAULT_PHONE_FIELDS).split("\\s*,\\s*");
	}

	/**
	 * @param qr data URI of the QR code image (may be empty)
	 */
	public static String html(ResourceBundle labels, boolean rtl, String qr, String rid, String name, String phone,
			String center) {
		StringBuilder html = new StringBuilder(2048);
		html.append("<html><head><meta charset=\"UTF-8\"><style>")
				.append("body{font-family:Arial,Helvetica,sans-serif;color:#000;margin:0;padding:10px 12px;text-align:center;}")
				.append(".qr{display:block;margin:4px auto 10px auto;width:140px;height:140px;}")
				.append(".row{padding:6px 0;border-top:1px dotted #000;text-align:center;}")
				.append(".label{font-size:.78em;color:#222;margin-bottom:2px;}")
				.append(".value{font-size:1.1em;font-weight:bold;word-wrap:break-word;overflow-wrap:break-word;}")
				.append(".rid{font-size:1.2em;letter-spacing:.5px;}")
				.append("</style></head><body").append(rtl ? " dir=\"rtl\"" : "").append(">");
		if (qr != null && !qr.isEmpty()) {
			html.append("<img class=\"qr\" src=\"").append(escape(qr)).append("\"/>");
		}
		row(html, labels.getString("ceinReceiptRid"), rid, "rid");
		row(html, labels.getString("ceinReceiptName"), name, "");
		row(html, labels.getString("ceinReceiptPhone"), phone, "");
		row(html, labels.getString("ceinReceiptCenter"), center, "");
		return html.append("</body></html>").toString();
	}

	private static void row(StringBuilder html, String label, String value, String extraClass) {
		if (value == null || value.trim().isEmpty()) {
			return;
		}
		html.append("<div class=\"row\"><div class=\"label\">").append(escape(label)).append("</div><div class=\"value ")
				.append(extraClass).append("\">").append(escape(value)).append("</div></div>");
	}

	private static String escape(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}
