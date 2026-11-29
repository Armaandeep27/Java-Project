package studio.kinetic.simulations;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class World {
    static final int WIDTH = 900, HEIGHT = 560;
    static final double DT = 1.0 / 120;
    public static final class Body {
        public double x,y,vx,vy,r;
        public double massScale=1;
        public final boolean pin;
        public final int color;
        public final ArrayDeque<Point> trail = new ArrayDeque<>();
        Body(double x,double y,double r,boolean pin,int color) {
            this.x=x; this.y=y; this.r=r; this.pin=pin; this.color=color;
        }
    }
    public record Point(double x,double y) {}
    public record Link(Body a, Body b, double length) {}
    public final List<Body> bodies = new ArrayList<>();
    public final List<Link> links = new ArrayList<>();
    public Experiment scene;
    public double gravity, time;
    public double pretension, stiffness, restitution, frequency, drag, wind, load;
    private final List<Body> contactOrder=new ArrayList<>();
    int steps;
    public Body held;
    public boolean trails;

    Body add(double x,double y,double r,boolean pin,int color) {
        Body b=new Body(x,y,r,pin,color); bodies.add(b); return b;
    }
    void link(Body a, Body b) { links.add(new Link(a,b,Math.hypot(a.x-b.x,a.y-b.y))); }
    public void reset(Experiment experiment) {
        scene=experiment; bodies.clear(); links.clear(); springs.clear(); held=null; time=0; steps=0;
        gravity=experiment.gravity(); pretension=1; stiffness=1; restitution=experiment instanceof GasBox?1:.92; frequency=.65; drag=1; wind=0; load=1; experiment.setup(this);
        contactOrder.clear();contactOrder.addAll(bodies);
    }
    record Spring(Body a, Body b, double rest, double stiffness,double initialExtension) {}
    final List<Spring> springs=new ArrayList<>();
    public List<Link> visibleLinks() {
        if(springs.isEmpty()) return links;
        List<Link> lines=new ArrayList<>(links);
        for(Spring s:springs) lines.add(new Link(s.a,s.b,s.rest));
        return lines;
    }
    void spring(Body a,Body b,double rest,double k) {
        springs.add(new Spring(a,b,rest,k,Math.hypot(b.x-a.x,b.y-a.y)-rest));
    }
    public boolean hasSprings() { return !springs.isEmpty(); }
    public Link pendulum(int bodyIndex) { return links.get(bodyIndex/2); }
    public void resizePendulum(int bodyIndex,double length) {
        Link link=pendulum(bodyIndex); Body a=link.a,b=link.b;
        double angle=Math.atan2(b.x-a.x,b.y-a.y);
        move(b,a.x+length*Math.sin(angle),a.y+length*Math.cos(angle));
        links.set(bodyIndex/2,new Link(a,b,Math.max(1,Math.hypot(b.x-a.x,b.y-a.y))));
    }
    public double pendulumTension(int bodyIndex) {
        Link l=pendulum(bodyIndex); Body b=l.b;
        double dx=b.x-l.a.x,dy=b.y-l.a.y,d=Math.max(1,Math.hypot(dx,dy));
        double tangent=(b.vx*dy-b.vy*dx)/d;
        return Math.max(0,b.massScale*(gravity*dy/d+tangent*tangent/(32*d)));
    }
    boolean mobile(Body b) { return !b.pin && b!=held; }
    private double inverseMass(Body b) { double loadFactor=(scene instanceof CableBridge || scene instanceof TrussSpan) && b==bodies.get(bodies.size()/2)?load:1;
        return mobile(b)?1/(b.massScale*loadFactor):0; }
    public void move(Body b,double x,double y) {
        b.x=Math.max(b.r,Math.min(WIDTH-b.r,x)); b.y=Math.max(b.r,Math.min(HEIGHT-b.r,y));
        b.vx=b.vy=0; b.trail.clear();
    }
    public void tick() {
        time+=DT; steps++;
        for(Spring s:springs) {
            double dx=s.b.x-s.a.x,dy=s.b.y-s.a.y,d=Math.max(.001,Math.hypot(dx,dy));
            double rest=s.rest-(pretension-1)*s.initialExtension;
            double gain=(d-rest)*s.stiffness*stiffness*DT/d;
            double aGain=gain*inverseMass(s.a), bGain=gain*inverseMass(s.b);
            s.a.vx+=dx*aGain; s.a.vy+=dy*aGain;
            s.b.vx-=dx*bGain; s.b.vy-=dy*bGain;
        }
        for(Body b:bodies) if(mobile(b)) scene.accelerate(this,b);
        for(Body b:bodies) if(mobile(b)) {
            b.x+=b.vx*DT; b.y+=b.vy*DT;
        }
        for(int pass=0;pass<8;pass++) for(Link l:links) {
            Body a=l.a,b=l.b;
            double dx=b.x-a.x,dy=b.y-a.y,d=Math.hypot(dx,dy);
            double wa=inverseMass(a), wb=inverseMass(b), weights=wa+wb;
            if(weights==0 || d<1e-8) continue;
            double correction=(d-l.length)/(d*weights);
            if(wa>0) correct(a,dx*correction*wa,dy*correction*wa);
            if(wb>0) correct(b,-dx*correction*wb,-dy*correction*wb);
        }
        if(!scene.group.equals("Astronomy"))resolveBodyContacts();
        for(Body b:bodies) {
            if(mobile(b)) {
                if(b.x<b.r || b.x>WIDTH-b.r) {
                    b.vx=(b.x<b.r?1:-1)*Math.abs(b.vx)*(scene.collisions()?restitution:.88); b.x=Math.max(b.r,Math.min(WIDTH-b.r,b.x));
                }
                if(b.y<b.r || b.y>HEIGHT-b.r) {
                    b.vy=(b.y<b.r?1:-1)*Math.abs(b.vy)*(scene.collisions()?restitution:.88); b.y=Math.max(b.r,Math.min(HEIGHT-b.r,b.y));
                }
                if(!links.isEmpty()) { b.vx*=0.9996; b.vy*=0.9996; }
            }
            if(trails && steps%4==0 && !b.pin) {
                b.trail.add(new Point(b.x,b.y));
                if(b.trail.size()>85) b.trail.removeFirst();
            }
        }
    }
    private void correct(Body b,double dx,double dy) { b.x+=dx; b.y+=dy; b.vx+=dx/DT; b.vy+=dy/DT; }
    private void resolveBodyContacts(){
        // Sweep in horizontal order; the original body list remains in selector order.
        contactOrder.sort((a,b)->Double.compare(a.x-a.r,b.x-b.r));
        for(int i=0;i<contactOrder.size();i++){
            Body a=contactOrder.get(i);
            for(int j=i+1;j<contactOrder.size();j++){
                Body b=contactOrder.get(j);
                if(b.x-b.r>a.x+a.r)break;
                if(Math.abs(a.y-b.y)<=a.r+b.r)collide(a,b);
            }
        }
    }
    private void collide(Body a,Body b) {
        double dx=b.x-a.x,dy=b.y-a.y,d=Math.hypot(dx,dy), overlap=a.r+b.r-d;
        if(overlap<=0) return;
        double nx=d>0?dx/d:1,ny=d>0?dy/d:0;
        double wa=inverseMass(a)/(a.r*a.r),wb=inverseMass(b)/(b.r*b.r),sum=wa+wb;
        if(sum==0) return;
        a.x-=nx*overlap*wa/sum; a.y-=ny*overlap*wa/sum;
        b.x+=nx*overlap*wb/sum; b.y+=ny*overlap*wb/sum;
        double speed=(b.vx-a.vx)*nx+(b.vy-a.vy)*ny;
        if(speed>=0) return;
        double impulse=-(1+restitution)*speed/sum;
        a.vx-=impulse*wa*nx; a.vy-=impulse*wa*ny;
        b.vx+=impulse*wb*nx; b.vy+=impulse*wb*ny;
    }
}
