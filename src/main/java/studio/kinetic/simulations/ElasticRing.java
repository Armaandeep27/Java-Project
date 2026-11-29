package studio.kinetic.simulations;

public final class ElasticRing extends Experiment {
    public ElasticRing() {
        super("Elastic ring", "Structures", "Tension travels around a closed loop. One displaced bead sets the ring vibrating.", 0);
    }
    @Override void setup(World w) {
        for(int i=0;i<24;i++) {
            double a=2*Math.PI*i/24;
            w.add(450+165*Math.cos(a),280+165*Math.sin(a),6,false,i%3);
        }
        for(int i=0;i<24;i++) {
            w.spring(w.bodies.get(i),w.bodies.get((i+1)%24),43,65);
            w.spring(w.bodies.get(i),w.bodies.get((i+12)%24),330,1.5);
        }
        w.bodies.get(0).vx=90;
    }
}
