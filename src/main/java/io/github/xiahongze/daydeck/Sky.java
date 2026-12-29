package io.github.xiahongze.daydeck;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

final class Sky {
    static Bitmap frame(int code, boolean day, int phase) {
        Bitmap icon = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(icon);
        canvas.scale(4, 4);
        Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setStrokeWidth(1.6f);
        if (code < 3) {
            canvas.save();
            if (code > 0) {
                canvas.translate(-1, -1);
                canvas.scale(.8f, .8f);
            }
            brush.setColor(day ? 0xffffcf57 : 0xffe2edff);
            if (day) {
                canvas.drawCircle(12, 12, 5, brush);
                canvas.rotate(phase * 14, 12, 12);
                for (int i = 0; i < 8; i++) {
                    canvas.drawLine(12, 2, 12, 4 + phase * .6f, brush);
                    canvas.rotate(45, 12, 12);
                }
            } else {
                canvas.drawCircle(10, 13, 7, brush);
                brush.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
                canvas.drawCircle(14, 10, 6, brush);
                brush.setXfermode(null);
                canvas.drawCircle(18, 6, 1 + phase * .6f, brush);
            }
            canvas.restore();
            if (code == 0) return icon;
        }
        canvas.save();
        canvas.translate(code < 3 ? 4 : phase, code < 3 ? 6 : code == 3 ? 2 : 0);
        if (code < 3) canvas.scale(.8f, .8f);
        brush.setColor(0xffeff6ff);
        canvas.drawCircle(6, 12, 4, brush);
        canvas.drawCircle(11, 9, 5.5f, brush);
        canvas.drawCircle(17, 11.5f, 4.5f, brush);
        canvas.drawRect(6, 11, 17, 16, brush);
        canvas.restore();
        if (code >= 95) {
            brush.setColor(0xffffd34e);
            canvas.drawLine(13, 13, 10, 18, brush);
            canvas.drawLine(10, 18, 14, 18, brush);
            canvas.drawLine(14, 18, 11, 22, brush);
        } else if (code >= 50) {
            boolean snow = (code >= 71 && code <= 77) || code == 85 || code == 86;
            brush.setColor(snow ? 0xffffffff : 0xff78dfff);
            for (int x = 7; x <= 17; x += 5) {
                int y = 18 + ((x + phase) % 2) * 2;
                if (snow) canvas.drawCircle(x, y, 1.2f, brush);
                else canvas.drawLine(x, y, x - 1, y + 2, brush);
            }
        } else if (code >= 45) {
            canvas.drawLine(4 + phase, 19, 18 + phase, 19, brush);
            canvas.drawLine(7 - phase, 22, 20 - phase, 22, brush);
        }
        return icon;
    }
}
