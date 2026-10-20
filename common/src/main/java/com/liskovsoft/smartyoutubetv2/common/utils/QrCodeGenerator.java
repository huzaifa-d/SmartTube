package com.liskovsoft.smartyoutubetv2.common.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.Collections;

public final class QrCodeGenerator {
    private QrCodeGenerator() {
    }

    public static Bitmap create(String data, int size) throws WriterException {
        if (data == null || data.isEmpty() || size <= 0) {
            throw new IllegalArgumentException("QR data must not be empty and size must be positive");
        }

        BitMatrix matrix = new QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, size, size,
                Collections.singletonMap(EncodeHintType.CHARACTER_SET, "UTF-8"));
        int width = matrix.getWidth();
        int height = matrix.getHeight();
        int[] pixels = new int[width * height];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
    }
}
