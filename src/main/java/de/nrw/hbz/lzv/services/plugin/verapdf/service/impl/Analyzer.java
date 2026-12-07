/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.verapdf.service.impl;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import org.verapdf.core.EncryptedPdfException;
import org.verapdf.core.ModelParsingException;
import org.verapdf.core.ValidationException;
import org.verapdf.pdfa.Foundries;
import org.verapdf.pdfa.PDFAParser;
import org.verapdf.pdfa.PDFAValidator;
import org.verapdf.pdfa.VeraPDFFoundry;
import org.verapdf.pdfa.flavours.PDFAFlavour;
import org.verapdf.pdfa.flavours.PDFFlavours;
import org.verapdf.pdfa.results.TestAssertion;
import org.verapdf.pdfa.results.ValidationResult;
import org.verapdf.pdfa.validation.validators.ValidatorFactory;

import de.nrw.hbz.lzv.services.model.json.impl.PdfACompliance;
import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.model.pdf.model.Version;
import de.nrw.hbz.lzv.services.plugin.verapdf.provider.GFFoundryProvider;
import de.nrw.hbz.lzv.services.template.HtmlTemplate;

/**
 * 
 */
public class Analyzer extends de.nrw.hbz.lzv.services.impl.Analyzer {

	final static Logger log = LogManager.getLogger(Analyzer.class);

	private PDFAValidator validator = null;
	private StringBuffer resultBuffer = new StringBuffer();

	public Analyzer() {
		GFFoundryProvider.setFoundry();
	}

	@Override
	public void analyze(File file, String fileName) {

		this.fileName = fileName;

		pdfACompl = new PdfACompliance();
		pdfACompl.setIsPdfACompliant(false);
		VeraPDFFoundry vpf = Foundries.defaultInstance();

		try (PDFAParser pdfParser = vpf.createParser(file)) {

			pdfInfo = getPdfInfo(pdfParser);
			validateAllFlavours(pdfParser, vpf);

		} catch (IOException | ModelParsingException | EncryptedPdfException e) {
			StringBuffer eResult = new StringBuffer();
			eResult.append("<p class=\"error\">Something went wrong</p>");
			eResult.append("<p>" + e.getMessage() + "</p><p>");
			// return result = eResult.toString();
		}

	}

	private void validateAllFlavours(PDFAParser pdfParser, VeraPDFFoundry vpf) {
		List<PDFAFlavour> detectedFlavours = pdfParser.getFlavours();
		log.info("Detected flavours: {}", detectedFlavours);

		List<PDFAFlavour> pdfaFlavours = new ArrayList<>();

		pdfACompl = new PdfACompliance();
		pdfACompl.setIsPdfACompliant(false);

		for (PDFAFlavour flavour : detectedFlavours) {

			// Only PDF/A
			if (PDFFlavours.isFlavourFamily(flavour, PDFAFlavour.SpecificationFamily.PDF_A)) {
				pdfaFlavours.add(flavour);
			}
		}

		if (pdfaFlavours.isEmpty()) {
			pdfaFlavours.add(PDFAFlavour.PDFA_1_B);
		}
		log.info("pdfaFlavours: {}", pdfaFlavours);
		validator = vpf.createValidator(pdfaFlavours);

		List<ValidationResult> results;
		try {
			results = validator.validateAll(pdfParser);

			for (int i = 0; i < results.size(); i++) {

				ValidationResult result = results.get(i);
				PDFAFlavour flavour = pdfaFlavours.get(i);

				log.info("{} {}", flavour.getId(), result.isCompliant());

				if (result.isCompliant()) {
					pdfACompl.setIsPdfACompliant(true);
					pdfACompl.setCompliance(flavour.getId());
					break;
				} else {
					Map<String, Integer> errorCounts = new LinkedHashMap<>();
					for (TestAssertion assertion : result.getTestAssertions()) {
						// only failed test
						if (assertion.getStatus() == TestAssertion.Status.FAILED) {
							String description = assertion.getMessage();
							errorCounts.merge(description, 1, Integer::sum);
						}
					}

					for (Map.Entry<String, Integer> entry : errorCounts.entrySet()) {
						pdfACompl.addError(entry.getValue(), entry.getKey());
					}
				}
			}
		} catch (ValidationException e) {
			log.info("Something went wrong");
			e.printStackTrace();
		}
	}

	/**
	 * get the information stored in the PDF information part
	 *
	 * @return
	 */
	private PdfInfo getPdfInfo(PDFAParser pdfParser) {
		PdfInfoProvider infoProvider = new PdfInfoProvider(pdfParser);
		return infoProvider.getPdfInfo();
	}

	/**
	 * set the flavour aka PDF/A level you wish to analyze PDF against
	 *
	 * @param flavour
	 */
	public void setFlavour(String flavour) {
		validator = ValidatorFactory.createValidator(PDFAFlavour.fromString(flavour), true);
	}

	@Override
	public String getHtml() {

		resultBuffer.append(HtmlTemplate.getHtmlHead());

		resultBuffer.append("<h1>Ergebnis der Analyse und Validierung mit veraPDF</h1>\n");
		resultBuffer.append("<h2>zur Analyse ausgewählte Datei: " + fileName + "</h2>\n");

		if (pdfInfo == null || pdfInfo.getJSONObject().isEmpty()) {
			resultBuffer.append(
					"<div class=\"contentHeading\">ausgelesene PDF-Metadaten</div><ul>\n<li>Keine Informationen verfügbar oder extrahierbar</li>\n</ul>\n");
		} else {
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
		}

		resultBuffer.append(pdfACompl.toHtml());

		resultBuffer.append(
				"<p class='next-action'><i class=\"fa-solid fa-magnifying-glass\"></i><a href=\"/lzv-jsp/verapdf/upload\" title=\"nächstes PDF analysieren\">nächstes PDF analysieren</a>");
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
		resultJson.put("pdfACompliance", pdfACompl.getJSONObject());
		return resultJson.toString(3);
	}

}
