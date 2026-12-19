import com.lcs.tapper.human.Distributions;
import com.lcs.tapper.human.Humanizer;
import com.lcs.tapper.human.SessionParams;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Off-device JVM harness for com.lcs.tapper.human.
 *
 * Compiles and runs with plain javac/java (no gradle, no Android SDK):
 *   /home/node/jdk21/bin/javac -d /tmp/human-out \
 *       $(find app/src/main/java/com/lcs/tapper/human -name '*.java') \
 *       tests-jvm/HumanizerTest.java
 *   /home/node/jdk21/bin/java -cp /tmp/human-out HumanizerTest
 *
 * It generates >= 10 000 samples for the interval distribution and the positional
 * jitter and prints mean / sd / CV / lag-1 autocorrelation / kurtosis / min / max,
 * asserting each falls inside the target ranges from report-detection-design.md.
 */
public final class HumanizerTest {

    // --- deterministic seeds so the run is reproducible ---
    static final long PARAM_SEED = 12553L;
    static final long ENGINE_SEED = 987654321L;

    static int passed = 0;
    static int failed = 0;

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println(" com.lcs.tapper.human  —  off-device statistical harness");
        System.out.println(" JVM: " + System.getProperty("java.version")
                + "   samples/tests: 10000 (interval+jitter), 50000 (pause)");
        System.out.println("================================================================");

        Humanizer h = new Humanizer(new SessionParams(new Random(PARAM_SEED), 500L),
                new Random(ENGINE_SEED));
        SessionParams p = h.params();

        System.out.println();
        System.out.println("Sampled session parameters (must be inside spec ranges):");
        System.out.printf("  sigmaLog   = %.4f   (range [0.18, 0.30])%n", p.sigmaLog);
        System.out.printf("  phi        = %.4f   (range [0.05, 0.18])%n", p.phi);
        System.out.printf("  sigmaPx    = %.4f   (range [3, 8])%n", p.sigmaPx);
        System.out.printf("  pMiss      = %.4f   (range [0.01, 0.03])%n", p.pMiss);
        System.out.printf("  meanActive = %.1f s (range [60, 240])%n", p.meanActiveMs / 1000.0);
        System.out.printf("  pauseMean  = %.1f s (range [3, 30])%n", p.pauseMeanMs / 1000.0);
        System.out.printf("  reach      = [%d, %d] (range [2, 6])%n", p.reachMin, p.reachMax);
        System.out.printf("  pLongBreak = %.4f   (range [0.002, 0.01])%n", p.pLongBreak);

        // guard the sampled params
        check("sampled sigmaLog in [0.18,0.30]", p.sigmaLog >= 0.18 && p.sigmaLog <= 0.30);
        check("sampled phi in [0.05,0.18]", p.phi >= 0.05 && p.phi <= 0.18);
        check("sampled sigmaPx in [3,8]", p.sigmaPx >= 3.0 && p.sigmaPx <= 8.0);
        check("sampled pMiss in [0.01,0.03]", p.pMiss >= 0.01 && p.pMiss <= 0.03);

        // ---- collect 10 000 interval samples ----
        int N = 10000;
        double[] iv = new double[N];
        boolean anyConsecutiveEqual = false;
        for (int i = 0; i < N; i++) {
            iv[i] = h.nextDelayMs();
            if (i > 0 && iv[i] == iv[i - 1]) {
                anyConsecutiveEqual = true;
            }
        }

        Stats si = new Stats(iv);
        System.out.println();
        System.out.println("---- Inter-tap interval (ms)  [N=" + N + "] ----");
        si.print("interval");

        // spec §3.4 test 1
        double med = p.nominalMedianMs;
        check("interval mean in [0.85*median, 1.20*median]  (~" + (int) (0.85 * med) + ".." + (int) (1.20 * med) + ")",
                si.mean >= 0.85 * med && si.mean <= 1.20 * med);
        check("interval CV in [0.15, 0.35]", si.cv >= 0.15 && si.cv <= 0.35);
        check("interval p5 < 0.80*median", si.p(5) < 0.80 * med);
        check("interval p95 > 1.25*median", si.p(95) > 1.25 * med);
        check("no two consecutive intervals equal (kills CV=0 tell)", !anyConsecutiveEqual);

        // spec §3.4 test 2
        System.out.printf("  lag-1 autocorrelation = %.4f   (target [0.02, 0.35])%n", si.lag1);
        check("interval lag-1 autocorr in [0.02, 0.35] (not i.i.d.-clean, not periodic)",
                si.lag1 >= 0.02 && si.lag1 <= 0.35);

