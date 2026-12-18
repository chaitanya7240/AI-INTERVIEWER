package prephire;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;

final class Reports {
    private static final String AVERAGE_KEY = "PrepHireAverageScore";
    private static final java.util.regex.Pattern PRINTED_AVERAGE = java.util.regex.Pattern.compile(
            "(?m)^\\s*\\d+ answers\\s*\\|\\s*Average rubric score\\s+(100|[1-9]?\\d)/100\\s*$");

    static Integer averageScore(PDDocument pdf) throws IOException {
        String saved = pdf.getDocumentInformation().getCustomMetadataValue(AVERAGE_KEY);
        if ("unscored".equals(saved)) return null;
        if (saved != null && saved.matches("100|[1-9]?\\d")) return Integer.valueOf(saved);
        var reader = new org.apache.pdfbox.text.PDFTextStripper();
        var match = PRINTED_AVERAGE.matcher(reader.getText(pdf));
        return match.find() ? Integer.valueOf(match.group(1)) : null;
    }

    static boolean score(JsonNode node, double max) {
        return node != null && node.isNumber() && Double.isFinite(node.doubleValue())
                && node.doubleValue() >= 0 && node.doubleValue() <= max;
    }

    static boolean valid(JsonNode data) {
        JsonNode scores = data.path("scores");
        JsonNode modules = scores.path("tech_breakdown");
        JsonNode code = data.get("coding_snippet");
        if (data.has("roleTip") && (!data.get("roleTip").isTextual()
                || data.get("roleTip").asText().length() > 160)) return false;
        if (data.has("tabPauses") && (!data.get("tabPauses").isIntegralNumber()
                || !score(data.get("tabPauses"), Integer.MAX_VALUE))) return false;
        if (code != null && (!code.isTextual() || code.textValue().length() > 10000)) return false;
        if (!score(scores.get("grammar"), 100) || !score(scores.get("wpm"), 10000)
                || !scores.has("body")
                || !(scores.get("body").isNull() || score(scores.get("body"), 100))
                || !modules.isObject() || modules.size() > 96) return false;
        for (var entry : modules.properties()) {
            if (entry.getKey().length() > 40 || !entry.getValue().isArray()) return false;
            for (var value : entry.getValue()) {
                if (!score(value, 100)) return false;
            }
        }
        if (data.has("review")) {
            var review = data.get("review");
            if (!review.isArray() || review.size() > 5000) return false;
            for (var item : review) {
                if (item.has("example") && (!item.get("example").isTextual()
                        || item.get("example").asText().length() > 1200)) return false;
                if (!score(item.get("score"), 100) || !item.path("question").isTextual()
                        || !item.path("feedback").isTextual() || item.get("question").asText().length() > 2000
                        || item.get("feedback").asText().length() > 2000) return false;
            }
        }
        return true;
    }

    private static final PDType1Font BODY = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final java.awt.Color INK = new java.awt.Color(27, 52, 50);
    private static final java.awt.Color GREEN = new java.awt.Color(19, 95, 84);

    private static class Layout implements AutoCloseable {
        final PDDocument document;
        PDPageContentStream pen;
        float y;

        Layout(PDDocument document) throws IOException {
            this.document = document;
            page();
        }

        void page() throws IOException {
            close();
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            pen = new PDPageContentStream(document, page);
            pen.setNonStrokingColor(GREEN);
            pen.addRect(0, 780, page.getMediaBox().getWidth(), 62);
            pen.fill();
            text("Prephire", 44, 803, BOLD, 20, java.awt.Color.WHITE);
            text("Interview practice", 450, 805, BODY, 11, java.awt.Color.WHITE);
            text("Prephire   /   Practice report", 44, 28, BODY, 9, INK);
            text("Page " + document.getNumberOfPages(), 503, 28, BODY, 9, INK);
            y = 744;
        }

        void text(String value, float x, float baseline, PDType1Font font, int size, java.awt.Color color) throws IOException {
            pen.beginText();
            pen.setFont(font, size);
            pen.setNonStrokingColor(color);
            pen.newLineAtOffset(x, baseline);
            pen.showText(value);
            pen.endText();
        }

        void room(float height) throws IOException {
            if (y - height < 48) page();
        }

        void heading(String title) throws IOException {
            room(65);
            y -= 12;
            text(title, 44, y, BOLD, 16, GREEN);
            y -= 25;
        }

        void paragraph(String raw, boolean bold) throws IOException {
            var font = bold ? BOLD : BODY;
            var line = new StringBuilder();
            float width = 0;
            for (int cp : raw.strip().replaceAll("\\s+", " ").codePoints().toArray()) {
                String ch = Character.toString(cp);
                float advance;
                try { advance = font.getStringWidth(ch) * .011f; }
                catch (IllegalArgumentException unsupported) { ch = "?"; advance = font.getStringWidth(ch) * .011f; }
                if (width + advance > 505) {
                    int space = line.lastIndexOf(" ");
                    int split = space > 0 ? space : line.length();
                    room(16);
                    text(line.substring(0, split), 44, y, font, 11, INK);
                    y -= 16;
                    line.delete(0, space > 0 ? split + 1 : split);
                    width = font.getStringWidth(line.toString()) * .011f;
                }
                line.append(ch);
                width += advance;
            }
            room(18);
            text(line.toString(), 44, y, font, 11, INK);
            y -= 18;
        }

