/**
 * 
 */
package de.nrw.hbz.lzv.services.plugin.pdfapilot.service.impl;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.stream.Stream;

import de.nrw.hbz.lzv.services.model.json.impl.PdfInfo;
import de.nrw.hbz.lzv.services.util.TimePrefix;

/**
 * 
 */
public class PdfInfoProvider {

	private String stout = null;
	private PdfInfo pdfInfo = null;

	public PdfInfoProvider(String stout) {
		this.stout = stout;
		setPdfInfo();
	}

	public void setPdfInfo() {

		pdfInfo = new PdfInfo();

		LinkedHashMap<String, String> extractedInfo = new LinkedHashMap<>();
		Stream<String> resultLines = stout.lines();
		Iterator<String> rlIt = resultLines.iterator();

		while (rlIt.hasNext()) {
			String line = rlIt.next();
			if (line.startsWith("Info")) {
				String[] split = line.split("\t", -1);
				if (split.length < 2) {
					continue;
				}
				String key = split[1].toLowerCase();
				String value = split.length > 2 ? split[2] : "";
				if (!value.equals("<no entry>") && !value.isEmpty()) {
					extractedInfo.put(key, value);
				}
			}
		}

		String[] order = { "title", "author", "subject", "keywords", "creator",
				"producer", "created", "modified", "pagenumber", "pagesize", "filesize", "version" };

		for (String key : order) {

			String value = Objects.toString(extractedInfo.get(key), "");

			if (key.equals("created") || key.equals("modified")) {
				if (!value.isEmpty()) {
					String dateString = value;
					dateString = dateString.replaceFirst("([+-]\\d{2})'(\\d{2})'", "$1:$2");
					DateTimeFormatter formatter = DateTimeFormatter.ofPattern("'D:'yyyyMMddHHmmssXXX");
					OffsetDateTime odt = OffsetDateTime.parse(dateString, formatter);
					Calendar calendar = GregorianCalendar.from(odt.toZonedDateTime());
					value = TimePrefix.setFormat(calendar);
				}
			} else if (key.equals("filesize") && !value.isEmpty()) {
				value += " Bytes";
			}
			pdfInfo.setInfoElement(key, value);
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