        // spec §3.4 test 3 : log-normal goodness of fit (chi-square, p > 0.05)
        double gofP = lognormalGofP(iv);
        System.out.printf("  log-normal GOF chi-square p-value = %.4f   (target > 0.05)%n", gofP);
        check("interval log-normal goodness-of-fit p > 0.05", gofP > 0.05);

        // ---- collect 10 000 positional jitter samples (single axis) ----
        int M = 10000;
        double[] jx = new double[M];
        double[] jy = new double[M];
        for (int i = 0; i < M; i++) {
            jx[i] = h.jitterX();
            jy[i] = h.jitterY();
        }
        Stats sjx = new Stats(jx);
        Stats sjy = new Stats(jy);
        System.out.println();
        System.out.println("---- Positional jitter, X axis (px)  [N=" + M + "] ----");
        sjx.print("jitterX");
        System.out.println("---- Positional jitter, Y axis (px)  [N=" + M + "] ----");
        sjy.print("jitterY");

        // spec §3.4 test 4 : normality (uniform box would give kurtosis ~ -1.2)
        System.out.printf("  jitterX excess kurtosis = %.4f   (target [-0.40, 0.40])%n", sjx.kurtosis);
        System.out.printf("  jitterX skewness        = %.4f   (target [-0.30, 0.30])%n", sjx.skew);
        System.out.printf("  jitterY excess kurtosis = %.4f   (target [-0.40, 0.40])%n", sjy.kurtosis);
        System.out.printf("  jitterY skewness        = %.4f   (target [-0.30, 0.30])%n", sjy.skew);
        check("jitterX excess kurtosis in [-0.4,0.4] (Gaussian, not uniform box)", Math.abs(sjx.kurtosis) <= 0.40);
        check("jitterX skewness in [-0.3,0.3]", Math.abs(sjx.skew) <= 0.30);
        check("jitterY excess kurtosis in [-0.4,0.4]", Math.abs(sjy.kurtosis) <= 0.40);
        check("jitterY skewness in [-0.3,0.3]", Math.abs(sjy.skew) <= 0.30);

        // spec §3.4 test 5 : every 2-D jitter sample inside the radius
        int radius = 20;
        int cx = 500;
        int cy = 800;
        boolean allInside = true;
        double[] mag = new double[M];
        for (int i = 0; i < M; i++) {
            int[] pt = h.jitter(cx, cy, radius);
            double dx = pt[0] - cx;
            double dy = pt[1] - cy;
            mag[i] = Math.sqrt(dx * dx + dy * dy);
            if (dx * dx + dy * dy > (double) radius * radius) {
                allInside = false;
            }
        }
        Stats smag = new Stats(mag);
        System.out.println();
        System.out.println("---- 2-D jitter displacement |d| (px), radius=" + radius + "  [N=" + M + "] ----");
        System.out.printf("  mean|d| = %.3f  sd = %.3f  max = %.3f  (Rayleigh, <= radius)%n",
                smag.mean, smag.sd, smag.max);
        check("every jitter(cx,cy,radius) sample satisfies dx^2+dy^2 <= radius^2", allInside);
        check("2-D jitter max displacement <= radius", smag.max <= radius + 1e-6);

        // spec §3.4 test 6 : miss rate in [p/2, 2p]
        int missN = 200000;
        int misses = 0;
        for (int i = 0; i < missN; i++) {
            if (h.shouldMiss()) {
                misses++;
            }
        }
        double obs = (double) misses / missN;
        System.out.println();
        System.out.println("---- Miss rate  [N=" + missN + "] ----");
        System.out.printf("  p_miss(session) = %.5f  observed = %.5f  (target [%.5f, %.5f])%n",
                p.pMiss, obs, p.pMiss / 2, p.pMiss * 2);
        check("observed miss rate in [p/2, 2p]", obs >= p.pMiss / 2 && obs <= p.pMiss * 2);

        // spec §3.4 test 7 : pause bimodality
        pauseBimodality(h);

        // spec §3.4 test 8 : non-repeating target ordering + chi-square uniformity
        sequenceNonRepeating(h);

        // spec §3.4 test 9 : drift bounded
        driftBounded();

