/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.pdfbox.service.impl;

import java.io.File;
import java.io.IOException;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.json.JSONObject;

import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.model.pdf.model.Version;
import de.nrw.hbz.lzv.services.template.HtmlTemplate;

/**
 * 
 */
public class Analyzer extends de.nrw.hbz.lzv.services.impl.Analyzer {

	@Override
	public void analyze(File file, String fileName) {

		this.fileName = fileName;
		PDDocument pdDoc;
		try {
			pdDoc = Loader.loadPDF(file);
			pdfInfo = getPdfInfo(pdDoc);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		// TODO Auto-generated method stub
	}

	/**
	 * get the information stored in the PDF information part
	 * 
	 * @return
	 */
	private PdfInfo getPdfInfo(PDDocument pdDocument) {
		PdfInfoProvider infoProvider = new PdfInfoProvider(pdDocument);
		return infoProvider.getPdfInfo();
	}

	@Override
	public String getHtml() {

		resultBuffer.append(HtmlTemplate.getHtmlHead());

		resultBuffer.append("<h1>Ergebnis der Analyse mit PDFBox</h1>\n");
		resultBuffer.append("<h2>zur Analyse ausgewählte Datei: " + fileName + "</h2>\n");

		if (pdfInfo == null || pdfInfo.getJSONObject().isEmpty()) {
			resultBuffer.append(
					"<div class=\"contentHeading\">ausgelesene PDF-Metadaten:</div><ul>\n<li>Keine Informationen verfügbar oder extrahierbar</li>\n</ul>\n");
		} else {
			resultBuffer.append(pdfInfo.toHtml());

			String version = pdfInfo.getJSONObject().optString("version", null);

			if (version != null && !version.isEmpty()) {
				String versionFormat = Version.getVersionFormat(version);
				String formatUrl = Version.getVersionUrl(version);

				resultBuffer.append("<ul>\n<li style='margin-top:15px;'>").append("PDF-Version: ").append(version)
						.append(", PRONOM-ID ").append("<a target='_blank' rel='noopener noreferrer' href='").append(formatUrl)
						.append("'>").append(versionFormat).append("</a></li>\n</ul>\n");

			}
		}
		resultBuffer.append(
				"<p class='next-action'><i class=\"fa-solid fa-magnifying-glass\"></i><a href=\"/lzv-jsp/pdfbox/upload\" title=\"nächstes PDF analysieren\">nächstes PDF analysieren</a>");
		resultBuffer.append(HtmlTemplate.getHtmlFoot());

		return resultBuffer.toString();
	}

	@Override
	public String getJson() {
		JSONObject resultJson = new JSONObject();

		resultJson.put("file", fileName);
		if (pdfInfo != null) {
			resultJson.put("pdfInfo", pdfInfo.getJSONObject());
		} else {
			resultJson.put("pdfInfo", new JSONObject());
		}
		return resultJson.toString(3);
	}

}