        void bar(String name, double percent) throws IOException {
            room(44);
            paragraph(String.format(Locale.ROOT,"%s   ·   %.0f/100",name,percent), true);
            pen.setNonStrokingColor(new java.awt.Color(225, 235, 229));
            pen.addRect(44,y+4,505,5);
            pen.fill();
            pen.setNonStrokingColor(GREEN);
            pen.addRect(44,y+4,(float)(505*percent/100),5);
            pen.fill();
            y -= 12;
        }

        void studyLink(String area) throws IOException {
            room(20);
            var link = new PDAnnotationLink();
            link.setRectangle(new PDRectangle(44,y-3,185,15));
            var action = new PDActionURI();
            action.setURI("https://www.youtube.com/results?search_query=" +
                    java.net.URLEncoder.encode(area + " interview practice", java.nio.charset.StandardCharsets.UTF_8));
            link.setAction(action);
            document.getPage(document.getNumberOfPages()-1).getAnnotations().add(link);
            text("Open practice resources",44,y,BOLD,10,GREEN);
            y -= 21;
        }

        public void close() throws IOException {
            if (pen != null) { pen.close(); pen = null; }
        }
    }

    static byte[] create(Accounts.Profile user, JsonNode data) throws IOException {
        var scores = data.path("scores");
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            pdf.getDocumentInformation().setTitle("Prephire interview practice report");
            pdf.getDocumentInformation().setSubject(data.path("company").asText() + " / "
                    + data.path("role").asText() + " / " + data.path("level").asText("Practice"));
            try (var layout = new Layout(pdf)) {
                layout.heading("Interview practice report");
                layout.paragraph(user.name() + "   |   " + user.college() + "   |   " + user.regNo(),true);
                layout.paragraph(data.path("company").asText() + "   /   " + data.path("role").asText() +
                        "   /   " + data.path("level").asText("Practice"),false);
                layout.heading("Answer scores");
                int answers = 0;
                double total = 0;
                var averages = new LinkedHashMap<String, Double>();
                for (var entry : scores.path("tech_breakdown").properties()) {
                    if (entry.getValue().isEmpty()) continue;
                    double sum = 0;
                    for (var n : entry.getValue()) sum += n.asDouble();
                    averages.put(entry.getKey(),sum / entry.getValue().size());
                    total += sum;
                    answers += entry.getValue().size();
                }
                pdf.getDocumentInformation().setCustomMetadataValue("PrepHireTopics",
                        Questions.JSON.writeValueAsString(averages));
                String average = answers == 0 ? "unscored" : String.format(Locale.ROOT, "%.0f", total / answers);
                pdf.getDocumentInformation().setCustomMetadataValue(AVERAGE_KEY, average);
                if (answers == 0) layout.paragraph("No scored answers were recorded.",false);
                else {
                    layout.paragraph(String.format(Locale.ROOT,"%d answers   |   Average rubric score %s/100",answers,average),true);
                    layout.paragraph("Scores show which points the practice rubric detected in each answer.",false);
                    for (var entry : averages.entrySet()) layout.bar(entry.getKey(),entry.getValue());
                    if (!data.path("roleTip").asText().isBlank()) {
                        layout.paragraph("Role practice tip: " + data.get("roleTip").asText() + ".", false);
                    }
                }
                layout.heading("Session details");
                if (data.has("tabPauses")) {
                    layout.paragraph("Tab pauses: " + data.get("tabPauses").asInt(), false);
                }
                layout.paragraph("Answer length score: " + scores.get("grammar").asInt() + "%",false);
                layout.paragraph("Speaking pace: " + (scores.get("wpm").asDouble()==0 ? "No measured speech" : scores.get("wpm").asInt()+" words per minute"),false);
                layout.paragraph("Camera estimate: " + (scores.get("body").isNull() ? "Unavailable" :
                        scores.get("body").asInt()+"% of sampled face frames had two detected eyes"),false);
                var weakest = averages.entrySet().stream().min(Map.Entry.comparingByValue());
                if (weakest.isPresent() && weakest.get().getValue()<60) {
                    layout.heading("Practice next");
                    layout.paragraph("Revisit your " + weakest.get().getKey().toLowerCase(Locale.ROOT) +
                            " answers. Give a concrete example and explain how you checked the outcome.",false);
                    layout.studyLink(weakest.get().getKey());
                }
                if (!data.path("review").isEmpty()) {
                    layout.heading("Answer feedback");
                    layout.paragraph("These checks detect rubric points. They cannot verify factual accuracy.", false);
                    int number = 0;
                    for (var item : data.path("review")) {
                        layout.room(65);
                        layout.paragraph("Q" + (++number) + ". " + item.path("question").asText(), true);
                        layout.paragraph(item.path("feedback").asText(), false);
                        if (!item.path("example").asText().isBlank()) {
                            layout.paragraph("Sample: " + item.path("example").asText(), false);
                        }
                    }
                }
                if (!data.path("coding_snippet").asText().isBlank()) {
                    layout.heading("Code submission");
                    for (String line : data.get("coding_snippet").asText().split("\\R")) layout.paragraph(line,false);
                }
            }
            pdf.save(output);
            return output.toByteArray();
        }
    }
}
