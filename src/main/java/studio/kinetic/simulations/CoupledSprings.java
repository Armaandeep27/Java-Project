package studio.kinetic.simulations;

public final class CoupledSprings extends Experiment {
    public CoupledSprings() {
        super("Coupled oscillators", "Waves & springs", "Three masses share four springs. Displacing one mass transfers energy into its neighbors.", 0);
    }
    @Override void setup(World w) {
        World.Body previous=w.add(110,280,8,true,1);
        for(int i=0;i<3;i++) {
            World.Body b=w.add(280+170*i+(i==0?55:0),280,17,false,i);
            w.spring(previous,b,170,12); previous=b;
        }
        w.spring(previous,w.add(790,280,8,true,1),170,12);
    }
}
