// Run after mvn package with: node src/test/browser/mechanics.cjs
const assert = require('node:assert/strict');
const path = require('node:path');
global.window = global;
global.document = { getElementById: () => null };
require(path.resolve('target/fulcrum-classes/web/motion.js')).main();
const simulate = (parts, gravity, ticks) => {
  for (let i = 0; i < ticks; i++) window.fulcrumEngine.step(parts, gravity, 1 / 120);
};
const pendulum = (x, release) => ({type:'pendulum', x, y:110, length:150, mass:1, release});
const sphere = (x,y,vx=0) => ({type:'sphere', x,y,vx,vy:0,radius:10,mass:1,friction:.2});
const platform = (x,y) => ({type:'platform', x,y,width:160,height:12,angle:0,friction:.3});

// Only the middle of the arm is in the projectile's path.
const arm = pendulum(450,0), projectile = sphere(405,180,180);
simulate([arm,projectile],0,45);
assert(arm.theta > .08 && projectile.vx < 170,'Mid-arm impact must transfer momentum about the pivot');

const first=pendulum(390,-40),second=pendulum(460,0);
simulate([first,second],9.8,150);
assert(Math.abs(second.theta)>.05,'Contact must set the second pendulum swinging');

const anchor=sphere(410,220);anchor.fixed=true;
const ball=sphere(350,220,300);
simulate([ball,anchor],0,50);
assert.equal(anchor.x,410);assert(ball.vx<0,'Fixed bodies should reflect impacts');

const spring={type:'spring',x:420,y:90,length:100,extension:0,stiffness:2,mass:8};
simulate([spring,platform(420,290)],9.8,360);
assert(Math.abs(90+100+spring.displacement+24-284)<.5,'Spring weight should rest on the platform');

const pulley={type:'pulley',x:500,y:80,length:140,mass:6,countermass:1};
simulate([pulley,platform(535,306)],9.8,360);
assert(Math.abs(80+140+pulley.travel+24-300)<.5,'Pulley load should stop on the platform');

const block=y=>({type:'block',x:250,y,width:48,height:32,mass:2,vx:0,vy:0,friction:.4,angle:0});
const stack=[block(300),block(240),block(180)];
simulate([...stack,platform(250,395)],9.8,720);
assert(Math.abs(stack[0].y-stack[1].y-32)<.5 && Math.abs(stack[1].y-stack[2].y-32)<.5,'Stack should settle without sinking');
console.log('Passed arm, pendulum pair, fixed body, spring, pulley and stack collision checks.');
const ramp={type:'ramp',x:400,y:300,width:240,height:120,angle:0,friction:.2};
const embedded=sphere(400,306);
simulate([ramp,embedded],0,1);
const distanceAboveFace=(300-(embedded.x-400)/2-embedded.y)/Math.sqrt(1.25);
assert(distanceAboveFace>=embedded.radius-.001,'An overlapping sphere must exit through the nearby ramp face');
console.log('Passed nearest ramp face contact check.');
for(const [offset,sign] of [[0,0],[-88,-1],[88,1]]){
  const box=block(210);box.x=250+offset;
  simulate([box,platform(250,300)],9.8,90);
  if(sign)assert(box.angle*sign>10,'An overhanging box should tip toward its unsupported side');
  else assert(Math.abs(box.angle)<.1,'A centered landing should remain level');
}
console.log('Passed centered landing and both ledge tipping directions.');
for(const type of ['cart','weight']){
  for(const sign of [-1,0,1]){
    const body={...block(210),type,x:250+88*sign};
    simulate([body,platform(250,300)],9.8,sign?90:480);
    assert(sign?body.angle*sign>10:Math.abs(body.angle)<1,type+' landing angle '+body.angle);
  }
}
const cap={id:'c',type:'capacitor',capacitance:100}, source={id:'v',type:'battery',voltage:10};
const load={id:'r',type:'resistor',resistance:9.8};
const wire=(from,fromPort,to,toPort)=>({type:'wire',from,fromPort,to,toPort});
const circuit=[cap,source,load,wire('v','A','r','A'),wire('r','B','c','A'),wire('c','B','v','B')];
simulate(circuit,0,120);
assert(Math.abs(cap.drop-6.32)<.04,'RC charging voltage '+cap.drop);
source.voltage=0;
simulate(circuit,0,120);
assert(Math.abs(cap.drop-2.33)<.04,'RC discharge voltage '+cap.drop);
console.log('Passed cart and weight landings and capacitor charging and discharge.');
