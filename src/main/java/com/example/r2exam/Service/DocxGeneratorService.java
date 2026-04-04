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

    // Issue 9: classpath 리소스 경로로 로드
    private static final String TEMPLATE_PATH = "/templates/template.docx";

    public byte[] generate(String title, String content, String name, byte[] imageBytes) throws Exception {
        // Issue 9: getResourceAsStream + null 체크
        InputStream is = getClass().getResourceAsStream(TEMPLATE_PATH);
        if (is == null) throw new IllegalStateException("Template not found: " + TEMPLATE_PATH);

        WordprocessingMLPackage pkg = WordprocessingMLPackage.load(is);
        MainDocumentPart mainPart = pkg.getMainDocumentPart();

        Map<String, String> placeholders = Map.of(
                "{title}", title,
                "{content}", content,
                "{name}", name
        );

        replacePlaceholders(mainPart.getContent(), placeholders);

        if (imageBytes != null && imageBytes.length > 0) {
            replaceFirstImage(pkg, imageBytes);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        pkg.save(out);
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ text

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
        // Issue 1: 런(Run)별 검색 대신 문단 내 전체 텍스트를 합쳐서 검색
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

        // Issue 2: 첫 번째 Run의 RPr(서식)을 새 Run에 복사
        if (!runs.isEmpty() && runs.get(0).getRPr() != null) {
            newRun.setRPr(runs.get(0).getRPr());
        }

        Text text = factory.createText();
        text.setValue(merged);
        // Issue 3: 앞뒤 공백 보존
        text.setSpace("preserve");
        newRun.getContent().add(text);

        // 기존 Run 제거 후 새 Run 삽입 (PPr 등 비-Run 요소는 유지)
        para.getContent().removeIf(o -> unwrap(o) instanceof R);
        para.getContent().add(newRun);
    }

    // ------------------------------------------------------------------ image

    private void replaceFirstImage(WordprocessingMLPackage pkg, byte[] imageBytes) throws Exception {
        MainDocumentPart mainPart = pkg.getMainDocumentPart();

        List<Drawing> drawings = new ArrayList<>();
        findDrawings(mainPart.getContent(), drawings);

        Inline inline = null;

        // Issue 10: 첫 번째 Inline을 찾으면 즉시 루프 탈출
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

        // Issue 6: 각 단계를 null 체크하며 relId 추출
        String relId = extractRelId(inline);
        if (relId == null) return;

        // Issue 5: 새 관계를 추가하지 않고 기존 이미지 파트의 바이너리 데이터를 직접 덮어씀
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
                            if (cellU instanceof Tc tc) {
                                findDrawings(tc.getContent(), result);
                            }
                        }
                    }
                }
            }
        }
    }

    // Issue 6: null 체크를 단계별로 수행하며 relId 추출
    private String extractRelId(Inline inline) {
        if (inline.getGraphic() == null) return null;
        if (inline.getGraphic().getGraphicData() == null) return null;

        for (Object o : inline.getGraphic().getGraphicData().getAny()) {
            // Issue 4: JAXBElement 래퍼 해제 후 캐스팅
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

    // Issue 4: JAXBElement 래퍼 해제
    private static Object unwrap(Object o) {
        if (o instanceof JAXBElement<?> el) return el.getValue();
        return o;
    }
}
