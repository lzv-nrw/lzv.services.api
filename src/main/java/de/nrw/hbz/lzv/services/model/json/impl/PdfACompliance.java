/**
 * 
 */
package de.nrw.hbz.lzv.services.model.json.impl;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import org.json.JSONArray;

import de.nrw.hbz.lzv.services.model.json.model.PdfAComplianceModel;
import de.nrw.hbz.lzv.services.model.pdf.model.Compliance;

/**
 * 
 */
public class PdfACompliance {

	private static Logger logger = LogManager.getLogger(PdfACompliance.class);
	private JSONObject pdfACompl = new JSONObject();

	public void setIsPdfACompliant(boolean compliance) {
		logger.debug("found is compliant: " + Boolean.toString(compliance));
		pdfACompl.put("pdfACompliance", Boolean.toString(compliance));
	}

	/**
	 * @param level prefLabel of PDF/A level aka flavour
	 */
	public void setCompliance(String level) {
		PdfAComplianceModel complianceModel = new PdfAComplianceModel();
		complianceModel.setId(Compliance.getComplianceFormat(level));
		complianceModel.setPrefLabel(level);
		pdfACompl.put("complianceLevel", complianceModel.getMap());
	}

	/**
	 * @param count number of Errors
	 * @param count description of Error
	 */
	public void addError(int count, String description) {

		if (!pdfACompl.has("errors")) {
			pdfACompl.put("errors", new JSONArray());
		}

		JSONObject error = new JSONObject();
		error.put("description", description);
		error.put("count", count);

		pdfACompl.getJSONArray("errors").put(error);
	}

	/**
	 * @return PdfModel as html fragment
	 */
	public String toHtml() {
		String listStart = "<div class=\"contentHeading\">ermittelter PDF/A-Standard und weitergehende Informationen:</div>\n";
		String listEnd = "</ul>\n";
		StringBuffer htmlBuffer = new StringBuffer();

		htmlBuffer.append(listStart);

		if (pdfACompl.get("pdfACompliance").toString().equals("true")) {

			String levelLabel = (String) pdfACompl.getJSONObject("complianceLevel").get("prefLabel");
			String formatUrl = Compliance.getComplianceUrl(levelLabel);
			String kostUrl = Compliance.getKostUrl(levelLabel);
			htmlBuffer.append(
					"<p class=\"success\">Die Datei entspricht dem PDF/A-Standard. <i class=\"fa-solid fa-check\"></i></p>");
			htmlBuffer.append("<ul><li>Version und Konformitätsstufe der Datei: " + levelLabel + "</li>");
			htmlBuffer.append("<li>weitergehende Informationen zu <b>diesem</b> PDF/A-Standard und der Konformitätsstufe:");
			htmlBuffer.append("<ul>");
			if (kostUrl != null) {
				htmlBuffer.append("<li><a target='_blank' href='" + kostUrl
						+ "' title='KOST weitergehende Informationen'>KOST<i class=\"fa-solid fa-arrow-up-right-from-square\"></i></a></li>");
			}
			htmlBuffer.append("<li><a target='_blank' href='" + formatUrl
					+ "' title='PRONOM-Datenbank weitergehende Informationen'>PRONOM<i class=\"fa-solid fa-arrow-up-right-from-square\"></i></a></li>");
			htmlBuffer.append("</ul></ul>");
		} else {

			htmlBuffer.append(
					"<p class=\"error\">Die Datei entspricht keinem PDF/A-Standard. <i class=\"fa-solid fa-xmark\"></i></p>");

			if (pdfACompl.has("errors")) {
				JSONArray errors = pdfACompl.getJSONArray("errors");
				htmlBuffer.append("<ul>");
				htmlBuffer.append("<li><b>Fehlerhinweise:</b>");
				htmlBuffer.append("<ul>");
				for (int i = 0; i < errors.length(); i++) {
					JSONObject error = errors.getJSONObject(i);
					htmlBuffer.append("<li>").append(error.getString("description")).append(" (Anzahl: ")
							.append(error.getInt("count")).append(")").append("</li>");
				}
				htmlBuffer.append("</ul>");
				htmlBuffer.append("</li>");
			}
		}

		htmlBuffer.append(listEnd);
		return htmlBuffer.toString();
	}

	public String toJson() {
		return pdfACompl.toString(3);
	}

	public JSONObject getJSONObject() {
		return pdfACompl;
	}

}
