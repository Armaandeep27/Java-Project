package studio.kinetic.simulations;

public final class BinaryStars extends Experiment {
    public BinaryStars() {
        super("Binary stars", "Astronomy", "Two equal masses orbit their common center. Adjust the attraction to tighten or open their paths.", 9.8);
    }
    @Override void setup(World w) {
        World.Body a=w.add(320,280,19,false,2), b=w.add(580,280,19,false,1);
        a.vy=-75; b.vy=75;
    }
    @Override void accelerate(World w, World.Body b) {
        World.Body other=w.bodies.get(b==w.bodies.get(0)?1:0);
        double dx=other.x-b.x,dy=other.y-b.y,d=Math.max(30,Math.hypot(dx,dy));
        double k=2925000*other.massScale*(w.gravity/9.8)*World.DT/(d*d*d);
        b.vx+=dx*k; b.vy+=dy*k;
    }
}
