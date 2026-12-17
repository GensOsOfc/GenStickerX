package com.gndev.stickerx;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Íconos de trazo en una cuadrícula de 24 y el logo de la app, dibujados con Path (sin archivos de imagen). */
final class Svg {
    // ---------- Íconos (cuadrícula 24 × 24) ----------
    static final String BACK = "M19 12H5M11 6l-6 6 6 6";
    static final String SETTINGS = "M4 7h10M18 7h2M4 17h4M12 17h8M14 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0M8 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0";
    static final String UNDO = "M9 14L4 9l5-5M4 9h10.5a5.5 5.5 0 0 1 0 11H11";
    static final String PLUS = "M12 5v14M5 12h14";
    static final String PLAY = "M7 5v14l12-7z";
    static final String STOP = "M7 7h10v10H7z";
    static final String SEND = "M22 2L11 13M22 2l-7 20-4-9-9-4z";
    static final String CHECK = "M5 12l5 5 9-10";
    static final String CHEVRON = "M9 6l6 6-6 6";
    static final String EXTERNAL = "M14 4h6v6M20 4l-9 9M18 14v6H4V6h6";
    static final String ROTATE = "M20 11a8 8 0 1 0-2.3 5.7M20 5v6h-6";
    static final String MIRROR = "M12 3v18M8 7L3 17h5zM16 7l5 10h-5z";
    static final String COPY = "M9 9h11v11H9zM5 15V5a1 1 0 0 1 1-1h10";
    static final String SEARCH = "M4 11a7 7 0 1 0 14 0a7 7 0 1 0-14 0M20 20l-3.5-3.5";
    static final String TRASH = "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3";
    static final String WARN = "M12 3l9 16H3zM12 10v4M12 17h.01";
    static final String ALERT = "M12 7v6M12 17h.01M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0";
    static final String LINK = "M10 14a5 5 0 0 0 7 0l3-3a5 5 0 0 0-7-7l-1 1M14 10a5 5 0 0 0-7 0l-3 3a5 5 0 0 0 7 7l1-1";
    static final String SOUND = "M11 5L6 9H3v6h3l5 4zM15.5 8.5a5 5 0 0 1 0 7";
    static final String PERSON = "M8 8a4 4 0 1 0 8 0a4 4 0 1 0-8 0M4 21a8 8 0 0 1 16 0";
    static final String MORE = "M12 5h.01M12 12h.01M12 19h.01";
    static final String MIC = "M9 6a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v3";
    static final String MUSIC = "M9 18V5l11-2v13M3 18a3 3 0 1 0 6 0a3 3 0 1 0-6 0M14 16a3 3 0 1 0 6 0a3 3 0 1 0-6 0";
    static final String VIDEO = "M3 6h13v12H3zM16 10l5-3v10l-5-3";
    static final String MUTE = "M11 5L6 9H3v6h3l5 4zM22 9l-6 6M16 9l6 6";
    static final String BOOKMARK = "M6 3h12v18l-6-4-6 4z";
    static final String SQUARE = "M4 4h16v16H4zM9 9h6v6H9z";
    static final String DOWNLOAD = "M12 4v11M7 10l5 5 5-5M5 20h14";
    static final String WAVE = "M5 10v4M9 7v10M13 9v6M17 6v12M21 11v2";
    // Herramientas del editor
    static final String T_AJUSTE = "M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4";
    static final String T_TEXTO = "M5 6V4h14v2M12 4v16M9 20h6";
    static final String T_FONDO = "M4 4h16v16H4zM4 12h16M12 4v16";
    static final String T_VELOCIDAD = "M12 13l4-4M4 17a8 8 0 1 1 16 0";
    static final String T_AUDIO = WAVE;
    static final String T_ARCHIVO = "M4 6h6l2 2h8v10H4z";
    // Redes
    static final String S_WHATSAPP = "M4 10v4h3l6 4V6L7 10zM16 9a4 4 0 0 1 0 6M19 6a8 8 0 0 1 0 12";
    static final String S_YOUTUBE = "M3 7a3 3 0 0 1 3-3h12a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3zM10 9v6l5-3z";
    static final String S_TIKTOK = MUSIC;
    static final String S_TELEGRAM = "M22 3L2 11l7 3 2 7 4-5 5 4z";
    static final String S_GITHUB = "M8 7l-5 5 5 5M16 7l5 5-5 5M14 4l-4 16";

    // ---------- Logo (cuadrícula 108 × 108) ----------
    static final String STICKER_OUT = "M42 22H66a20 20 0 0 1 20 20V62L62 86H42a20 20 0 0 1-20-20V42a20 20 0 0 1 20-20Z";
    static final String STICKER_IN = "M42 27H66a15 15 0 0 1 15 15V60L60 81H42a15 15 0 0 1-15-15V42a15 15 0 0 1 15-15Z";
    static final String STICKER_X = "M43 43L61 61M61 43L43 61";
    static final String STICKER_FOLD = "M86 62L62 86L67 67Z";

