package studio.kinetic.simulations;

public final class AirResistance extends Experiment {
    public AirResistance() {
        super("Air resistance", "Mechanics", "Three falling spheres experience different drag coefficients. Reset them to compare their descent.", 9.8);
    }
    @Override void setup(World w) {
        for(int i=0;i<3;i++) w.add(270+i*180,90,15,false,i);
    }
    @Override void accelerate(World w,World.Body b) {
        super.accelerate(w,b);
        double drag=Math.exp(-w.drag*b.color*.95*World.DT/b.massScale);
        b.vx*=drag; b.vy*=drag;
    }
}
