package studio.kinetic.simulations;

public final class DrivenString extends Experiment {
    public DrivenString() {
        super("Driven string", "Waves & springs", "A repeating force drives the first free bead. Follow the wave as it reaches the far anchor.", 0);
    }
    @Override void setup(World w) {
        World.Body previous=null;
        for(int i=0;i<=28;i++) {
            World.Body b=w.add(100+i*25,280,5,i==0||i==28,0);
            if(previous!=null) w.spring(previous,b,15,150);
            previous=b;
        }
    }
    @Override void accelerate(World w,World.Body b) {
        super.accelerate(w,b);
        if(b==w.bodies.get(1)) b.vy+=1400*Math.sin(2*Math.PI*w.frequency*w.time)*World.DT/b.massScale;
    }
}
