package fr.ivorama.finder.core;

import java.util.*;
/** Model of radio attenuation; values are indicative, not a positioning solution. */
public final class RangeModel {
    public record Point(double metres,double rssi) {
        public Point {if(!Double.isFinite(metres)||metres<=0||!Double.isFinite(rssi)||rssi < -127||rssi>20)throw new IllegalArgumentException("Point invalide");}
    }
    public record Calibration(double reference,double exponent,double residual,int points) {
        public Calibration {
            if(!Double.isFinite(reference)||reference < -127||reference>20||!Double.isFinite(exponent)||exponent<1||exponent>6||!Double.isFinite(residual)||residual<0||points<0)throw new IllegalArgumentException("Calibration invalide");
        }
        public boolean calibrated(){return points>=3;}
    }
    public static final Calibration DEFAULT=new Calibration(-59,3,6,0);
    public record Estimate(double filtered,double mean,double deviation,double metres,double low,double high,String trend,int samples) {
        public String describe(Calibration c) {
            return String.format(Locale.FRANCE,"%s : %.1f m (plage indicative %.1f–%.1f m) · %s\nRSSI filtré %.1f dBm · moyenne %.1f · σ %.1f dB · n=%d",
                c.calibrated()?"Distance calibrée":"Simulation non calibrée",metres,low,high,trend,filtered,mean,deviation,samples);
        }
    }
    private RangeModel(){}
    public static double distance(double rssi,Calibration c){return Math.pow(10,(c.reference-rssi)/(10*c.exponent));}
    public static Optional<Estimate> estimate(List<Integer> input,Calibration c){
        List<Integer> v=new ArrayList<>();for(Integer z:input)if(Diagnostics.validRssi(z))v.add(z);
        if(v.size()<3)return Optional.empty();
        // Scalar random-walk Kalman: process noise Q=2, measurement noise R=16 dB².
        double x=v.get(0),variance=16,mean=0;
        List<Double> filtered=new ArrayList<>();
        for(int z:v){variance+=2;double k=variance/(variance+16);x+=k*(z-x);variance*=(1-k);filtered.add(x);mean+=z;}
        mean/=v.size();
        double sum=0;for(int z:v)sum+=(z-mean)*(z-mean);
        double sd=Math.sqrt(sum/(v.size()-1));
        double margin=Math.max(4,Math.hypot(sd,c.residual));
        double delta=x-filtered.get(Math.max(0,filtered.size()-6));
        String trend=delta>2?"Signal augmente":delta< -2?"Signal diminue":"Signal stable";
        return Optional.of(new Estimate(x,mean,sd,distance(x,c),distance(x+margin,c),distance(x-margin,c),trend,v.size()));
    }
    public static Calibration fit(Collection<Point> points){
        if(points.size()<3||points.stream().map(Point::metres).distinct().count()<3)throw new IllegalArgumentException("Au moins 3 distances distinctes.");
        double mx=0,my=0;for(Point p:points){mx+=Math.log10(p.metres);my+=p.rssi;}mx/=points.size();my/=points.size();
        double xx=0,xy=0;for(Point p:points){double dx=Math.log10(p.metres)-mx;xx+=dx*dx;xy+=dx*(p.rssi-my);}
        if(xx<0.03)throw new IllegalArgumentException("Distances trop rapprochées.");
        double slope=xy/xx, a=my-slope*mx, n=-slope/10;
        if(n<1||n>6||a< -127||a>20)throw new IllegalArgumentException("Atténuation incohérente : recommence les points.");
        double error=0;for(Point p:points){double e=p.rssi-(a+slope*Math.log10(p.metres));error+=e*e;}
        return new Calibration(a,n,Math.sqrt(error/(points.size()-2)),points.size());
    }
    /** Strict frame shape only; not authentication or device identification. */
    public static boolean findMy(String hex){
        return hex!=null&&hex.length()==54&&hex.regionMatches(true,0,"1219",0,4)&&hex.matches("[0-9A-Fa-f]+");
    }
}
