package com.example.r2exam.Service;

import jakarta.xml.bind.JAXBElement;
import org.docx4j.dml.CTBlip;
import org.docx4j.dml.CTBlipFillProperties;
import org.docx4j.dml.picture.Pic;
import org.docx4j.dml.wordprocessingDrawing.Inline;
import org.docx4j.jaxb.Context;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.openpackaging.parts.WordprocessingML.BinaryPartAbstractImage;
import org.docx4j.openpackaging.parts.WordprocessingML.MainDocumentPart;
import org.docx4j.wml.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DocxGeneratorService {

    private static final String TEMPLATE_PATH = "/templates/template.docx";

    public byte[] generate(String title, String content, String name, byte[] imageBytes) throws Exception {
        InputStream is = getClass().getResourceAsStream(TEMPLATE_PATH);
        if (is == null) throw new IllegalStateException("Template not found: " + TEMPLATE_PATH);

        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(is);
        MainDocumentPart mainPart = pkg.getMainDocumentPart();

        replacePlaceholders(mainPart.getContent(), Map.of(
                "{title}", title,
                "{content}", content,
                "{name}", name
        ));

        if (imageBytes != null && imageBytes.length > 0) {
            replaceFirstImage(pkg, imageBytes);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        pkg.save(out);
        return out.toByteArray();
    }

    private void replacePlaceholders(List<Object> content, Map<String, String> placeholders) {
        for (Object o : content) {
            Object u = unwrap(o);
            if (u instanceof P p) {
                replaceParagraphPlaceholders(p, placeholders);
            } else if (u instanceof Tbl tbl) {
                for (Object rowObj : tbl.getContent()) {
                    Object rowU = unwrap(rowObj);
                    if (rowU instanceof Tr tr) {
                        for (Object cellObj : tr.getContent()) {
                            Object cellU = unwrap(cellObj);
                            if (cellU instanceof Tc tc) {
                                replacePlaceholders(tc.getContent(), placeholders);
                            }
                        }
                    }
                }
            }
        }
    }

    private void replaceParagraphPlaceholders(P para, Map<String, String> placeholders) {
        List<R> runs = new ArrayList<>();
        for (Object o : para.getContent()) {
            Object u = unwrap(o);
            if (u instanceof R r) runs.add(r);
        }

        StringBuilder sb = new StringBuilder();
        for (R r : runs) {
            for (Object c : r.getContent()) {
                Object cu = unwrap(c);
                if (cu instanceof Text t) sb.append(t.getValue());
            }
        }

        String merged = sb.toString();
        boolean changed = false;
        for (var entry : placeholders.entrySet()) {
            if (merged.contains(entry.getKey())) {
                merged = merged.replace(entry.getKey(), entry.getValue());
                changed = true;
            }
        }

        if (!changed) return;

        ObjectFactory factory = Context.getWmlObjectFactory();
        R newRun = factory.createR();

        if (!runs.isEmpty() && runs.get(0).getRPr() != null) {
            newRun.setRPr(runs.get(0).getRPr());
        }

        Text text = factory.createText();
        text.setValue(merged);
        text.setSpace("preserve");
        newRun.getContent().add(text);

        para.getContent().removeIf(o -> unwrap(o) instanceof R);
        para.getContent().add(newRun);
    }

    private void replaceFirstImage(WordprocessingMLPackage pkg, byte[] imageBytes) throws Exception {
        MainDocumentPart mainPart = pkg.getMainDocumentPart();

        List<Drawing> drawings = new ArrayList<>();
        findDrawings(mainPart.getContent(), drawings);

        Inline inline = null;

        outer:
        for (Drawing d : drawings) {
            for (Object item : d.getAnchorOrInline()) {
                if (item instanceof Inline i) {
                    inline = i;
                    break outer;
                }
            }
        }

        if (inline == null) return;

        String relId = extractRelId(inline);
        if (relId == null) return;

        var part = mainPart.getRelationshipsPart().getPart(relId);
        if (part instanceof BinaryPartAbstractImage imagePart) {
            imagePart.setBinaryData(ByteBuffer.wrap(imageBytes));
        }
    }

    private void findDrawings(List<Object> content, List<Drawing> result) {
        for (Object o : content) {
            Object u = unwrap(o);
            if (u instanceof Drawing d) {
                result.add(d);
            } else if (u instanceof P p) {
                findDrawings(p.getContent(), result);
            } else if (u instanceof R r) {
                findDrawings(r.getContent(), result);
            } else if (u instanceof Tbl tbl) {
                for (Object rowObj : tbl.getContent()) {
                    Object rowU = unwrap(rowObj);
                    if (rowU instanceof Tr tr) {
                        for (Object cellObj : tr.getContent()) {
                            Object cellU = unwrap(cellObj);
                            if (cellU instanceof Tc tc) findDrawings(tc.getContent(), result);
                        }
                    }
                }
            }
        }
    }

    private String extractRelId(Inline inline) {
        if (inline.getGraphic() == null) return null;
        if (inline.getGraphic().getGraphicData() == null) return null;

        for (Object o : inline.getGraphic().getGraphicData().getAny()) {
            Object u = unwrap(o);
            if (u instanceof Pic pic) {
                CTBlipFillProperties blipFill = pic.getBlipFill();
                if (blipFill == null) continue;
                CTBlip blip = blipFill.getBlip();
                if (blip == null) continue;
                return blip.getEmbed();
            }
        }
        return null;
    }

    private static Object unwrap(Object o) {
        if (o instanceof JAXBElement<?> el) return el.getValue();
        return o;
    }
}
