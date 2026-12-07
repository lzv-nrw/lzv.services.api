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

	private static Logger log = LogManager.getLogger(Analyzer.class);
	public final static String PLUGIN_NAME = "pdfapilot";
	private StringBuffer debugSb = null;

	@Override
	public void analyze(File file, String fileName) {

		this.fileName = fileName;

		Map<String, Object> pdfMd = new HashMap<>();
		Map<String, String> versionMap = new HashMap<>();

		PilotRunner pRunner = new PilotRunner();

		// analyze PDF metadata
		ArrayList<String> analyzeCmdList = new ArrayList<>();
		StringBuilder analyzeCmd = new StringBuilder();

		analyzeCmdList.add(ParameterLoader.getProgramPath());

		for (String flag : ParameterLoader.getAnalyzerFlags()) {
			analyzeCmd.append(" ").append(flag);
			analyzeCmdList.add(flag);
		}

		analyzeCmd.append(" ").append(file.getAbsolutePath());
		analyzeCmdList.add(file.getAbsolutePath());

		String executeString = analyzeCmd.toString();
		log.info("PdfARunner calls pdfaPilot with" + executeString);

		pRunner.executePdfATool(analyzeCmdList);

		String analyzeStout = pRunner.getStoutStr();
		String analyzeErrStr = pRunner.getErrStr();
		String analyzeExitStateStr = pRunner.getExitStateStr();

		debugSb = new StringBuffer();
		debugSb.append("ExitState: " + analyzeExitStateStr + "<br>");
		debugSb.append("stout: " + analyzeStout + "<br>");
		debugSb.append("errStr: " + analyzeErrStr + "<br>");

		// create standard pdfInfo from stout via PdfInfoProvider
		pdfInfo = getPdfInfo(analyzeStout);

		Stream<String> resultLines = analyzeStout.lines();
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

		// Find out the PDF/A level from analyzeStout
		String level = determinePdfALevel(analyzeStout);
		log.info("Determined PDF/A Level: " + level);

		// PDF/A validation
		pdfACompl = validatePdfA(file, level);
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

	/**
	 * get the PDF/A-Level stored in the PDF information part
	 * 
	 * @return
	 */
	private String determinePdfALevel(String stout) {

		if (stout != null) {
			for (String line : stout.lines().toList()) {
				if (line.startsWith("Info")) {
					String[] split = line.split("\t", -1);
					if (split.length > 2 && "PDFA".equals(split[1])) {
						String value = split[2];
						if (value != null && value.length() >= 8) {
							String level = value.substring(6, 8);
							if (Compliance.labelExists(level)) {
								return level;
							}
						}
					}
				}
			}
		}

		return null;
	}

	/**
	 * Validates the PDF/A compliance of a PDF file.
	 *
	 * @param file            PDF file to validate
	 * @param levelToValidate detected PDF/A level, or null if unknown
	 * @return PDF/A compliance result
	 */
	private PdfACompliance validatePdfA(File file, String levelToValidate) {

		if (levelToValidate == null) {
			levelToValidate = ParameterLoader.getDefaultLevel();
		}

		PdfACompliance pdfACompl = new PdfACompliance();
		pdfACompl.setIsPdfACompliant(false);

		ArrayList<String> validateCmdList = new ArrayList<>();
		StringBuilder validateCmd = new StringBuilder();

		validateCmdList.add(ParameterLoader.getProgramPath());
		validateCmd.append(ParameterLoader.getProgramPath());

		for (String flag : ParameterLoader.getValidatorFlags()) {

			if (flag.contains("level")) {
				validateCmd.append(" ").append(flag).append(levelToValidate);
				validateCmdList.add(flag + levelToValidate);
			} else {
				validateCmd.append(" ").append(flag);
				validateCmdList.add(flag);
			}
		}

		validateCmd.append(" ").append(file.getAbsolutePath());
		validateCmdList.add(file.getAbsolutePath());

		String executeString = validateCmd.toString();
		log.info("PdfARunner calls pdfaPilot with" + executeString);

		PilotRunner pRunner = new PilotRunner();
		pRunner.executePdfATool(validateCmdList);

		String validateStout = pRunner.getStoutStr();

		boolean isCompliant = isPdfACompliant(validateStout);

		if (isCompliant) {

			pdfACompl.setIsPdfACompliant(true);
			pdfACompl.setCompliance(levelToValidate);

			log.info("PDF/A validation successful for level: " + levelToValidate);

		} else {
			log.info("PDF/A validation failed for level: " + levelToValidate);
			extractPdfAErrors(validateStout, pdfACompl);
		}

		return pdfACompl;

	}

	/**
	 * Checks for PDF/A compliance based on the “Summary Errors” output.
	 *
	 * @param validateStout output of the PDF/A validation
	 * @return true, if there are no validation errors
	 */
	private boolean isPdfACompliant(String validateStout) {

		if (validateStout == null) {
			return false;
		}

		Stream<String> resultLines = validateStout.lines();
		Iterator<String> rlIt = resultLines.iterator();

		while (rlIt.hasNext()) {

			String line = rlIt.next();
			if (line.startsWith("Summary")) {
				String[] split = line.trim().split("\\s+", 3);
				if (split.length == 3 && "Errors".equals(split[1])) {
					try {
						return Integer.parseInt(split[2].trim()) == 0;
					} catch (NumberFormatException e) {
						log.error("Invalid Summary Errors Output: " + line, e);
						return false;
					}
				}
			}
		}

		return false;
	}

	/**
	 * Extracts PDF/A validation errors from the output and adds them to the
	 * provided PdfACompliance object
	 *
	 * @param validateStdout output of the PDF/A validation
	 * @param pdfACompl      the PdfACompliance object to which the extracted errors
	 *                       are added
	 */
	private void extractPdfAErrors(String validateStdout, PdfACompliance pdfACompl) {

		if (validateStdout == null) {
			return;
		}
		for (String line : validateStdout.lines().toList()) {
			if (line.startsWith("Errors")) {
				String[] split = line.trim().split("\\s+", 3);

				if (split.length == 3) {
					try {
						int count = Integer.parseInt(split[1]);
						String description = split[2].trim();
						pdfACompl.addError(count, description);
					} catch (NumberFormatException e) {
						log.error("Invalid PDF/A error output: " + line, e);
					}
				}
			}
		}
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
