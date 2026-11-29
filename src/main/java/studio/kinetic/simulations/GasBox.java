package studio.kinetic.simulations;

public final class GasBox extends Experiment {
    public GasBox() {
        super("Gas box", "Mechanics", "Watch a dilute gas bounce around the box. Add gravity to see particles settle toward one wall.", 0);
    }
    @Override void setup(World w) {
        for(int i=0;i<35;i++) {
            World.Body b=w.add(130+i%7*100,110+i/7*73,8,false,i%3);
            b.vx=125*Math.cos(i*1.7); b.vy=125*Math.sin(i*1.7);
        }
    }
    @Override boolean collisions() { return true; }
}
