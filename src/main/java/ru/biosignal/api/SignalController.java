package ru.biosignal.api;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import io.swagger.v3.oas.annotations.Operation;
import ru.biosignal.config.SignalConfig;
import ru.biosignal.processing.SignalProcessor;
@RestController
public class SignalController {
    private final SignalProcessor processor = new SignalProcessor();
    public record AnalysisResponse(String status,double fs, double thresholdMv, double[] rawSignal,double[] filteredSignal,List<Integer> detectedEvents,List<Integer> rPeakIndices,ru.biosignal.processing.FeatureExtractor.Features calculatedFeatures, double[] interpolatedSignal, List<SignalProcessor.ExcludedRange> excludedRanges) {}
    @PostMapping(value="/analyze",consumes=MediaType.MULTIPART_FORM_DATA_VALUE,produces=MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary="Analyze ECG: Butterworth 0.5–40 Hz, movement artifacts and clean heart rate")
    public AnalysisResponse analyze(@RequestPart("file") MultipartFile file,
             @RequestParam(name="fs",defaultValue=""+SignalConfig.DEFAULT_FS) double fs,
             @RequestParam(name="threshold_mv",defaultValue=""+SignalConfig.ARTIFACT_THRESHOLD_MV) double threshold,
             @RequestParam(name="column",defaultValue="0") int column) throws IOException {
        String name=Objects.toString(file.getOriginalFilename(),"").toLowerCase(Locale.ROOT);
        if(!name.endsWith(".txt")&&!name.endsWith(".csv")) throw new IllegalArgumentException("Only .txt and .csv files are supported");
        if(column<0) throw new IllegalArgumentException("column must be non-negative");
        List<Double> values=new ArrayList<>();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(file.getInputStream(),StandardCharsets.UTF_8))) {
            String line; int row=0;
            while((line=reader.readLine())!=null) {
                row++; line=line.replace("\uFEFF", "").strip();
                if(line.isEmpty()) continue;
                String[] fields=line.contains(",")?line.split(",",-1):line.contains(";")?line.split(";",-1):line.split("\\s+");
                if(column>=fields.length) throw new IllegalArgumentException("Missing column at line "+row);
                try { values.add(Double.parseDouble(fields[column].strip())); }
                catch(NumberFormatException e) { throw new IllegalArgumentException("Invalid sample at line "+row+": use a decimal point and no header"); }
                if(values.size()>SignalConfig.MAX_SAMPLES) throw new IllegalArgumentException("Too many samples");
            }
        }
        var result=processor.analyze(values.stream().mapToDouble(Double::doubleValue).toArray(),fs,threshold);
        return new AnalysisResponse("success",fs,threshold,result.rawSignal(),result.filteredSignal(),result.detectedEvents(),result.rPeakIndices(),result.calculatedFeatures(),result.interpolatedSignal(),result.excludedRanges());
    }
}