        // ---- session uniqueness: distinct seeds -> distinct sequences ----
        double[] s1 = new double[64];
        double[] s2 = new double[64];
        for (int i = 0; i < 64; i++) {
            s1[i] = Humanizer.newSession(1L).nextDelayMs(); // fresh every call
        }
        Humanizer u1 = Humanizer.newSession(7L);
        Humanizer u2 = Humanizer.newSession(7L);
        for (int i = 0; i < 64; i++) {
            s1[i] = u1.nextDelayMs();
            s2[i] = u2.nextDelayMs();
        }
        boolean distinct = false;
        for (int i = 0; i < 64; i++) {
            if (s1[i] != s2[i]) {
                distinct = true;
                break;
            }
        }
        System.out.println();
        System.out.println("---- Session uniqueness ----");
        System.out.println("  first 6 intervals of session A: " + fmt6(s1));
        System.out.println("  first 6 intervals of session B: " + fmt6(s2));
        check("two sessions never replay the same interval sequence", distinct);

        System.out.println();
        System.out.println("================================================================");
        System.out.printf(" RESULT: %d passed, %d failed%n", passed, failed);
        System.out.println(" " + (failed == 0 ? "ALL ASSERTIONS PASSED" : "*** SOME ASSERTIONS FAILED ***"));
        System.out.println("================================================================");
        if (failed != 0) {
            System.exit(1);
        }
    }

    // -------------------------------------------------------------------------

    static void pauseBimodality(Humanizer h) {
        int N = 50000;
        double[] gap = new double[N];
        int pauses = 0;
        long maxGap = 0;
        for (int i = 0; i < N; i++) {
            long interval = h.nextDelayMs();
            long pause = h.maybePauseMs();
            long g = interval + pause;
            gap[i] = g;
            if (pause > 0) {
                pauses++;
            }
            if (g > maxGap) {
                maxGap = g;
            }
        }
        Stats s = new Stats(gap);
        // histogram mode (100 ms bins)
        int binMs = 100;
        int nBins = 3000 / binMs + 1;
        int[] hist = new int[nBins + 1];
        for (double g : gap) {
            int b = (int) (g / binMs);
            if (b > nBins) b = nBins;
            hist[b]++;
        }
        int modeBin = 0;
        for (int b = 1; b < hist.length; b++) {
            if (hist[b] > hist[modeBin]) modeBin = b;
        }
        double mode = modeBin * binMs + binMs / 2.0;
        double p999 = s.p(99.9);
        double fracTail = 0;
        for (double g : gap) {
            if (g > 5 * mode) fracTail++;
        }
        fracTail /= N;

        System.out.println();
        System.out.println("---- Pause bimodality  [N=" + N + " taps] ----");
        System.out.printf("  pauses observed = %d (%.3f%% of taps)%n", pauses, 100.0 * pauses / N);
        System.out.printf("  histogram mode = %.0f ms   (active band 250..1500)%n", mode);
        System.out.printf("  median gap = %.0f ms   p99 = %.0f ms   p99.9 = %.0f ms   max = %d ms%n",
                s.p(50), s.p(99), p999, maxGap);
        System.out.printf("  fraction of gaps > 5x mode = %.4f%n", fracTail);
        check("pause mode in ACTIVE band [250, 1500] ms", mode >= 250 && mode <= 1500);
        check("fat pause tail: p99.9 > 5x mode", p999 > 5 * mode);
        check("pause long tail exists (max gap > 5000 ms)", maxGap > 5000);
        check("pauses are rare (< 5% of taps)", fracTail < 0.05);
    }

    static void sequenceNonRepeating(Humanizer h) {
        int n = 8;
        int N = 10000;
        int[] idx = new int[N];
        int[] freq = new int[n];
        int last = -1;
        boolean nonRepeat = true;
        for (int i = 0; i < N; i++) {
            int v = h.nextTargetIndex(n, last);
            idx[i] = v;
            freq[v]++;
            if (i > 0 && v == idx[i - 1]) {
                nonRepeat = false;
            }
            last = v;
        }
        // chi-square uniformity vs uniform over n (df = n-1)
        double exp = (double) N / n;
        double chi = 0;
        for (int k = 0; k < n; k++) {
            double d = freq[k] - exp;
            chi += d * d / exp;
        }
        double pval = chi2p(chi, n - 1);

        System.out.println();
        System.out.println("---- Non-repeating target ordering  [N=" + N + ", n=" + n + "] ----");
        StringBuilder sb = new StringBuilder("  per-index counts: ");
        for (int k = 0; k < n; k++) {
            sb.append(freq[k]).append(k < n - 1 ? ", " : "");
        }
        System.out.println(sb);
        System.out.printf("  chi-square = %.3f  df = %d  p-value = %.4f  (target > 0.05)%n",
                chi, n - 1, pval);
        check("nextTargetIndex never repeats the previous index", nonRepeat);
        check("target index frequencies chi-square-uniform (p > 0.05)", pval > 0.05);
    }

    static void driftBounded() {
        Random r = new Random(555L);
        SessionParams p = new SessionParams(new Random(556L), 500L);
        double radius = 30.0;
        p.driftBoundPx = radius / 2.0; // integrator sets this from the widget radius
        long baseMedian = p.nominalMedianMs;
        for (int i = 0; i < 10000; i++) {
            p.driftStep(r);
        }
        boolean centroidOk = Math.abs(p.centroidDriftX()) <= radius / 2.0 + 1e-9
                && Math.abs(p.centroidDriftY()) <= radius / 2.0 + 1e-9;
        boolean medianOk = p.currentMedianMs() >= 0.90 * baseMedian
                && p.currentMedianMs() <= 1.10 * baseMedian;
        System.out.println();
        System.out.println("---- Slow drift bounded  [10000 steps] ----");
        System.out.printf("  centroid drift = (%.3f, %.3f) px  (|.| <= radius/2 = %.1f)%n",
                p.centroidDriftX(), p.centroidDriftY(), radius / 2.0);
        System.out.printf("  median scale = %.4f  current median = %d ms  (base %d, +/-10%%)%n",
                p.medianScale(), p.currentMedianMs(), baseMedian);
        check("after 10000 drift steps centroid stays within +/-radius/2", centroidOk);
        check("after 10000 drift steps median stays within +/-10%", medianOk);
    }

    // ---- statistics ---------------------------------------------------------

    static final class Stats {
        final int n;
        final double mean;
        final double sd;
        final double cv;
        final double min;
        final double max;
        final double kurtosis;
        final double skew;
        final double lag1;
        private final double[] sorted;

        Stats(double[] x) {
            this.n = x.length;
            double m = 0;
            for (double v : x) m += v;
            m /= n;
            double m2 = 0, m3 = 0, m4 = 0;
            for (double v : x) {
                double d = v - m;
                m2 += d * d;
                m3 += d * d * d;
                m4 += d * d * d * d;
            }
            this.mean = m;
            this.sd = Math.sqrt(m2 / n);
            this.cv = mean != 0 ? sd / Math.abs(mean) : Double.POSITIVE_INFINITY;
            this.skew = (m3 / n) / Math.pow(sd, 3);
            this.kurtosis = (m4 / n) / Math.pow(sd, 4) - 3.0;
            double num = 0, den = 0;
            for (int i = 1; i < n; i++) {
                num += (x[i] - m) * (x[i - 1] - m);
            }
            for (int i = 0; i < n; i++) {
                den += (x[i] - m) * (x[i] - m);
            }
            this.lag1 = num / den;
            this.sorted = x.clone();
            Arrays.sort(this.sorted);
            this.min = sorted[0];
            this.max = sorted[n - 1];
        }

        double p(double q) {
            double pos = (q / 100.0) * (n - 1);
            int lo = (int) Math.floor(pos);
            int hi = (int) Math.ceil(pos);
            if (lo < 0) lo = 0;
            if (hi >= n) hi = n - 1;
            double frac = pos - lo;
            return sorted[lo] * (1 - frac) + sorted[hi] * frac;
        }

        void print(String label) {
            String cvS = Double.isFinite(cv) ? String.format("%.4f", cv)
                    : "n/a (mean~0)";
            System.out.printf("  mean = %.4f   sd = %.4f   CV = %s%n", mean, sd, cvS);
            System.out.printf("  lag-1 autocorr = %.4f   excess kurtosis = %.4f   skew = %.4f%n",
                    lag1, kurtosis, skew);
            System.out.printf("  min = %.4f   max = %.4f   p5 = %.1f   p50 = %.1f   p95 = %.1f%n",
                    min, max, p(5), p(50), p(95));
            double ma = 0, ma2 = 0;
            for (double v : sorted) ma += Math.abs(v);
            ma /= n;
            for (double v : sorted) {
                double d = Math.abs(v) - ma;
                ma2 += d * d;
            }
            double sdAbs = Math.sqrt(ma2 / n);
            System.out.printf("  [%s] mean|.| = %.4f   sd|.| = %.4f   CV(|.|) = %.4f%n",
                    label, ma, sdAbs, sdAbs / ma);
        }
    }

    /** Log-normal goodness-of-fit: MLE fit, 10 equiprobable quantile bins, chi-square with df=7. */
    static double lognormalGofP(double[] x) {
        int n = x.length;
        double s = 0;
        for (double v : x) s += Math.log(v);
        double mu = s / n;
        double v2 = 0;
        for (double v : x) {
            double d = Math.log(v) - mu;
            v2 += d * d;
        }
        double sig = Math.sqrt(v2 / n);

        int k = 10;
        int[] obs = new int[k];
        double[] bounds = new double[k - 1];
        for (int i = 1; i < k; i++) {
            bounds[i - 1] = mu + sig * invNorm((double) i / k);
        }
        for (double v : x) {
            double lv = Math.log(v);
            int bin = 0;
            while (bin < k - 1 && lv > bounds[bin]) {
                bin++;
            }
            obs[bin]++;
        }
        double exp = (double) n / k;
        double chi = 0;
        for (int i = 0; i < k; i++) {
            double d = obs[i] - exp;
            chi += d * d / exp;
        }
        int df = k - 1 - 2; // 2 fitted parameters
        return chi2p(chi, df);
    }

    // ---- numeric helpers ----------------------------------------------------

    /** Inverse standard-normal CDF (Acklam's algorithm). */
    static double invNorm(double p) {
        double[] a = {-3.969683028665376e+01, 2.209460984245205e+02, -2.759285104469687e+02,
                1.383577518672690e+02, -3.066479806614716e+01, 2.506628277459239e+00};
        double[] b = {-5.447609879822406e+01, 1.615858368580409e+02, -1.556989798598866e+02,
                6.680131188771972e+01, -1.328068155288572e+01};
        double[] c = {-7.784894002430293e-03, -3.223964580411365e-01, -2.400758277161838e+00,
                -2.549732539343734e+00, 4.374664141464968e+00, 2.938163982698783e+00};
        double[] d = {7.784695709041462e-03, 3.224671290700398e-01, 2.445134137142996e+00,
                3.754408661907416e+00};
        double plow = 0.02425, phigh = 1 - plow, q, r;
        if (p < plow) {
            q = Math.sqrt(-2 * Math.log(p));
            return (((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5])
                    / ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1);
        } else if (p <= phigh) {
            q = p - 0.5;
            r = q * q;
            return (((((a[0] * r + a[1]) * r + a[2]) * r + a[3]) * r + a[4]) * r + a[5]) * q
                    / (((((b[0] * r + b[1]) * r + b[2]) * r + b[3]) * r + b[4]) * r + 1);
        } else {
            q = Math.sqrt(-2 * Math.log(1 - p));
            return -(((((c[0] * q + c[1]) * q + c[2]) * q + c[3]) * q + c[4]) * q + c[5])
                    / ((((d[0] * q + d[1]) * q + d[2]) * q + d[3]) * q + 1);
        }
    }

    static double chi2p(double chi, int df) {
        if (chi <= 0) return 1.0;
        return gammq(df / 2.0, chi / 2.0);
    }

    static double gammq(double a, double x) {
        if (x < 0 || a <= 0) return Double.NaN;
        if (x < a + 1) return 1.0 - gser(a, x);
        return gcf(a, x);
    }

    static double gser(double a, double x) {
        double ap = a, sum = 1.0 / a, del = sum;
        for (int n = 1; n < 500; n++) {
            ap += 1;
            del *= x / ap;
            sum += del;
            if (Math.abs(del) < Math.abs(sum) * 1e-14) break;
        }
        return sum * Math.exp(-x + a * Math.log(x) - lgamma(a));
    }

    static double gcf(double a, double x) {
        double FPMIN = 1e-300;
        double b = x + 1 - a, c = 1 / FPMIN, d = 1 / b, h = d;
        for (int i = 1; i < 500; i++) {
            double an = -i * (i - a);
            b += 2;
            d = an * d + b;
            if (Math.abs(d) < FPMIN) d = FPMIN;
            c = b + an / c;
            if (Math.abs(c) < FPMIN) c = FPMIN;
            d = 1 / d;
            double del = d * c;
            h *= del;
            if (Math.abs(del - 1) < 1e-14) break;
        }
        return Math.exp(-x + a * Math.log(x) - lgamma(a)) * h;
    }

    static double lgamma(double x) {
        double[] cof = {76.18009172947146, -86.50532032941677, 24.01409824083091,
                -1.231739572450155, 0.1208650973866179e-2, -0.5395239384953e-5};
        double y = x, tmp = x + 5.5;
        tmp -= (x + 0.5) * Math.log(tmp);
        double ser = 1.000000000190015;
        for (int j = 0; j < 6; j++) {
            y += 1;
            ser += cof[j] / y;
        }
        return -tmp + Math.log(2.5066282746310005 * ser / x);
    }

    static String fmt6(double[] a) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 6; i++) {
            sb.append((long) a[i]);
            if (i < 5) sb.append(", ");
        }
        return sb.append("]").toString();
    }

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            failed++;
            System.out.println("  [FAIL] " + name);
        }
    }
}
