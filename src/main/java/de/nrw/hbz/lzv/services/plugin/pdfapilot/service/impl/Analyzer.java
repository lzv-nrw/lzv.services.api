/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.pdfapilot.service.impl;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;

import de.nrw.hbz.lzv.services.model.json.impl.PdfACompliance;
import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.model.pdf.model.Compliance;
import de.nrw.hbz.lzv.services.model.pdf.model.Version;
import de.nrw.hbz.lzv.services.plugin.pdfapilot.model.pilot.ParameterLoader;
import de.nrw.hbz.lzv.services.template.HtmlTemplate;

/**
 * 
 */
public class Analyzer extends de.nrw.hbz.lzv.services.impl.Analyzer {

	private static Logger log = LogManager.getLogger(PdfACreator.class);
	public final static String PLUGIN_NAME = "pdfapilot";
	private StringBuffer debugSb = null;

	@Override
	public void analyze(File file, String fileName) {

		this.fileName = fileName;

		Map<String, Object> pdfMd = new HashMap<>();
		Map<String, String> versionMap = new HashMap<>();
		Map<String, String> complianceMap = new HashMap<>();

		PilotRunner pRunner = new PilotRunner();

		ArrayList<String> cmdList = new ArrayList<>();
		StringBuilder cmd = new StringBuilder();

		cmdList.add(ParameterLoader.getProgramPath());

		for (String flag : ParameterLoader.getAnalyzerFlags()) {
			cmd.append(" ").append(flag);
			cmdList.add(flag);
		}

		cmd.append(" ").append(file.getAbsolutePath());
		cmdList.add(file.getAbsolutePath());

		String executeString = cmd.toString();
		log.info("PdfARunner calls pdfaPilot with" + executeString);

		pRunner.executePdfATool(cmdList);

		String stout = pRunner.getStoutStr();
		String errStr = pRunner.getErrStr();
		String exitStateStr = pRunner.getExitStateStr();

		debugSb = new StringBuffer();
		debugSb.append("ExitState: " + exitStateStr + "<br>");
		debugSb.append("stout: " + stout + "<br>");
		debugSb.append("errStr: " + errStr + "<br>");

		// create standard pdfInfo from stout via PdfInfoProvider
		pdfInfo = getPdfInfo(stout);

		pdfACompl = new PdfACompliance();

		Stream<String> resultLines = stout.lines();
		Iterator<String> rlIt = resultLines.iterator();

		while (rlIt.hasNext()) {
			String line = rlIt.next();
			if (line.startsWith("Info")) {
				String[] split = line.split("\t", -1);
				String value = split.length > 2 ? split[2] : "";
				pdfMd.put(split[1], value);
				// debugSb.append(line + "<br>");
			}

		}

		String prefLabel = (String) pdfMd.get("Version");
		if (Version.labelExists(prefLabel)) {
			versionMap.put("prefLabel", prefLabel);
			versionMap.put("@id", Version.getVersionUrl(prefLabel));
			pdfMd.put("Version", versionMap);

		}

		// set PdfACompliance
		pdfACompl.setIsPdfACompliant(false);

		prefLabel = (String) pdfMd.get("PDFA");

		if (prefLabel != null && prefLabel.length() >= 8) {

			String stripPrefLabel = prefLabel.substring(6, 8);

			if (Compliance.labelExists(stripPrefLabel)) {
				complianceMap.put("prefLabel", stripPrefLabel);
				complianceMap.put("@id", Compliance.getComplianceUrl(stripPrefLabel));
				pdfACompl.setIsPdfACompliant(true);
				pdfACompl.setCompliance(stripPrefLabel);
			}
		}

		// pdfMd.put("file", fileName);
		// pdfMd.put("PDF/A compliance", complianceMap);

		// return pdfMd.toString();
	}

	/**
	 * get the information stored in the PDF information part
	 * 
	 * @return
	 */
	private PdfInfo getPdfInfo(String stout) {
		PdfInfoProvider infoProvider = new PdfInfoProvider(stout);
		return infoProvider.getPdfInfo();
	}

	@Override
	public String getHtml() {
		resultBuffer.append(HtmlTemplate.getHtmlHead());

		resultBuffer.append("<h1>Ergebnis der Analyse und Validierung mit pdfaPilot</h1>\n");
		resultBuffer.append("<h2>zur Analyse ausgewählte Datei: " + fileName + "</h2>\n");

		if (!pdfInfo.getJSONObject().isEmpty()) {
			resultBuffer.append(pdfInfo.toHtml());

			if (!pdfACompl.getJSONObject().getBoolean("pdfACompliance")) {
				String version = pdfInfo.getJSONObject().optString("version", null);

				if (version != null && !version.isEmpty()) {
					String versionFormat = Version.getVersionFormat(version);
					String formatUrl = Version.getVersionUrl(version);

					resultBuffer.append("<ul>\n<li style='margin-top:15px;'>").append("PDF-Version: ").append(version)
							.append(", PRONOM-ID ").append("<a target='_blank' rel='noopener noreferrer' href='").append(formatUrl)
							.append("'>").append(versionFormat).append("</a></li>\n</ul>\n");

				}
			}

		} else {
			resultBuffer.append(
					"<div class=\"contentHeading\">ausgelesene PDF-Metadaten</div><ul>\n<li>Keine Informationen verfügbar oder extrahierbar</li>\n</ul>\n");
		}

		resultBuffer.append(pdfACompl.toHtml());

		// resultBuffer.append("<p>" + debugSb.toString() + "</p>");

		resultBuffer.append(
				"<p class='next-action'><i class=\"fa-solid fa-magnifying-glass\"></i><a href=\"/lzv-jsp/pdfapilot/upload\" title=\"nächstes PDF analysieren\">nächstes PDF analysieren</a>");
		resultBuffer.append(HtmlTemplate.getHtmlFoot());

		return resultBuffer.toString();
	}

	@Override
	public String getJson() {
		JSONObject resultJson = new JSONObject();

		resultJson.put("file", fileName);
		resultJson.put("pdfInfo", pdfInfo.getJSONObject());
		resultJson.put("pdfACompliance", pdfACompl.getJSONObject());
		return resultJson.toString(3);
	}

}
