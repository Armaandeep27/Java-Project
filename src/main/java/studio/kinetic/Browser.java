package studio.kinetic;

import org.teavm.jso.JSProperty;
import org.teavm.jso.browser.Window;
import org.teavm.jso.canvas.CanvasRenderingContext2D;
import org.teavm.jso.dom.events.*;
import org.teavm.jso.dom.html.*;
import studio.kinetic.simulations.*;

public final class Browser {
    interface Pointer extends MouseEvent { @JSProperty int getPointerId(); }
    interface Capture extends org.teavm.jso.JSObject { void setPointerCapture(int id); }
    private final HTMLDocument doc=HTMLDocument.current();
    private final HTMLCanvasElement canvas=el("stage").cast();
    private final CanvasRenderingContext2D c=canvas.getContext("2d").cast();
    private final HTMLSelectElement objects=el("body").cast(), speed=el("speed").cast();
    private final HTMLInputElement x=input("x"),y=input("y"),g=input("g"),range=input("gravityRange");
    private final World w=new World();
    private final Experiment scene=Experiment.ALL.get(Integer.parseInt(canvas.getAttribute("data-scene")));
    private static final String[] INK={"#e5ebcf","#96cfd0","#f39966"};
    private boolean running=true, grid=true;
    private int pointer=-1;
    private double dx,dy,last,carry;
    public static void main(String[] args) {
        if(HTMLDocument.current().getElementById("stage")==null) studio.kinetic.playground.BenchEngine.install();
        else new Browser().start();
    }
    private HTMLElement el(String id) { return doc.getElementById(id); }
    private HTMLInputElement input(String id) { return el(id).cast(); }
    private void start() {
        reset();
        bindApparatus();
        objects.addEventListener("change",e->massControl());
        input("mass").addEventListener("input",e->{
            selected().massScale=numeric(input("mass")); massControl();
        });
        canvas.addEventListener("pointerdown",(Pointer e)->press(e));
        canvas.addEventListener("pointermove",(Pointer e)->drag(e));
        for(String type:new String[]{"pointerup","pointercancel","lostpointercapture"})
            canvas.addEventListener(type,(Pointer e)->{ if(e.getPointerId()==pointer) release(); });
        Window.current().addEventListener("blur",e->release());
        el("play").addEventListener("click",e->{running=!running; playback();});
        el("step").addEventListener("click",e->{if(!running) w.tick();});
        el("reset").addEventListener("click",e->reset());
        x.addEventListener("change",e->edit(x,true)); y.addEventListener("change",e->edit(y,false));
        x.addEventListener("keydown",(KeyboardEvent e)->{if("Enter".equals(e.getKey())) x.blur();});
        y.addEventListener("keydown",(KeyboardEvent e)->{if("Enter".equals(e.getKey())) y.blur();});
        g.addEventListener("input",e->gravity(g)); range.addEventListener("input",e->gravity(range));
        el("grid").addEventListener("change",e->grid=input("grid").isChecked());
        el("trails").addEventListener("change",e->{
            w.trails=input("trails").isChecked();
            for(World.Body b:w.bodies) b.trail.clear();
        });
        Window.requestAnimationFrame(this::frame);
    }
    private static final String[] CONTROLS={"stiffness","pretension","frequency","drag","restitution","load","wind","length"};
    private void bindApparatus() {
        for(String id:CONTROLS) if(el(id)!=null) input(id).addEventListener("input",e->{
            double v=numeric(input(id));
            switch(id) {
                case "stiffness" -> w.stiffness=v;
                case "pretension" -> w.pretension=v;
                case "frequency" -> w.frequency=v;
                case "drag" -> w.drag=v;
                case "restitution" -> w.restitution=v;
                case "load" -> w.load=v;
                case "wind" -> w.wind=v;
                case "length" -> w.resizePendulum(objects.getSelectedIndex(),v);
            }
            syncApparatus();
        });
    }
    private void syncApparatus() {
        for(String id:CONTROLS) if(el(id)!=null) {
            double value=switch(id) {
                case "stiffness" -> w.stiffness;
                case "pretension" -> w.pretension;
                case "frequency" -> w.frequency;
                case "drag" -> w.drag;
                case "restitution" -> w.restitution;
                case "load" -> w.load;
                case "wind" -> w.wind;
                default -> Math.round(w.pendulum(objects.getSelectedIndex()).length());
            };
            input(id).setValue(""+value);
            el(id+"Value").setInnerText(input(id).getValue());
        }
    }
    private void gravity(HTMLInputElement field) {
        double value=numeric(field);
        if(Double.isFinite(value) && value>=-20 && value<=20) {
            w.gravity=value; (field==g?range:g).setValue(field.getValue());
        }
    }
    private void reset() {
        release(); w.reset(scene); w.trails=input("trails").isChecked(); carry=0;
        g.setValue(""+w.gravity); range.setValue(g.getValue());
        objects.setSelectedIndex(0); massControl();
        playback();
    }
    private void playback() {
        el("play").setInnerText(running?"Pause":"Play"); el("state").setInnerText(running?"Running":"Paused");
        if(running) el("step").setAttribute("disabled",""); else el("step").removeAttribute("disabled");
    }
    private World.Body selected() { return w.bodies.get(objects.getSelectedIndex()); }
    private void massControl() {
        syncApparatus();
        World.Body b=selected();
        String reason="";
        if(scene instanceof OrbitalMotion) {
            if(!b.pin) reason="Select the star to change its gravitational pull.";
        } else if(b.pin) reason="This anchor is fixed. Select a moving body.";
        
        else if(scene instanceof AirResistance && b.color==0) reason="Choose a sphere with drag to see a mass effect.";
        input("mass").setDisabled(!reason.isEmpty());
        input("mass").setValue(""+b.massScale);
        el("massValue").setInnerText(b.massScale+"×");
        el("massHint").setInnerText(reason.isEmpty()?"Relative to this object’s starting mass.":reason);
    }
    private void edit(HTMLInputElement field,boolean horizontal) {
        double value=numeric(field);
        if(Double.isFinite(value)) {
            World.Body b=selected();
            w.move(b,horizontal?value:b.x,horizontal?b.y:value);
        }
    }
    private static double numeric(HTMLInputElement field) {
        try { return Double.parseDouble(field.getValue()); }
        catch(NumberFormatException e) { return Double.NaN; }
    }
    private double px(Pointer e) { var r=canvas.getBoundingClientRect(); return (e.getClientX()-r.getLeft())*900d/r.getWidth(); }
    private double py(Pointer e) { var r=canvas.getBoundingClientRect(); return (e.getClientY()-r.getTop())*560d/r.getHeight(); }
    private void press(Pointer e) {
        if(pointer!=-1 || e.getButton()!=0) return;
        double mx=px(e),my=py(e),best=Double.MAX_VALUE; int index=-1;
        for(int i=0;i<w.bodies.size();i++) {
            World.Body b=w.bodies.get(i); double d=Math.hypot(b.x-mx,b.y-my);
            if(d<=Math.max(b.r+5,12*900d/canvas.getClientWidth()) && d<best) { index=i; best=d; }
        }
        if(index<0) return;
        e.preventDefault(); objects.setSelectedIndex(index); massControl(); w.held=selected();
        dx=w.held.x-mx; dy=w.held.y-my; pointer=e.getPointerId();
        canvas.<Capture>cast().setPointerCapture(pointer); w.move(w.held,w.held.x,w.held.y);
    }
    private void drag(Pointer e) {
        if(e.getPointerId()==pointer && w.held!=null) w.move(w.held,px(e)+dx,py(e)+dy);
    }
    private void release() { pointer=-1; w.held=null; }
    private void frame(double now) {
        double rate=switch(speed.getSelectedIndex()) {case 0->.25; case 1->.5; case 3->2; default->1;};
        if(running && last!=0) {
            carry+=Math.min(.08,(now-last)/1000)*rate;
            while(carry>=1d/120) {w.tick(); carry-=1d/120;}
        }
        last=now; draw();
        if(doc.getActiveElement()!=x) x.setValue(decimal(selected().x));
        if(doc.getActiveElement()!=y) y.setValue(decimal(selected().y));
        if(scene instanceof PendulumWave) el("tension").setInnerText(decimal(w.pendulumTension(objects.getSelectedIndex()))+" N");
        el("clock").setInnerText("t = "+decimal(w.time)+" s");
        Window.requestAnimationFrame(this::frame);
    }
    private static String decimal(double d) { return ""+(Math.round(d*10)/10d); }
    private void line(double x1,double y1,double x2,double y2) { c.beginPath(); c.moveTo(x1,y1); c.lineTo(x2,y2); c.stroke(); }
    private void circle(double x,double y,double r,boolean fill) { c.beginPath(); c.arc(x,y,r,0,Math.PI*2); if(fill)c.fill();else c.stroke(); }
    private void coil(World.Link link) {
        double x=link.a().x,y=link.a().y,dx=link.b().x-x,dy=link.b().y-y;
        double length=Math.max(1,Math.hypot(dx,dy));
        c.beginPath(); c.moveTo(x,y);
        for(int i=1;i<18;i++) {
            double offset=i%2==0?6:-6;
            c.lineTo(x+dx*i/18-dy*offset/length,y+dy*i/18+dx*offset/length);
        }
        c.lineTo(link.b().x,link.b().y); c.stroke();
    }
    private void draw() {
        boolean sky=scene.group.equals("Astronomy");
        c.setFillStyle(sky?"#182331":scene.group.equals("Structures")?"#283933":"#163033"); c.fillRect(0,0,900,560); c.setLineWidth(1);
        if(grid) {
            c.setStrokeStyle("#2b4547");
            for(int i=0;i<900;i+=50) line(i,.5,i,560);
            for(int i=0;i<560;i+=50) line(0,i,900,i);
            c.setFillStyle("#718883"); c.setFont("12px monospace");
            for(int i=100;i<900;i+=100) c.fillText(""+i,i+3,15);
            for(int i=100;i<560;i+=100) c.fillText(""+i,5,i-4);
        }
        if(scene instanceof OrbitalMotion && grid) {
            World.Body star=w.bodies.get(0); c.setStrokeStyle("#567474");
            for(int radius:new int[]{90,158,226}) circle(star.x,star.y,radius,false);
        }
        c.setLineWidth(2); c.setStrokeStyle("#9bbcb3");
        if(scene instanceof ClothMesh) {
            for(int row=0;row<7;row++) for(int col=0;col<12;col++) {
                int i=row*13+col;
                c.setFillStyle((row+col)%2==0?"#779591":"#94ada3");
                c.beginPath();
                for(int offset:new int[]{0,1,14,13}) {
                    World.Body b=w.bodies.get(i+offset);
                    if(offset==0)c.moveTo(b.x,b.y); else c.lineTo(b.x,b.y);
                }
                c.closePath(); c.fill();
            }
        }
        if(scene instanceof AirResistance && grid) {
            c.setStrokeStyle("#78958d");
            for(World.Body b:w.bodies) line(b.x,64,b.x,530);
        }
        for(World.Link l:w.visibleLinks()) {
            if(scene instanceof SpringMass || scene instanceof CoupledSprings) coil(l);
            else line(l.a().x,l.a().y,l.b().x,l.b().y);
        }
        for(int i=0;i<w.bodies.size();i++) {
            World.Body b=w.bodies.get(i); String color=INK[b.color];
            if(w.trails && !b.trail.isEmpty()) {
                c.setStrokeStyle(color); c.setGlobalAlpha(.48); c.beginPath(); boolean first=true;
                for(World.Point p:b.trail) {if(first)c.moveTo(p.x(),p.y());else c.lineTo(p.x(),p.y()); first=false;}
                c.lineTo(b.x,b.y); c.stroke(); c.setGlobalAlpha(1);
            }
            c.setFillStyle(color);
            if(b.pin && !(scene instanceof OrbitalMotion)) c.fillRect(b.x-b.r,b.y-b.r,b.r*2,b.r*2);
            else circle(b.x,b.y,b.r,true);
            if(i==objects.getSelectedIndex()) {
                c.setLineWidth(1.5); c.setStrokeStyle("#ffac78"); circle(b.x,b.y,b.r+6,false);
            }
            if(scene instanceof OrbitalMotion || scene instanceof AirResistance) {
                String name=scene instanceof AirResistance?new String[]{"No drag","Light drag","Heavy drag"}[i]:i==0?"Star":"S"+i;
                c.setFont("16px monospace"); c.setFillStyle("#e4ecdd"); c.fillText(name,Math.min(808,b.x+b.r+10),Math.max(30,b.y-12));
            }
        }
    }
}
