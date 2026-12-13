package ru.biosignal.processing;
import java.util.List;
import java.util.ArrayList;
import ru.biosignal.config.SignalConfig;
public final class SignalProcessor {
    public record ExcludedRange(int startIndex, int endIndexExclusive) {}
    public record Result(double[] rawSignal,double[] filteredSignal,List<Integer> detectedEvents,List<Integer> rPeakIndices,FeatureExtractor.Features calculatedFeatures, double[] interpolatedSignal, List<ExcludedRange> excludedRanges) {}
    public Result analyze(double[] raw,double fs,double threshold) {
        if(!Double.isFinite(fs)||fs<=2*SignalConfig.HIGH_HZ||fs>SignalConfig.MAX_FS) throw new IllegalArgumentException("fs must be > 80 and <= 10000 Hz");
        if(!Double.isFinite(threshold)||threshold<=0) throw new IllegalArgumentException("threshold_mv must be positive and finite");
        if(raw==null||raw.length<Math.ceil(fs)||raw.length>SignalConfig.MAX_SAMPLES) throw new IllegalArgumentException("Signal must contain at least one second and at most 250000 samples");
        for(double v:raw) if(!Double.isFinite(v)||Math.abs(v)>1e6) throw new IllegalArgumentException("Samples must be finite and within +/- 1000000 mV");
        List<Integer> events=ArtifactDetector.detect(raw,threshold);
        boolean[] excluded=ArtifactDetector.exclusionMask(raw.length,events,fs);
        double[] interpolated=ArtifactDetector.interpolate(raw,excluded);
        double[] filtered=ButterworthFilter.filter(interpolated,fs);
        List<Integer> peaks=RPeakDetector.detect(filtered,excluded,fs);
        return new Result(raw.clone(),filtered,events,peaks,FeatureExtractor.extract(raw.length,events,peaks,excluded,fs),interpolated, ranges(excluded));
    }
    private static List<ExcludedRange> ranges(boolean[] mask) {
        List<ExcludedRange> result=new ArrayList<>();
        for(int i=0;i<mask.length;) {
            if(!mask[i]) { i++; continue; }
            int start=i;
            while(i<mask.length && mask[i]) i++;
            result.add(new ExcludedRange(start,i));
        }
        return result;
    }
}
