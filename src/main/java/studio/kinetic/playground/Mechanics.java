package studio.kinetic.playground;

import java.util.*;
import org.teavm.jso.core.JSArrayReader;
import static studio.kinetic.playground.BenchEngine.*;

final class Mechanics {
    private static final double PIXELS_PER_METRE=48;
    static void step(JSArrayReader<Part> parts,double gravity,double dt){
        // A moving body advances at most a few pixels between contact solves at normal classroom speeds.
        for(int sub=0;sub<2;sub++)advance(parts,gravity,dt/2);
    }
    private static void advance(JSArrayReader<Part> parts,double gravity,double dt){
        List<ContactBody> moving=new ArrayList<>(),supports=new ArrayList<>();
        double g=gravity*PIXELS_PER_METRE;
        for(int i=0;i<parts.getLength();i++){
            Part p=parts.get(i);
            switch(p.getType()){
                case "block","cart","weight","sphere" -> {
                    if(p.isFixed()){set(p,"vx",0);set(p,"vy",0);supports.add(new ContactBody(p,Mode.FIXED));if(p.getType().equals("cart")){supports.add(new ContactBody(p,Mode.LEFT_WHEEL));supports.add(new ContactBody(p,Mode.RIGHT_WHEEL));}continue;}
                    double vy=get(p,"vy")+g*dt;set(p,"vy",vy);
                    if(rotates(p))set(p,"angle",get(p,"angle")+Math.toDegrees(get(p,"spin")*dt));
                    set(p,"x",get(p,"x")+get(p,"vx")*dt);set(p,"y",get(p,"y")+vy*dt);
                    moving.add(new ContactBody(p,Mode.FREE));
                    if(p.getType().equals("cart")){
                        moving.add(new ContactBody(p,Mode.LEFT_WHEEL));moving.add(new ContactBody(p,Mode.RIGHT_WHEEL));
                    }
                }
                case "wall","ramp","platform" -> supports.add(new ContactBody(p,Mode.FIXED));
                case "pendulum" -> {
                    double theta=number(p,"theta",Math.toRadians(get(p,"release")));
                    double omega=get(p,"omega")-g*Math.sin(theta)*dt/get(p,"length");
                    set(p,"omega",omega);set(p,"theta",theta+omega*dt);
                    moving.add(new ContactBody(p,Mode.BOB));moving.add(new ContactBody(p,Mode.ROD));supports.add(new ContactBody(p,Mode.MOUNT));
                }
                case "spring" -> {
                    double stretch=number(p,"displacement",get(p,"extension")),rate=get(p,"rate");
                    rate+=(g-get(p,"stiffness")*stretch/get(p,"mass")-.15*rate)*dt;
                    set(p,"rate",rate);set(p,"displacement",stretch+rate*dt);
                    moving.add(new ContactBody(p,Mode.SPRING));moving.add(new ContactBody(p,Mode.COIL));supports.add(new ContactBody(p,Mode.MOUNT));
                }
                case "pulley" -> {
                    double m=get(p,"mass"),n=get(p,"countermass"),limit=get(p,"length")-12;
                    double rate=get(p,"rate")+g*(m-n)/(m+n)*dt,travel=get(p,"travel")+rate*dt;
                    if(Math.abs(travel)>limit){travel=Math.copySign(limit,travel);rate=0;}
                    set(p,"travel",travel);set(p,"rate",rate);
                    moving.add(new ContactBody(p,Mode.LEFT_LOAD));moving.add(new ContactBody(p,Mode.RIGHT_LOAD));
                    moving.add(new ContactBody(p,Mode.LEFT_CABLE));moving.add(new ContactBody(p,Mode.RIGHT_CABLE));supports.add(new ContactBody(p,Mode.SHEAVE));supports.add(new ContactBody(p,Mode.MOUNT));
                }
                case "motor" -> set(p,"phase",(get(p,"phase")+get(p,"current")*dt*12)%(2*Math.PI));
            }
        }
        for(int pass=0;pass<5;pass++){
            boolean touched=false;
            for(int i=0;i<moving.size();i++){
                ContactBody a=moving.get(i);
                for(ContactBody b:supports)touched|=contact(a,b);
                for(int j=i+1;j<moving.size();j++)touched|=contact(a,moving.get(j));
                touched|=bounds(a,dt);
            }
            if(!touched)break;
        }
    }
    private enum Mode { FREE,FIXED,BOB,SPRING,LEFT_LOAD,RIGHT_LOAD,LEFT_WHEEL,RIGHT_WHEEL,ROD,COIL,LEFT_CABLE,RIGHT_CABLE,MOUNT,SHEAVE }
    private static boolean rotates(Part p){return p.getType().equals("block")||p.getType().equals("weight")||p.getType().equals("cart");}
    private record ContactBody(Part p,Mode mode,double fraction,Vec arm){
        ContactBody(Part p,Mode mode){this(p,mode,1,new Vec(0,0));}
        boolean rigid(){return (mode==Mode.FREE||wheel())&&!fixed()&&rotates(p);}
        double inverseInertia(){double w=get(p,"width"),h=get(p,"height");return 12/(mass()*(w*w+h*h));}
        private boolean fixed(){return mode==Mode.FIXED||mode==Mode.MOUNT||mode==Mode.SHEAVE||(wheel()&&p.isFixed());}
        private boolean segment(){return mode==Mode.ROD||mode==Mode.COIL||mode==Mode.LEFT_CABLE||mode==Mode.RIGHT_CABLE;}
        private boolean angular(){return mode==Mode.BOB||mode==Mode.ROD;}
        Vec start(){Vec c=position(p);return pulley()?new Vec(c.x()+sign()*20,c.y()+20):c;}
        Vec span(){
            double l=get(p,"length");
            if(angular()){double t=get(p,"theta");return new Vec(l*Math.sin(t),l*Math.cos(t));}
            return new Vec(0,pulley()?l+sign()*get(p,"travel")-20:l+get(p,"displacement"));
        }
        ContactBody atContact(Vec point){
            if(rigid())return new ContactBody(p,mode,1,point.minus(position(p)));
            if(!segment())return this;
            Vec v=span();double t=point.minus(start()).dot(v)/Math.max(.001,v.dot(v));
            return new ContactBody(p,mode,Math.max(0,Math.min(1,t)),arm);
        }
        private boolean pulley(){return mode==Mode.LEFT_LOAD || mode==Mode.RIGHT_LOAD||mode==Mode.LEFT_CABLE||mode==Mode.RIGHT_CABLE;}
        private boolean wheel(){return mode==Mode.LEFT_WHEEL || mode==Mode.RIGHT_WHEEL;}
        private boolean constrained(){return angular()||mode==Mode.SPRING||mode==Mode.COIL||pulley();}
        private double sign(){return mode==Mode.LEFT_LOAD||mode==Mode.LEFT_WHEEL||mode==Mode.LEFT_CABLE?-1:1;}
        Vec center(){
            Vec pivot=position(p);double l=get(p,"length");
            if(segment())return start().plus(span(),.5);
            if(mode==Mode.SHEAVE)return new Vec(pivot.x(),pivot.y()+20);
            if(mode==Mode.BOB){double t=get(p,"theta");return pivot.plus(new Vec(Math.sin(t),Math.cos(t)),l);}
            if(mode==Mode.SPRING)return pivot.plus(new Vec(0,1),l+get(p,"displacement")+12);
            if(pulley())return new Vec(pivot.x()+sign()*20,pivot.y()+l+sign()*get(p,"travel")+12);
            if(wheel())return pivot.plus(new Vec(sign()*get(p,"width")*.32,get(p,"height")*.5).rotate(Math.toRadians(get(p,"angle"))),1);
            return pivot;
        }
        double radius(){
            if(mode==Mode.BOB)return 12+Math.sqrt(get(p,"mass"))*3;
            if(mode==Mode.SHEAVE)return 20;
            if(wheel())return 8;
            return p.getType().equals("sphere")?get(p,"radius"):0;
        }
        double reach(){if(mode==Mode.MOUNT)return 21;if(segment()){Vec v=span();return Math.hypot(v.x(),v.y())/2+10;}double r=radius();return r>0?r:constrained()?20:Math.hypot(get(p,"width"),get(p,"height"))/2;}
        Vec[] shape(){
            if(radius()>0)return new Vec[0];
            if(segment()){
                Vec a=start(),v=span(),b=a.plus(v,1),n=v.normal().perpendicular();
                double width=mode==Mode.COIL?8:1;
                return new Vec[]{a.plus(n,width),b.plus(n,width),b.plus(n,-width),a.plus(n,-width)};
            }
            if(mode==Mode.MOUNT){Vec c=center();return new Vec[]{new Vec(c.x()-19,c.y()-5),new Vec(c.x()+19,c.y()-5),new Vec(c.x()+19,c.y()+4),new Vec(c.x()-19,c.y()+4)};}
            if(!constrained())return vertices(p);
            Vec c=center();double w=mode==Mode.SPRING?14:12;
            return new Vec[]{new Vec(c.x()-w,c.y()-12),new Vec(c.x()+w,c.y()-12),new Vec(c.x()+w,c.y()+12),new Vec(c.x()-w,c.y()+12)};
        }
        Vec direction(){
            if(angular()){double t=get(p,"theta");return new Vec(fraction*Math.cos(t),-fraction*Math.sin(t));}
            return new Vec(0,fraction*(pulley()?sign():1));
        }
        double mass(){return get(p,"mass")+(pulley()?get(p,"countermass"):0);}
        double mobility(Vec n){
            if(fixed())return 0;
            if(rigid()){double lever=arm.cross(n);return 1/mass()+lever*lever*inverseInertia();}
            double projection=constrained()?direction().dot(n):1;
            return projection*projection/mass();
        }
        Vec velocity(){
            if(fixed())return new Vec(0,0);
            if(rigid())return new Vec(get(p,"vx"),get(p,"vy")).plus(arm.perpendicular(),get(p,"spin"));
            if(!constrained())return new Vec(get(p,"vx"),get(p,"vy"));
            return new Vec(0,0).plus(direction(),angular()?get(p,"omega")*get(p,"length"):get(p,"rate"));
        }
        void push(Vec axis,double magnitude,boolean speed){
            if(fixed())return;
            double change=magnitude/mass();
            if(rigid()){
                double rotation=arm.cross(axis)*magnitude*inverseInertia();
                if(speed)set(p,"spin",get(p,"spin")+rotation);
                else set(p,"angle",get(p,"angle")+Math.toDegrees(rotation));
            }
            if(!constrained()){if(speed)accelerate(p,axis,change);else move(p,axis,change);return;}
            change*=direction().dot(axis);
            String key;
            if(angular()){change/=get(p,"length");if(!speed)change=Math.max(-.15,Math.min(.15,change));key=speed?"omega":"theta";}
            else key=speed?"rate":pulley()?"travel":"displacement";
            double value=get(p,key)+change;
            if(!speed&&pulley()){double limit=get(p,"length")-12;value=Math.max(-limit,Math.min(limit,value));}
            set(p,key,value);
        }
    }
    static Vec[] vertices(Part p){
        if(p.getType().equals("sphere"))return new Vec[0];
        double w=get(p,"width")/2,h=get(p,"height")/2,angle=Math.toRadians(get(p,"angle"));
        Vec[] v=p.getType().equals("ramp")?new Vec[]{new Vec(-w,h),new Vec(w,-h),new Vec(w,h)}:
            new Vec[]{new Vec(-w,-h),new Vec(w,-h),new Vec(w,h),new Vec(-w,h)};
        Vec center=position(p);for(int i=0;i<v.length;i++)v[i]=center.plus(v[i].rotate(angle),1);return v;
    }
    private record Interval(double low,double high){}
    private static Interval extent(ContactBody p,Vec[] v,Vec axis){
        if(v.length==0){double center=p.center().dot(axis),r=p.radius();return new Interval(center-r,center+r);}
        double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
        for(Vec point:v){double d=point.dot(axis);lo=Math.min(lo,d);hi=Math.max(hi,d);}return new Interval(lo,hi);
    }
    private static boolean bounds(ContactBody body,double dt){
        boolean touched=false;
        for(int axis=0;axis<2;axis++){
            Vec n=axis==0?new Vec(1,0):new Vec(0,1);
            Interval e=extent(body,body.shape(),n);double limit=axis==0?960:600;
            if(e.low>=0&&e.high<=limit)continue;
            if(body.rigid()){
                Vec outward=e.low<0?new Vec(-n.x(),-n.y()):n;
                Interval face=support(body,body.shape(),outward);
                Vec t=outward.perpendicular();
                double along=Math.max(face.low,Math.min(face.high,body.center().dot(t)));
                body=body.atContact(new Vec(0,0).plus(outward,e.low<0?-e.low:e.high).plus(t,along));
            }
            double w=body.mobility(n);if(w<1e-6)continue;
            double correction=e.low<0?-e.low:limit-e.high,speed=body.velocity().dot(n);
            if(speed*correction<0)body.push(n,-1.24*speed/w,true);
            body.push(n,correction/w,false);touched=true;
            if(axis==1&&!body.constrained())set(body.p,"vx",get(body.p,"vx")*Math.exp(-get(body.p,"friction")*10*dt));
        }
        return touched;
    }
    // Tangential span of the touching corner or face.
    private static Interval support(ContactBody body,Vec[] shape,Vec n){
        Vec t=n.perpendicular();
        if(shape.length==0){double x=body.center().dot(t);return new Interval(x,x);}
        double edge=extent(body,shape,n).high,lo=Double.POSITIVE_INFINITY,hi=-lo;
        for(Vec p:shape)if(p.dot(n)>=edge-.12){lo=Math.min(lo,p.dot(t));hi=Math.max(hi,p.dot(t));}
        return new Interval(lo,hi);
    }
    private static void axes(Vec[] v,List<Vec> list){
        for(int i=0;i<v.length;i++)list.add(v[(i+1)%v.length].minus(v[i]).perpendicular().normal());
    }
    private static boolean contact(ContactBody a,ContactBody b){
        if(a.p==b.p)return false;
        Vec ca=a.center(),cb=b.center();
        double ra=a.reach(),rb=b.reach();
        Vec centers=cb.minus(ca);if(centers.dot(centers)>(ra+rb)*(ra+rb))return false;
        Vec[] va=a.shape(),vb=b.shape();List<Vec> directions=new ArrayList<>();axes(va,directions);axes(vb,directions);
        if(va.length==0||vb.length==0){
            Vec c=va.length==0?ca:cb,nearest=va.length+vb.length==0?cb:null;double best=Double.POSITIVE_INFINITY;
            for(Vec v:va.length==0?vb:va){Vec delta=v.minus(c);double dist=delta.dot(delta);if(dist<best){best=dist;nearest=v;}}
            directions.add(nearest.minus(c).normal());
        }
        double depth=Double.POSITIVE_INFINITY;Vec normal=null;
        for(Vec axis:directions){
            Interval pa=extent(a,va,axis),pb=extent(b,vb,axis);double overlap=Math.min(pa.high-pb.low,pb.high-pa.low);
            if(overlap<=.00001)return false;
            if(overlap<depth){depth=overlap;normal=pb.high-pa.low<pa.high-pb.low?new Vec(-axis.x(),-axis.y()):axis;}
        }
        Vec contactPoint=cb;
        if(a.segment()&&b.segment()){
            Vec sa=a.span(),sb=b.span();double den=sa.cross(sb);
            if(Math.abs(den)>1e-8)contactPoint=a.start().plus(sa,b.start().minus(a.start()).cross(sb)/den);
        }
        if(a.rigid()||b.rigid()){
            Vec opposite=new Vec(-normal.x(),-normal.y()),t=normal.perpendicular();
            Interval fa=support(a,va,normal),fb=support(b,vb,opposite);
            double lo=Math.max(fa.low,-fb.high),hi=Math.min(fa.high,-fb.low);
            double balance=(b.fixed()?ca:a.fixed()?cb:ca.plus(centers,.5)).dot(t);
            double along=lo<=hi?Math.max(lo,Math.min(hi,balance)):(lo+hi)/2;
            double side=(extent(a,va,normal).high+extent(b,vb,normal).low)/2;
            contactPoint=new Vec(0,0).plus(normal,side).plus(t,along);
            a=a.atContact(contactPoint);b=b.atContact(contactPoint);
        }else{a=a.atContact(contactPoint);b=b.atContact(a.segment()?contactPoint:ca);}
        double sum=a.mobility(normal)+b.mobility(normal);if(sum<1e-6)return false;
        Vec relative=b.velocity().minus(a.velocity());double speed=relative.dot(normal);
        if(speed<0){
            double impulse=-1.24*speed/sum;
            a.push(normal,-impulse,true);b.push(normal,impulse,true);
            Vec t=normal.perpendicular();double wt=a.mobility(t)+b.mobility(t);
            if(wt>1e-6){
                double limit=impulse*Math.sqrt(number(a.p,"friction",.2)*number(b.p,"friction",.2));
                double friction=Math.max(-limit,Math.min(limit,-b.velocity().minus(a.velocity()).dot(t)/wt));
                a.push(t,-friction,true);b.push(t,friction,true);
            }
        }
        a.push(normal,-depth/sum,false);b.push(normal,depth/sum,false);return true;
    }
    private static void move(Part p,Vec n,double d){set(p,"x",get(p,"x")+n.x()*d);set(p,"y",get(p,"y")+n.y()*d);}
    private static void accelerate(Part p,Vec n,double d){set(p,"vx",get(p,"vx")+n.x()*d);set(p,"vy",get(p,"vy")+n.y()*d);}
}
