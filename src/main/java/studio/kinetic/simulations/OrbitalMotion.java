package studio.kinetic.simulations;

public final class OrbitalMotion extends Experiment {
    public OrbitalMotion() {
        super("Orbital motion", "Astronomy", "Three satellites share a star. Move one closer to the center and watch its path change.", 9.8);
    }
    @Override void setup(World w) {
        w.add(450,280,22,true,2);
        for(int i=0;i<3;i++) {
            double r=90+i*68, a=.6+i*2.15;
            World.Body b=w.add(450+r*Math.cos(a),280+r*Math.sin(a),7+i*2,false,i%2);
            double v=Math.sqrt(1300000/r);
            b.vx=-v*Math.sin(a); b.vy=v*Math.cos(a);
        }
    }
    @Override void accelerate(World w,World.Body b) {
        World.Body star=w.bodies.get(0);
        double dx=star.x-b.x,dy=star.y-b.y,d=Math.max(32,Math.hypot(dx,dy));
        double factor=1300000*star.massScale*(w.gravity/9.8)*World.DT/(d*d*d);
        b.vx+=dx*factor; b.vy+=dy*factor;
    }
}
