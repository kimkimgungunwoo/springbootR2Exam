package com.example.r2exam.Util;

import net.coobird.thumbnailator.Thumbnails;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ImageCompressUtil {

    // Issue 7: useExifOrientation(true) — 모바일 EXIF 회전 보정
    // Issue 8: size + outputQuality — 메모리/용량 절감
    public static byte[] compressToJpeg(InputStream input,
                                        int maxW,
                                        int maxH,
                                        float quality) throws IOException {

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Thumbnails.of(input)
                    .size(maxW, maxH)
                    .useExifOrientation(true)
                    .outputFormat("jpg")
                    .outputQuality(quality)
                    .toOutputStream(out);

            return out.toByteArray();
        }
    }
}
