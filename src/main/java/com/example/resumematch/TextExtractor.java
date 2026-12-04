package com.example.resumematch;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Pulls plain text out of an uploaded PDF, Word (.docx) or text file. */
@Component
public class TextExtractor {

    /** Stop reading a .docx's XML past this size, so a malicious zip can't fill memory. */
    private static final int MAX_DOCX_XML_BYTES = 20 * 1024 * 1024;

    private static final Pattern PARAGRAPH_END = Pattern.compile("</w:p>|<w:br\\s*/>|<w:cr\\s*/>");
    private static final Pattern TAB = Pattern.compile("<w:tab\\s*/>");
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern ENTITY = Pattern.compile("&(#x[0-9a-fA-F]+|#[0-9]+|amp|lt|gt|quot|apos);");

    /** A file we can't read; the message is safe to show to the user. */
    public static class UnreadableFileException extends Exception {
        public UnreadableFileException(String message) {
            super(message);
        }
    }

    public String extract(String filename, byte[] bytes) throws UnreadableFileException {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        try {
            if (name.endsWith(".pdf")) {
                return fromPdf(bytes);
            } else if (name.endsWith(".docx")) {
                return fromDocx(bytes);
            } else if (name.endsWith(".txt") || name.endsWith(".md")) {
                return new String(bytes, StandardCharsets.UTF_8);
            } else if (name.endsWith(".doc")) {
                throw new UnreadableFileException(
                        "Old .doc files aren't supported. Save it as .docx or PDF and try again.");
            }
        } catch (InvalidPasswordException e) {
            throw new UnreadableFileException("This PDF is password-protected.");
        } catch (IOException e) {
            throw new UnreadableFileException("Couldn't read this file. Is it a valid PDF or Word document?");
        }
        throw new UnreadableFileException("Please upload a PDF, Word (.docx) or text file.");
    }

    private static String fromPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }

    /** A .docx is a zip; the body text lives in word/document.xml. */
    private static String fromDocx(byte[] bytes) throws IOException, UnreadableFileException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.getName().equals("word/document.xml")) {
                    return docxXmlToText(readLimited(zip));
                }
            }
        }
        throw new UnreadableFileException("This doesn't look like a Word (.docx) document.");
    }

    private static String readLimited(InputStream in) throws IOException, UnreadableFileException {
        byte[] data = in.readNBytes(MAX_DOCX_XML_BYTES + 1);
        if (data.length > MAX_DOCX_XML_BYTES) {
            throw new UnreadableFileException("This document is too large.");
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    static String docxXmlToText(String xml) {
        String text = PARAGRAPH_END.matcher(xml).replaceAll("\n");
        text = TAB.matcher(text).replaceAll("\t");
        text = TAG.matcher(text).replaceAll("");
        return unescapeXml(text).strip();
    }

    private static String unescapeXml(String text) {
        Matcher m = ENTITY.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String e = m.group(1);
            String replacement = switch (e) {
                case "amp" -> "&";
                case "lt" -> "<";
                case "gt" -> ">";
                case "quot" -> "\"";
                case "apos" -> "'";
                default -> {
                    int code = e.startsWith("#x") ? Integer.parseInt(e.substring(2), 16)
                            : Integer.parseInt(e.substring(1));
                    yield Character.isValidCodePoint(code) ? Character.toString(code) : "";
                }
            };
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }
}
