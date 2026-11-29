package studio.kinetic.simulations;

public final class WaveString extends Experiment {
    public WaveString() {
        super("Wave string", "Waves & springs", "A stretched string carries a transverse disturbance between two fixed ends.", 0);
    }
    @Override void setup(World w) {
        World.Body previous=null;
        for(int i=0;i<31;i++) {
            World.Body b=w.add(95+710*i/30.0,280,5,i==0||i==30,0);
            if(previous!=null) w.spring(previous,b,18,110);
            previous=b;
        }
        w.bodies.get(10).vy=-240;
    }
}
