package com.takvimim.app;

/** Namaz vakti hesabı: takvim.html içindeki prayerTimes fonksiyonunun birebir karşılığı. */
public class VakitHesap {
    static final int[] PT_ADJ = {0, -7, 5, 4, 7, 0};

    static double rad(double d) { return d * Math.PI / 180; }
    static double deg(double r) { return r * 180 / Math.PI; }

    static double jd(int y, int m, int d) {
        if (m <= 2) { y--; m += 12; }
        int A = y / 100;
        int B = 2 - A + A / 4;
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
    }

    /** döner: {decl, eq} */
    static double[] sun(double j) {
        double T = (j - 2451545) / 36525;
        double L0 = (280.46646 + T * (36000.76983 + T * 0.0003032)) % 360;
        double M = 357.52911 + T * (35999.05029 - 0.0001537 * T);
        double e = 0.016708634 - T * (0.000042037 + 0.0000001267 * T);
        double C = Math.sin(rad(M)) * (1.914602 - T * (0.004817 + 0.000014 * T))
                + Math.sin(rad(2 * M)) * (0.019993 - 0.000101 * T)
                + Math.sin(rad(3 * M)) * 0.000289;
        double om = 125.04 - 1934.136 * T;
        double lam = L0 + C - 0.00569 - 0.00478 * Math.sin(rad(om));
        double eps = 23 + (26 + (21.448 - T * (46.815 + T * (0.00059 - T * 0.001813))) / 60) / 60 + 0.00256 * Math.cos(rad(om));
        double y = Math.pow(Math.tan(rad(eps / 2)), 2);
        double eq = 4 * deg(y * Math.sin(2 * rad(L0)) - 2 * e * Math.sin(rad(M))
                + 4 * e * y * Math.sin(rad(M)) * Math.cos(2 * rad(L0))
                - 0.5 * y * y * Math.sin(4 * rad(L0)) - 1.25 * e * e * Math.sin(2 * rad(M)));
        double decl = deg(Math.asin(Math.sin(rad(eps)) * Math.sin(rad(lam))));
        return new double[]{decl, eq};
    }

    static double ha(double a, double phi, double dl) {
        double c = (Math.sin(rad(-a)) - Math.sin(phi) * Math.sin(dl)) / (Math.cos(phi) * Math.cos(dl));
        return deg(Math.acos(Math.max(-1, Math.min(1, c)))) * 4;
    }

    /** {imsak, güneş, öğle, ikindi, akşam, yatsı}: gece yarısından sonraki dakika (UTC+3). */
    public static int[] times(double lat, double lon, int y, int m, int d, boolean sa) {
        double j0 = jd(y, m, d);
        double n = 720 - 4 * lon - sun(j0 + 0.5)[1];
        n = 720 - 4 * lon - sun(j0 + n / 1440)[1];
        double[] S = sun(j0 + n / 1440);
        double phi = rad(lat), dl = rad(S[0]);
        double asrA = deg(Math.atan(1 / (1 + Math.tan(Math.abs(phi - dl)))));
        double cA = (Math.sin(rad(asrA)) - Math.sin(phi) * Math.sin(dl)) / (Math.cos(phi) * Math.cos(dl));
        double haAsr = deg(Math.acos(Math.max(-1, Math.min(1, cA)))) * 4;
        double[] raw = {
                n - ha(sa ? 18.5 : 18, phi, dl),
                n - ha(0.833, phi, dl),
                n,
                n + haAsr,
                n + ha(0.833, phi, dl),
                sa ? n + ha(0.833, phi, dl) + 90 : n + ha(17, phi, dl)
        };
        int[] out = new int[6];
        for (int i = 0; i < 6; i++) {
            out[i] = (int) Math.round(raw[i] + 180 + (sa ? 0 : PT_ADJ[i]));
        }
        return out;
    }
}
