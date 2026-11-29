package studio.kinetic.simulations;

public final class PendulumWave extends Experiment {
    public PendulumWave() {
        super("Pendulum wave", "Mechanics", "A row of pendulums starts in phase. Different lengths slowly pull their rhythms apart.", 9.8);
    }
    @Override void setup(World w) {
        for(int i=0;i<10;i++) {
            double x=105+i*64, length=110+i*18;
            World.Body p=w.add(x,95,5,true,1);
            w.link(p,w.add(x+length*.5,95+length*Math.sqrt(.75),10,false,i%3));
        }
    }
}
