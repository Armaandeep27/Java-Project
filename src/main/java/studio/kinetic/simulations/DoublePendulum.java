package studio.kinetic.simulations;

public final class DoublePendulum extends Experiment {
    public DoublePendulum() {
        super("Double pendulum", "Mechanics", "Two swinging arms exchange energy. A small change in release angle can lead to a very different path.", 9.8);
    }
    @Override void setup(World w) {
        World.Body p=w.add(450,110,8,true,2), a=w.add(575,212,20,false,0), b=w.add(675,310,25,false,1);
        w.link(p,a); w.link(a,b);
    }
}
