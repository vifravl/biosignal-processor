package ru.biosignal.processing;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ru.biosignal.config.SignalConfig;
public final class RPeakDetector {
    private RPeakDetector() {}
    public static List<Integer> detect(double[] signal, boolean[] excluded, double fs) {
        double[] amplitudes=new double[signal.length]; int n=0;
        for(int i=0;i<signal.length;i++) if(!excluded[i]) amplitudes[n++]=Math.abs(signal[i]);
        List<Integer> peaks=new ArrayList<>();
        if(n==0) return peaks;
        Arrays.sort(amplitudes,0,n);
        double threshold=Math.max(SignalConfig.MIN_R_AMPLITUDE_MV,0.35*amplitudes[(int)(0.99*(n-1))]);
        int refractory=(int)Math.ceil(SignalConfig.REFRACTORY_SECONDS*fs);
        int edge=Math.max(1,(int)Math.ceil(SignalConfig.R_EDGE_GUARD_SECONDS*fs));
        for(int i=edge;i<signal.length-edge;i++) {
            if(excluded[i]||excluded[i-1]||excluded[i+1]) continue;
            double v=Math.abs(signal[i]);
            if(v<threshold||v<=Math.abs(signal[i-1])||v<Math.abs(signal[i+1])) continue;
            if(peaks.isEmpty()||i-peaks.get(peaks.size()-1)>=refractory) peaks.add(i);
            else if(v>Math.abs(signal[peaks.get(peaks.size()-1)])) peaks.set(peaks.size()-1,i);
        }
        return peaks;
    }
}
