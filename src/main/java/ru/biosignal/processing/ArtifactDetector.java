package ru.biosignal.processing;
import java.util.ArrayList;
import java.util.List;
import ru.biosignal.config.SignalConfig;
public final class ArtifactDetector {
    private ArtifactDetector() {}
    public static List<Integer> detect(double[] raw, double threshold) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < raw.length; i++) if (Math.abs(raw[i]) > threshold) indices.add(i);
        return indices;
    }
    public static boolean[] exclusionMask(int n, List<Integer> events, double fs) {
        int guard = (int) Math.ceil(SignalConfig.GUARD_SECONDS * fs);
        int[] diff = new int[n+1];
        for (int i : events) { diff[Math.max(0,i-guard)]++; diff[Math.min(n,i+guard+1)]--; }
        boolean[] mask = new boolean[n];
        int active = 0;
        for (int i = 0; i < n; i++) { active += diff[i]; mask[i] = active > 0; }
        return mask;
    }
    // Replace excluded runs by linear interpolation. At the edges use the nearest clean sample.
    public static double[] interpolate(double[] raw, boolean[] mask) {
        double[] out = raw.clone();
        for (int i = 0; i < raw.length;) {
            if (!mask[i]) { i++; continue; }
            int start = i;
            while (i < raw.length && mask[i]) i++;
            int left = start-1, right = i;
            for (int j = start; j < right; j++) {
                if (left < 0 && right == raw.length) out[j] = 0;
                else if (left < 0) out[j] = raw[right];
                else if (right == raw.length) out[j] = raw[left];
                else out[j] = raw[left] + (raw[right]-raw[left]) * (j-left)/(right-left);
            }
        }
        return out;
    }
}
