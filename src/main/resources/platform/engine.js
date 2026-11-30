// Canvas coordinates and glyph geometry. Physical models are implemented in Java.
export const W=960,H=600;
export const electric=new Set(['battery','capacitor','resistor','switch','bulb','led','motor']);
export const step=(scene,dt)=>window.fulcrumEngine.step(scene.objects,scene.gravity,dt);
export const solveCircuit=objects=>window.fulcrumEngine.solveCircuit(objects);
export const trace=objects=>window.fulcrumEngine.trace(objects);
export function terminal(o,p){return {x:o.x+(p==='A'?-42:42),y:o.y}}
export function polygon(o){
  const w=o.width/2,h=o.height/2;
  let vertices=o.type==='ramp'?[[-w,h],[w,-h],[w,h]]:[[-w,-h],[w,-h],[w,h],[-w,h]];
  if(o.type==='prism')vertices=Array.from({length:3},(_,i)=>[o.radius*Math.cos(i*2*Math.PI/3-Math.PI/2),o.radius*Math.sin(i*2*Math.PI/3-Math.PI/2)]);
  const a=(o.angle||0)*Math.PI/180;
  return vertices.map(([x,y])=>({x:o.x+x*Math.cos(a)-y*Math.sin(a),y:o.y+x*Math.sin(a)+y*Math.cos(a)}));
}
