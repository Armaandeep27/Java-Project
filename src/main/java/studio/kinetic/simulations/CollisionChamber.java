package studio.kinetic.simulations;

public final class CollisionChamber extends Experiment {
    public CollisionChamber() {
        super("Collision chamber", "Mechanics", "Discs collide and exchange momentum. Set gravity to zero to keep them moving around the chamber.", 9.8);
    }
    @Override void setup(World w) {
        for(int i=0;i<12;i++) {
            World.Body b=w.add(155+i%6*105,130+i/6*110,16+i*7%18,false,i%3);
            b.vx=Math.cos(i*2.2)*90; b.vy=Math.sin(i)*65;
        }
    }
    @Override boolean collisions() { return true; }
}
