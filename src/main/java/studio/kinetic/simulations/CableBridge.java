package studio.kinetic.simulations;

public final class CableBridge extends Experiment {
    public CableBridge() {
        super("Cable bridge", "Structures", "Two anchors hold a flexible span. Displace a joint to send a ripple along the cable.", 9.8);
    }
    @Override void setup(World w) {
        World.Body previous=null;
        for(int i=0;i<13;i++) {
            double f=i/12.0;
            World.Body b=w.add(95+710*f,165+552*f*(1-f),10,i==0||i==12,0);
            if(previous!=null) w.link(previous,b);
            previous=b;
        }
        w.bodies.get(6).vy=-110;
    }
}
