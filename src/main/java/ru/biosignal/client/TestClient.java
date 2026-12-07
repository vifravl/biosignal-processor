package ru.biosignal.client;
import com.fasterxml.jackson.databind.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.util.UUID;
public class TestClient {
    public static void main(String[] args) throws Exception {
        Path input=Path.of(args.length>0?args[0]:"test_data/raw_signal.txt");
        double fs=args.length>1?Double.parseDouble(args[1]):250;
        String boundary="----ECG"+UUID.randomUUID();
        byte[] head=("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+input.getFileName()+"\"\r\nContent-Type: text/plain\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail=("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8);
        String baseUrl=System.getenv().getOrDefault("API_BASE_URL", "http://127.0.0.1:8000").replaceAll("/+$", "");
        HttpRequest req=HttpRequest.newBuilder(URI.create(baseUrl+"/analyze?fs="+fs))
            .header("Content-Type","multipart/form-data; boundary="+boundary)
            .POST(HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofByteArray(head),HttpRequest.BodyPublishers.ofFile(input),HttpRequest.BodyPublishers.ofByteArray(tail))).build();
        var response=HttpClient.newHttpClient().send(req,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200) throw new IllegalStateException("HTTP "+response.statusCode()+": "+response.body());
        JsonNode json=new ObjectMapper().readTree(response.body());
        Files.writeString(Path.of("test_data/response.json"),response.body());
        BufferedImage image=new BufferedImage(1400,800,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);g.fillRect(0,0,1400,800);
        plot(g,json.get("raw_signal"),json.get("detected_events"),fs,30,"Raw ECG / artifacts",new Color(190,48,48));
        plot(g,json.get("filtered_signal"),json.get("r_peak_indices"),fs,415,"Filtered ECG / R peaks",new Color(23,130,80));
        g.dispose();ImageIO.write(image,"png",Path.of("test_data/analysis.png").toFile());
        System.out.println(json.get("calculated_features").toPrettyString());
        System.out.println("Saved test_data/analysis.png and test_data/response.json");
    }
    private static void plot(Graphics2D g,JsonNode data,JsonNode events,double fs,int top,String title,Color marker) {
        int x0=80,y0=top+35,w=1250,h=285,n=data.size();
        double min=0,max=0;
        for(JsonNode v:data){min=Math.min(min,v.asDouble());max=Math.max(max,v.asDouble());}
        if(max-min<1e-9){min=-1;max=1;}
        double margin=(max-min)*.08;min-=margin;max+=margin;
        g.setColor(Color.DARK_GRAY);g.setFont(new Font("SansSerif",Font.BOLD,19));g.drawString(title, x0,top+18);
        g.setFont(new Font("SansSerif",Font.PLAIN,13));
        for(int i=0;i<=5;i++) {
            int y=y0+h*i/5;g.setColor(new Color(225,230,235));g.drawLine(x0,y,x0+w,y);g.setColor(Color.DARK_GRAY);
            g.drawString(String.format(java.util.Locale.US,"%.2f",max-(max-min)*i/5),15,y+4);
        }
        for(int i=0;i<=10;i++) {
            int x=x0+w*i/10;g.setColor(new Color(225,230,235));g.drawLine(x,y0,x,y0+h);g.setColor(Color.DARK_GRAY);
            g.drawString(String.format(java.util.Locale.US,"%.1f",(n-1)/fs*i/10),x-10,y0+h+18);
        }
        g.drawString("mV",20,y0-7);g.drawString("Time (s)",x0+w/2,y0+h+36);
        g.setColor(new Color(35,91,157));
        for(int i=1;i<n;i++) g.drawLine(x0+(int)((long)(i-1)*w/(n-1)),y0+(int)((max-data.get(i-1).asDouble())/(max-min)*h),x0+(int)((long)i*w/(n-1)),y0+(int)((max-data.get(i).asDouble())/(max-min)*h));
        g.setColor(marker);
        for(JsonNode event:events){int i=event.asInt();int x=x0+(int)((long)i*w/(n-1)), y=y0+(int)((max-data.get(i).asDouble())/(max-min)*h);g.fillOval(x-3,y-3,7,7);}
    }
}
