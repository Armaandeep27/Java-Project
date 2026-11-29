package studio.kinetic.simulations;

public final class ClothMesh extends Experiment {
    public ClothMesh() {
        super("Cloth mesh", "Structures", "A lattice of linked particles hangs from four anchors. Reposition an anchor to change the folds.", 9.8);
    }
    @Override void accelerate(World w,World.Body b) {
        super.accelerate(w,b);
        b.vx+=w.wind*32*World.DT/b.massScale;
    }
    @Override void setup(World w) {
        for(int row=0;row<8;row++) for(int col=0;col<13;col++) {
            World.Body b=w.add(222+col*38,110+row*32,4,row==0 && col%4==0,0);
            int i=w.bodies.size()-1;
            if(col>0) w.link(w.bodies.get(i-1),b);
            if(row>0) w.link(w.bodies.get(i-13),b);
            if(row>0 && col>0) w.link(w.bodies.get(i-14),b);
        }
    }
}
