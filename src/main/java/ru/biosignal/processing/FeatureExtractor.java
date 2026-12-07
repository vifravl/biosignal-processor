package ru.biosignal.processing;
import java.util.List;
public final class FeatureExtractor {
    private FeatureExtractor() {}
    public record Features(double noisePercentage, Double heartRateBpm, int validRrIntervals, double artifactDurationSeconds, double excludedDurationSeconds, double durationSeconds) {}
    public static Features extract(int n,List<Integer> events,List<Integer> peaks,boolean[] mask,double fs) {
        int[] prefix=new int[n+1];
        for(int i=0;i<n;i++) prefix[i+1]=prefix[i]+(mask[i]?1:0);
        int count=0; double sumSeconds=0;
        for(int i=1;i<peaks.size();i++) {
            int a=peaks.get(i-1),b=peaks.get(i);
            if(prefix[b+1]-prefix[a]!=0) continue; // never bridge an artifact
            sumSeconds+=(b-a)/fs; count++;
        }
        Double bpm=count==0?null:60.0*count/sumSeconds;
        return new Features(100.0*events.size()/n,bpm,count,events.size()/fs,prefix[n]/fs,n/fs);
    }
}