    /** Ícono de trazo que se adapta al tamaño de la vista. */
    static final class Icon extends Drawable {
        final Path path;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float unit;
        final Matrix m = new Matrix();
        final Path scaled = new Path();
        Icon(String d, int color, boolean fill, float strokeUnits) {
            path = parse(d);
            unit = strokeUnits;
            paint.setColor(color);
            paint.setStyle(fill ? Paint.Style.FILL : Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height()) / 24f;
            m.setScale(s, s);
            m.postTranslate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f);
            path.transform(m, scaled);
            paint.setStrokeWidth(unit * s);
            c.drawPath(scaled, paint);
        }
        void setColor(int color) { paint.setColor(color); invalidateSelf(); }
        @Override public void setAlpha(int a) { paint.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Logo de GenStickerX: sticker recortado e inclinado con la X. */
    static final class Logo extends Drawable {
        final boolean circle;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path out = parse(STICKER_OUT), in = parse(STICKER_IN), x = parse(STICKER_X), fold = parse(STICKER_FOLD);
        Logo(boolean circle) { this.circle = circle; }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height()) / 108f;
            c.save();
            c.translate(b.left + (b.width() - 108 * s) / 2f, b.top + (b.height() - 108 * s) / 2f);
            c.scale(s, s);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff1F3A2B);
            if (circle) c.drawCircle(54, 54, 54, p);
            else c.drawRoundRect(0, 0, 108, 108, 30, 30, p);
            c.rotate(-8, 54, 54);
            c.save();
            c.translate(2, 4);
            p.setColor(0x59000000);
            c.drawPath(out, p);
            c.restore();
            p.setColor(0xffFFFFFF);
            c.drawPath(out, p);
            p.setColor(0xff9ED67F);
            c.drawPath(in, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(9);
            p.setColor(0xff1F3A2B);
            c.drawPath(x, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xffDCE3D8);
            c.drawPath(fold, p);
            c.restore();
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---------- Lector de trazos SVG (M L H V C S Q T A Z, absolutos y relativos) ----------
    static Path parse(String d) {
        Path path = new Path();
        Tok t = new Tok(d);
        float cx = 0, cy = 0, sx = 0, sy = 0, lcx = 0, lcy = 0;
        char cmd = 'M', prev = ' ';
        while (t.more()) {
            if (t.isCmd()) cmd = t.cmd();
            boolean rel = Character.isLowerCase(cmd);
            char up = Character.toUpperCase(cmd);
            float ox = rel ? cx : 0, oy = rel ? cy : 0;
            switch (up) {
                case 'M': {
                    cx = ox + t.num(); cy = oy + t.num();
                    path.moveTo(cx, cy); sx = cx; sy = cy;
                    cmd = rel ? 'l' : 'L';
                    break;
                }
                case 'L': cx = ox + t.num(); cy = oy + t.num(); path.lineTo(cx, cy); break;
                case 'H': cx = ox + t.num(); path.lineTo(cx, cy); break;
                case 'V': cy = oy + t.num(); path.lineTo(cx, cy); break;
                case 'C': {
                    float x1 = ox + t.num(), y1 = oy + t.num(), x2 = ox + t.num(), y2 = oy + t.num();
                    cx = ox + t.num(); cy = oy + t.num();
                    path.cubicTo(x1, y1, x2, y2, cx, cy); lcx = x2; lcy = y2; break;
                }
                case 'S': {
                    boolean c = "CcSs".indexOf(prev) >= 0;
                    float x1 = c ? 2 * cx - lcx : cx, y1 = c ? 2 * cy - lcy : cy;
                    float x2 = ox + t.num(), y2 = oy + t.num();
                    cx = ox + t.num(); cy = oy + t.num();
                    path.cubicTo(x1, y1, x2, y2, cx, cy); lcx = x2; lcy = y2; break;
                }
                case 'Q': {
                    float x1 = ox + t.num(), y1 = oy + t.num();
                    cx = ox + t.num(); cy = oy + t.num();
                    path.quadTo(x1, y1, cx, cy); lcx = x1; lcy = y1; break;
                }
                case 'T': {
                    boolean q = "QqTt".indexOf(prev) >= 0;
                    float x1 = q ? 2 * cx - lcx : cx, y1 = q ? 2 * cy - lcy : cy;
                    cx = ox + t.num(); cy = oy + t.num();
                    path.quadTo(x1, y1, cx, cy); lcx = x1; lcy = y1; break;
                }
                case 'A': {
                    float rx = t.num(), ry = t.num(), rot = t.num();
                    boolean large = t.flag(), sweep = t.flag();
                    float x = ox + t.num(), y = oy + t.num();
                    arc(path, cx, cy, x, y, rx, ry, rot, large, sweep);
                    cx = x; cy = y; break;
                }
                case 'Z': path.close(); cx = sx; cy = sy; break;
                default: throw new IllegalArgumentException("Comando SVG no soportado: " + cmd);
            }
            prev = cmd;
            if (up == 'Z' && t.more() && !t.isCmd()) cmd = 'L';
        }
        return path;
    }

    /** Arco elíptico SVG convertido a curvas cúbicas. */
    static void arc(Path p, float x0, float y0, float x, float y, float rx, float ry, float angle, boolean large, boolean sweep) {
        if (x0 == x && y0 == y) return;
        if (rx == 0 || ry == 0) { p.lineTo(x, y); return; }
        rx = Math.abs(rx); ry = Math.abs(ry);
        double phi = Math.toRadians(angle % 360), cos = Math.cos(phi), sin = Math.sin(phi);
        double dx2 = (x0 - x) / 2.0, dy2 = (y0 - y) / 2.0;
        double x1 = cos * dx2 + sin * dy2, y1 = -sin * dx2 + cos * dy2;
        double rx2 = rx * rx, ry2 = ry * ry, x12 = x1 * x1, y12 = y1 * y1;
        double lambda = x12 / rx2 + y12 / ry2;
        if (lambda > 1) { double s = Math.sqrt(lambda); rx *= s; ry *= s; rx2 = rx * rx; ry2 = ry * ry; }
        double sign = (large == sweep) ? -1 : 1;
        double sq = (rx2 * ry2 - rx2 * y12 - ry2 * x12) / (rx2 * y12 + ry2 * x12);
        sq = sq < 0 ? 0 : sq;
        double coef = sign * Math.sqrt(sq);
        double cx1 = coef * (rx * y1 / ry), cy1 = coef * -(ry * x1 / rx);
        double cx = cos * cx1 - sin * cy1 + (x0 + x) / 2.0, cy = sin * cx1 + cos * cy1 + (y0 + y) / 2.0;
        double ux = (x1 - cx1) / rx, uy = (y1 - cy1) / ry, vx = (-x1 - cx1) / rx, vy = (-y1 - cy1) / ry;
        double start = Math.atan2(uy, ux);
        double extent = Math.atan2(vy, vx) - start;
        if (sweep && extent < 0) extent += 2 * Math.PI;
        else if (!sweep && extent > 0) extent -= 2 * Math.PI;
        int segs = (int) Math.ceil(Math.abs(extent) / (Math.PI / 2));
        double delta = extent / segs, k = 4.0 / 3.0 * Math.tan(delta / 4);
        double a = start;
        for (int i = 0; i < segs; i++) {
            double a2 = a + delta;
            double c1 = Math.cos(a), s1 = Math.sin(a), c2 = Math.cos(a2), s2 = Math.sin(a2);
            double ex1 = c1 - k * s1, ey1 = s1 + k * c1, ex2 = c2 + k * s2, ey2 = s2 - k * c2;
            p.cubicTo(
                (float) (cx + rx * ex1 * cos - ry * ey1 * sin), (float) (cy + rx * ex1 * sin + ry * ey1 * cos),
                (float) (cx + rx * ex2 * cos - ry * ey2 * sin), (float) (cy + rx * ex2 * sin + ry * ey2 * cos),
                (float) (cx + rx * c2 * cos - ry * s2 * sin), (float) (cy + rx * c2 * sin + ry * s2 * cos));
            a = a2;
        }
    }

    static final class Tok {
        final String s; int i = 0;
        Tok(String s) { this.s = s; }
        void skip() { while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == ',' || s.charAt(i) == '\n' || s.charAt(i) == '\t')) i++; }
        boolean more() { skip(); return i < s.length(); }
        boolean isCmd() { skip(); return i < s.length() && Character.isLetter(s.charAt(i)) && s.charAt(i) != 'e' && s.charAt(i) != 'E'; }
        char cmd() { skip(); return s.charAt(i++); }
        boolean flag() { skip(); char c = s.charAt(i++); return c == '1'; }
        float num() {
            skip();
            int st = i;
            if (i < s.length() && (s.charAt(i) == '-' || s.charAt(i) == '+')) i++;
            boolean dot = false;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (Character.isDigit(c)) i++;
                else if (c == '.' && !dot) { dot = true; i++; }
                else if ((c == 'e' || c == 'E') && i + 1 < s.length() && (Character.isDigit(s.charAt(i + 1)) || s.charAt(i + 1) == '-')) { i += 2; }
                else break;
            }
            if (st == i) throw new IllegalArgumentException("Número esperado en " + st + ": " + s);
            return Float.parseFloat(s.substring(st, i));
        }
    }
}
