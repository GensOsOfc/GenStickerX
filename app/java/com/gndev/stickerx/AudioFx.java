package com.gndev.stickerx;

/** Velocidad y tono de la voz sobre PCM de 16 bits, usando Sonic (Apache 2.0). */
final class AudioFx {
    /** Tonos de las opciones rápidas, en semitonos. */
    static final String[] VOICES = {"Ardilla", "Aguda", "Normal", "Gruesa", "Señor"};
    static final int[] VOICE_SEMITONES = {7, 3, 0, -3, -6};

    static boolean neutral(float speed, int semitones) {
        return Math.abs(speed - 1f) < 0.01f && semitones == 0;
    }

    /** Cambia velocidad (sin afectar el tono) y tono (sin afectar la velocidad). */
    static MediaEngine.PCM apply(MediaEngine.PCM in, float speed, int semitones) {
        if (in == null || neutral(speed, semitones)) return in;
        int ch = in.channels, frames = in.data.length / (2 * ch);
        short[] src = new short[frames * ch];
        for (int i = 0; i < src.length; i++) {
            src[i] = (short) ((in.data[2 * i] & 255) | (in.data[2 * i + 1] << 8));
        }
        Sonic sonic = new Sonic(in.rate, ch);
        sonic.setSpeed(speed);
        sonic.setPitch((float) Math.pow(2, semitones / 12.0));
        sonic.setRate(1f);
        sonic.setQuality(1);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(in.data.length);
        short[] buf = new short[4096 * ch];
        int chunk = 4096;
        for (int pos = 0; pos < frames; pos += chunk) {
            int n = Math.min(chunk, frames - pos);
            short[] part = new short[n * ch];
            System.arraycopy(src, pos * ch, part, 0, n * ch);
            sonic.writeShortToStream(part, n);
            drain(sonic, buf, out, ch);
        }
        sonic.flushStream();
        drain(sonic, buf, out, ch);
        byte[] data = out.toByteArray();
        if (data.length == 0) return in;
        return new MediaEngine.PCM(data, in.rate, ch);
    }

    private static void drain(Sonic s, short[] buf, java.io.ByteArrayOutputStream out, int ch) {
        int n;
        while ((n = s.readShortFromStream(buf, buf.length / ch)) > 0) {
            for (int i = 0; i < n * ch; i++) {
                out.write(buf[i] & 255);
                out.write((buf[i] >> 8) & 255);
            }
        }
    }

    /** Duración en ms de un PCM. */
    static int millis(MediaEngine.PCM p) {
        return (int) ((long) p.data.length * 1000L / (2L * p.channels * p.rate));
    }
}
