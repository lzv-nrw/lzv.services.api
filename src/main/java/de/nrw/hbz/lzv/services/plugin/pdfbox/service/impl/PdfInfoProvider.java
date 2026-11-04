/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.pdfbox.service.impl;

import java.util.Objects;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;

import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.util.TimePrefix;

/**
 * 
 */
public class PdfInfoProvider {

	private PDDocumentInformation pdDocInfo = null;
	private PdfInfo pdfInfo = null;
	private String pdfVersion = null;

	public PdfInfoProvider(PDDocument pdDocument) {
		this.pdDocInfo = pdDocument.getDocumentInformation();
		this.pdfVersion = Float.toString(pdDocument.getVersion());
		setPdfInfo();
	}

	public void setPdfInfo() {

		pdfInfo = new PdfInfo();
		pdfInfo.setPdfTitle(Objects.toString(pdDocInfo.getTitle(), ""));
		pdfInfo.setPdfAuthor(Objects.toString(pdDocInfo.getAuthor(), ""));
		pdfInfo.setPdfSubject(Objects.toString(pdDocInfo.getSubject(), ""));
		pdfInfo.setPdfKeywords(Objects.toString(pdDocInfo.getKeywords(), ""));
		pdfInfo.setPdfCreator(Objects.toString(pdDocInfo.getCreator(), ""));
		pdfInfo.setPdfProducer(Objects.toString(pdDocInfo.getProducer(), ""));
		if (pdDocInfo.getCreationDate() != null) {
			pdfInfo.setPdfCreationDate(TimePrefix.setFormat(pdDocInfo.getCreationDate()));
		} else {
			pdfInfo.setPdfCreationDate("");
		}
		if (pdDocInfo.getModificationDate() != null) {
			pdfInfo.setPdfModificationDate(TimePrefix.setFormat(pdDocInfo.getModificationDate()));
		} else {
			pdfInfo.setPdfModificationDate("");
		}
		pdfInfo.setPdfVersion(Objects.toString(pdfVersion, ""));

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
