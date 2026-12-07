package ru.biosignal.processing;
import ru.biosignal.config.SignalConfig;
public final class ButterworthFilter {
    private ButterworthFilter() {}
    // Analog order-2 Butterworth prototype -> order-4 digital bandpass (two SOS).
    private record Complex(double re, double im) {
        Complex add(Complex b) { return new Complex(re+b.re, im+b.im); }
        Complex sub(Complex b) { return new Complex(re-b.re, im-b.im); }
        Complex mul(Complex b) { return new Complex(re*b.re-im*b.im, re*b.im+im*b.re); }
        Complex scale(double k) { return new Complex(re*k, im*k); }
        Complex div(Complex b) { double d=b.re*b.re+b.im*b.im; return new Complex((re*b.re+im*b.im)/d,(im*b.re-re*b.im)/d); }
        Complex sqrt() { double r=Math.hypot(re,im); return new Complex(Math.sqrt(Math.max(0,(r+re)/2)),Math.copySign(Math.sqrt(Math.max(0,(r-re)/2)), im)); }
        double abs() { return Math.hypot(re,im); }
    }
    private record Section(double b, double a1, double a2) {
        void apply(double[] data) {
            double x1=0,x2=0,y1=0,y2=0;
            for(int i=0;i<data.length;i++) {
                double x=data[i], y=b*(x-x2)-a1*y1-a2*y2;
                x2=x1; x1=x; y2=y1; y1=y; data[i]=y;
            }
        }
    }
    private static Section[] design(double fs) {
        double w1=2*fs*Math.tan(Math.PI*SignalConfig.LOW_HZ/fs);
        double w2=2*fs*Math.tan(Math.PI*SignalConfig.HIGH_HZ/fs);
        double w0=Math.sqrt(w1*w2), b=w2-w1;
        Complex bp=new Complex(-b/Math.sqrt(2),b/Math.sqrt(2));
        Complex root=bp.mul(bp).sub(new Complex(4*w0*w0,0)).sqrt();
        Complex[] poles={bp.add(root).scale(0.5),bp.sub(root).scale(0.5)};
        double omega=2*Math.atan(w0/(2*fs));
        Complex q=new Complex(Math.cos(omega),-Math.sin(omega)), q2=q.mul(q), one=new Complex(1,0);
        Section[] sections=new Section[2];
        for(int i=0;i<2;i++) {
            Complex k=new Complex(2*fs,0), z=k.add(poles[i]).div(k.sub(poles[i]));
            double a1=-2*z.re, a2=z.abs()*z.abs();
            double gain=one.add(q.scale(a1)).add(q2.scale(a2)).abs()/one.sub(q2).abs();
            sections[i]=new Section(gain,a1,a2);
        }
        return sections;
    }
    public static double[] filter(double[] data,double fs) {
        if(!Double.isFinite(fs)||fs<=2*SignalConfig.HIGH_HZ) throw new IllegalArgumentException("fs must be greater than 80 Hz");
        if(data.length<2) throw new IllegalArgumentException("At least two samples required");
        int pad=Math.min(data.length-1,(int)Math.ceil(SignalConfig.FILTER_PAD_SECONDS*fs));
        double[] x=new double[data.length+2*pad];
        for(int i=0;i<pad;i++) {
            x[i]=2*data[0]-data[pad-i];
            x[pad+data.length+i]=2*data[data.length-1]-data[data.length-2-i];
        }
        System.arraycopy(data,0,x,pad,data.length);
        Section[] sos=design(fs);
        for(Section s:sos) s.apply(x);
        reverse(x);
        for(Section s:sos) s.apply(x);
        reverse(x);
        return java.util.Arrays.copyOfRange(x,pad,pad+data.length);
    }
    private static void reverse(double[] a) { for(int i=0,j=a.length-1;i<j;i++,j--){double v=a[i];a[i]=a[j];a[j]=v;} }
}
