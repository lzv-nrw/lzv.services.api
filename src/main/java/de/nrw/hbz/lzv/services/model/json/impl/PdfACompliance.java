/**
 * 
 */
package de.nrw.hbz.lzv.services.model.json.impl;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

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
