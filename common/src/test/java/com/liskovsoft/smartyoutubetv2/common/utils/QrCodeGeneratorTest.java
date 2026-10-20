package com.liskovsoft.smartyoutubetv2.common.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.WriterException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {17, 28}, manifest = Config.NONE)
public class QrCodeGeneratorTest {
    @Test
    public void encodesExactActivationUrlLocally() throws Exception {
        String url = "https://www.youtube.com/activate?user_code=ABCD-EFGH&next=%2Ftv";
        Bitmap bitmap = QrCodeGenerator.create(url, 256);

        assertEquals(256, bitmap.getWidth());
        assertEquals(256, bitmap.getHeight());
        assertEquals(url, decode(bitmap));
        assertEquals(Color.WHITE, bitmap.getPixel(0, 0));

        int[] pixels = pixels(bitmap);
        boolean hasBlack = false;
        for (int pixel : pixels) {
            assertTrue(pixel == Color.BLACK || pixel == Color.WHITE);
            hasBlack |= pixel == Color.BLACK;
        }
        assertTrue(hasBlack);
    }

    @Test
    public void preservesUnicodeAndQueryCharacters() throws Exception {
        String url = "https://example.com/activate?code=A+B%2FC&label=\u00e9";
        assertEquals(url, decode(QrCodeGenerator.create(url, 256)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNullData() throws WriterException {
        QrCodeGenerator.create(null, 256);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsEmptyData() throws WriterException {
        QrCodeGenerator.create("", 256);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroSize() throws WriterException {
        QrCodeGenerator.create("https://www.youtube.com/activate", 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNegativeSize() throws WriterException {
        QrCodeGenerator.create("https://www.youtube.com/activate", -1);
    }

    @Test(expected = WriterException.class)
    public void reportsUnencodableData() throws WriterException {
        char[] characters = new char[10_000];
        Arrays.fill(characters, 'a');
        QrCodeGenerator.create(new String(characters), 256);
    }

    private static String decode(Bitmap bitmap) throws Exception {
        RGBLuminanceSource source = new RGBLuminanceSource(
                bitmap.getWidth(), bitmap.getHeight(), pixels(bitmap));
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
    }

    private static int[] pixels(Bitmap bitmap) {
        int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        return pixels;
    }
}
