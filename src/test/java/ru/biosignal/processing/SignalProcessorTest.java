package ru.biosignal.processing;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class SignalProcessorTest {
    @Test void analyzesSyntheticSignal() throws Exception {
        double[] raw; try(var lines=Files.lines(Path.of("test_data/raw_signal.txt"))){raw=lines.mapToDouble(Double::parseDouble).toArray();}
        var result=new SignalProcessor().analyze(raw,250,3.5);
        assertEquals(75,result.detectedEvents().size());
        assertEquals(3.0,result.calculatedFeatures().noisePercentage(),1e-9);
        assertNotNull(result.calculatedFeatures().heartRateBpm());
        assertEquals(75,result.calculatedFeatures().heartRateBpm(),2);
        assertEquals(raw.length,result.filteredSignal().length);
        assertEquals(raw.length,result.interpolatedSignal().length);
        assertEquals(2,result.excludedRanges().size());
        assertEquals(327,result.excludedRanges().stream().mapToInt(r -> r.endIndexExclusive()-r.startIndex()).sum());
    }
    @Test void neverBridgesExcludedInterval(){
        boolean[] mask=new boolean[1000];mask[300]=true;
        var features=FeatureExtractor.extract(1000,List.of(300),List.of(100,300-1,500,700),mask,250);
        assertEquals(2,features.validRrIntervals());
        assertEquals(60*2/(399.0/250),features.heartRateBpm(),1e-9);
    }
    @Test void allArtifactsReturnsNoHeartRate(){
        double[] raw=new double[500];java.util.Arrays.fill(raw,5);
        var features=new SignalProcessor().analyze(raw,250,3.5).calculatedFeatures();
        assertEquals(100,features.noisePercentage());assertNull(features.heartRateBpm());
    }
    @Test void rejectsInvalidFs(){assertThrows(IllegalArgumentException.class,()->new SignalProcessor().analyze(new double[500],80,3.5));}
    @Test void filterPasses10HzAndSuppresses50Hz(){
        assertTrue(gain(10)>0.9);assertTrue(gain(50)<0.35);assertTrue(gain(.1)<0.1);
    }
    private double gain(double f){int n=10000;double[] a=new double[n];for(int i=0;i<n;i++)a[i]=Math.sin(2*Math.PI*f*i/250);double[] b=ButterworthFilter.filter(a,250);double x=0,y=0;for(int i=1000;i<n-1000;i++){x+=a[i]*a[i];y+=b[i]*b[i];}return Math.sqrt(y/x);}
}
