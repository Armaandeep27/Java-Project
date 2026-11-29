package studio.kinetic.simulations;

public final class TrussSpan extends Experiment {
    public TrussSpan() {
        super("Truss span", "Structures", "Triangles brace a suspended frame. Compare its response with the flexible cable bridge.", 9.8);
    }
    @Override void setup(World w) {
        for(int i=0;i<=8;i++) {
            World.Body lower=w.add(130+80*i,320,7,i==0||i==8,0);
            if(i>0) {
                World.Body upper=w.bodies.get(w.bodies.size()-2);
                World.Body last=w.bodies.get(w.bodies.size()-3);
                w.link(last,lower); w.link(upper,lower);
            }
            if(i<8) {
                World.Body peak=w.add(170+80*i,250,6,false,1);
                w.link(lower,peak);
                if(i>0) w.link(w.bodies.get(w.bodies.size()-3),peak);
            }
        }
    }
}
