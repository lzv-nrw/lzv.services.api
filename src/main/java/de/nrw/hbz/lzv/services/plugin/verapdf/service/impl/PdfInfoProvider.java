/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.verapdf.service.impl;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Objects;

import org.verapdf.core.ModelParsingException;
import org.verapdf.gf.model.impl.cos.GFCosDocument;
import org.verapdf.metadata.fixer.entity.InfoDictionary;
import org.verapdf.pdfa.PDFAParser;

import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.util.TimePrefix;

/**
 * 
 */
public class PdfInfoProvider {

	private InfoDictionary infoDict = null;
	private PdfInfo pdfInfo = null;
	private String pdfVersion = null;

	public PdfInfoProvider(PDFAParser pdfParser) {
		this.infoDict = pdfParser.getPDFDocument().getInfoDictionary();
		try {
			GFCosDocument root = (GFCosDocument) pdfParser.getRoot();
			this.pdfVersion = String.format("%.1f", root.getheaderVersion()).replace(',', '.');
		} catch (ModelParsingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		setPdfInfo();
	}

	public void setPdfInfo() {
		pdfInfo = new PdfInfo();
		if (infoDict != null) {
			pdfInfo.setPdfTitle(Objects.toString(infoDict.getTitle(), ""));

			pdfInfo.setPdfAuthor(Objects.toString(infoDict.getAuthor(), ""));
			
			pdfInfo.setPdfSubject(Objects.toString(infoDict.getSubject(), ""));
			
			pdfInfo.setPdfKeywords(Objects.toString(infoDict.getKeywords(), ""));
			

			pdfInfo.setPdfCreator(Objects.toString(infoDict.getCreator(), ""));

			pdfInfo.setPdfProducer(Objects.toString(infoDict.getProducer(), ""));

			if (infoDict.getCreationDate() != null) {
				String dateString = infoDict.getCreationDate();
				dateString = dateString.replaceFirst("([+-]\\d{2})'(\\d{2})'", "$1:$2");
				DateTimeFormatter formatter = DateTimeFormatter.ofPattern("'D:'yyyyMMddHHmmssXXX");
				OffsetDateTime odt = OffsetDateTime.parse(dateString, formatter);
				Calendar calendar = GregorianCalendar.from(odt.toZonedDateTime());

				pdfInfo.setPdfCreationDate(TimePrefix.setFormat(calendar));
			} else {
				pdfInfo.setPdfCreationDate("");
			}
			if (infoDict.getModificationDate() != null) {
				String dateString = infoDict.getModificationDate();

				dateString = dateString.replaceFirst("([+-]\\d{2})'(\\d{2})'", "$1:$2");
				DateTimeFormatter formatter = DateTimeFormatter.ofPattern("'D:'yyyyMMddHHmmssXXX");
				OffsetDateTime odt = OffsetDateTime.parse(dateString, formatter);
				Calendar calendar = GregorianCalendar.from(odt.toZonedDateTime());

				pdfInfo.setPdfModificationDate(TimePrefix.setFormat(calendar));
			} else {
				pdfInfo.setPdfModificationDate("");
			}
			
			pdfInfo.setPdfVersion(Objects.toString(pdfVersion, ""));

		}

	}

	/**
	 * Get a plug-in independent object representing PDF Information
	 * 
	 * @return PdfInfo
	 */
	public PdfInfo getPdfInfo() {
		return pdfInfo;
	}
}
