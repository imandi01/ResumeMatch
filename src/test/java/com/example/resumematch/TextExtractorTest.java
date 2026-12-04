package com.example.resumematch;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextExtractorTest {

    private final TextExtractor extractor = new TextExtractor();

    static byte[] pdf(String text) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(72, 700);
                stream.showText(text);
                stream.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    static byte[] docx(String documentXml) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(documentXml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    @Test
    void readsPdf() throws Exception {
        assertThat(extractor.extract("resume.PDF", pdf("Java and Kubernetes"))).contains("Java and Kubernetes");
    }

    @Test
    void readsDocxParagraphsAndEntities() throws Exception {
        String xml = "<w:document><w:body>"
                + "<w:p><w:r><w:t>C++ &amp; Java</w:t></w:r></w:p>"
                + "<w:p><w:r><w:t>Git</w:t><w:tab/><w:t>Docker</w:t></w:r></w:p>"
                + "</w:body></w:document>";
        assertThat(extractor.extract("cv.docx", docx(xml))).isEqualTo("C++ & Java\nGit\tDocker");
    }

    @Test
    void readsTxt() throws Exception {
        assertThat(extractor.extract("a.txt", "Python".getBytes(StandardCharsets.UTF_8))).isEqualTo("Python");
    }

    @Test
    void rejectsUnsupportedAndBrokenFiles() {
        assertThatThrownBy(() -> extractor.extract("photo.png", new byte[]{1}))
                .hasMessageContaining("PDF, Word");
        assertThatThrownBy(() -> extractor.extract("old.doc", new byte[]{1}))
                .hasMessageContaining(".docx");
        assertThatThrownBy(() -> extractor.extract("bad.pdf", "not a pdf".getBytes()))
                .isInstanceOf(TextExtractor.UnreadableFileException.class);
        assertThatThrownBy(() -> extractor.extract("bad.docx", "not a zip".getBytes()))
                .isInstanceOf(TextExtractor.UnreadableFileException.class);
    }
}
