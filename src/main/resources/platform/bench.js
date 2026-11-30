import {W,H,electric,terminal,polygon,trace} from './engine.js';
const ink='#203d38', brass='#b8823d', paper='#fffdf5';
export const labels={capacitance:'Capacitance (mF)',vx:'Horizontal velocity (px/s)',vy:'Vertical velocity (px/s)',x:'X (px)',y:'Y (px)',angle:'Rotation (°)',release:'Release angle (°)',countermass:'Counterweight (kg)',focal:'Focal length (px)',index:'Refractive index',mass:'Mass (kg)',voltage:'Voltage (V)',resistance:'Resistance (Ω)',from:'First component',to:'Second component',fromPort:'First terminal',toPort:'Second terminal',extension:'Initial extension (px)',size:'Text size',stiffness:'Stiffness (N/m)',closed:'Switch closed'};
export const title=s=>s.charAt(0).toUpperCase()+s.slice(1);
export function make(schema,type,x,y){
  const o={id:crypto.randomUUID(),name:title(type),type};
  for(const f of schema.types[type].fields)o[f]=schema.ranges[f]?.[2]??({color:'#bc7042',from:'',to:'',fromPort:'A',toPort:'B',text:'Observation',closed:true}[f]);
  Object.assign(o,{x,y});
  if(type==='platform'||type==='wall')Object.assign(o,{width:type==='platform'?210:20,height:type==='platform'?18:180,color:'#5d7971'});
  if(type==='ramp')Object.assign(o,{width:200,height:80,color:'#85a69c'});
  if(type==='prism')Object.assign(o,{radius:62,color:'#a1cbd0'});
  if(type==='source')o.color='#d88a22';
  if(type==='label')o.color=ink;
  return o;
}
export function starter(schema,template='Mechanics'){
  const s={title:template==='Blank'?'Untitled experiment':template+' study',gravity:9.8,allowGravity:true,allowSwitch:true,grid:true,objects:[]};
  const put=(type,x,y,props={})=>{const o=Object.assign(make(schema,type,x,y),props);s.objects.push(o);return o};
  if(template==='Mechanics'){put('ramp',270,335,{width:310,height:130,angle:0});put('sphere',375,205);put('platform',490,438,{width:480});put('pendulum',690,100,{length:175});}
  if(template==='Electricity'){
    const battery=put('battery',330,180),sw=put('switch',635,180),bulb=put('bulb',635,390),res=put('resistor',330,390);
    for(const [a,p,b,q] of [[battery,'A',res,'A'],[res,'B',bulb,'A'],[bulb,'B',sw,'B'],[sw,'A',battery,'B']])put('wire',480,280,{from:a.id,fromPort:p,to:b.id,toPort:q,layer:0});
  }
  if(template==='Optics'){put('source',125,270);put('prism',485,285);put('mirror',750,375,{angle:32});}
  return s;
}
export function handles(o){
  const t=(o.angle||0)*Math.PI/180;
  const size=o.width?{x:o.width/2,y:o.height/2}:o.radius?{x:o.radius,y:0}:o.length?(['mirror','lens','pendulum','spring','pulley'].includes(o.type)?{x:0,y:o.length/(['mirror','lens'].includes(o.type)?2:1)}:{x:o.length/2,y:0}):null;
  const list=[];
  if(size)list.push({kind:'size',...addOffset(size.x,size.y)});
  if(o.angle!==undefined)list.push({kind:'angle',...addOffset(0,-(o.height/2||o.radius||30)-28)});
  function addOffset(x,y){return {x:o.x+x*Math.cos(t)-y*Math.sin(t),y:o.y+x*Math.sin(t)+y*Math.cos(t)}}
  return list;
}
export function draw(canvas,scene,selected=null,playing=false){
  const c=canvas.getContext('2d'),ratio=Math.min(2,window.devicePixelRatio||1),w=Math.max(1,Math.round(canvas.clientWidth*ratio)),h=Math.round(w*H/W);
  if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h}
  c.setTransform(w/W,0,0,h/H,0,0);c.fillStyle='#f4f3e9';c.fillRect(0,0,W,H);
  const line=(x,y,X,Y,color=ink,width=2)=>{c.strokeStyle=color;c.lineWidth=width;c.beginPath();c.moveTo(x,y);c.lineTo(X,Y);c.stroke()};
  const circle=(x,y,r,fill,stroke=ink)=>{c.beginPath();c.arc(x,y,r,0,2*Math.PI);if(fill){c.fillStyle=fill;c.fill()}if(stroke){c.strokeStyle=stroke;c.lineWidth=2;c.stroke()}};
  const rect=(x,y,w,h,fill)=>{c.fillStyle=fill;c.fillRect(x,y,w,h);c.lineWidth=2;c.strokeStyle=ink;c.strokeRect(x,y,w,h)};
  const path=(points,fill,stroke=ink)=>{c.beginPath();points.forEach((p,i)=>i?c.lineTo(p.x,p.y):c.moveTo(p.x,p.y));if(fill){c.closePath();c.fillStyle=fill;c.fill()}c.strokeStyle=stroke;c.lineWidth=2;c.stroke()};
  const text=(s,x,y,size=14,color=ink)=>{c.font=size+'px monospace';c.fillStyle=color;c.fillText(s,x,y)};
  if(scene.grid){c.fillStyle='#c2cbc0';for(let x=0;x<W;x+=24)for(let y=0;y<H;y+=24)c.fillRect(x,y,1.6,1.6)}
  for(let x=0;x<W;x+=48){line(x,0,x,x%144===0?10:5,'#9baaa1',1);if(x%144===0)text(String(x),x+4,16,10,'#688077')}
  for(const ray of trace(scene.objects))path(ray.points,null,ray.color);
  const map=new Map(scene.objects.map(o=>[o.id,o]));
  for(const o of [...scene.objects].sort((a,b)=>a.layer-b.layer)){
    c.save();const {x,y,color,type}=o;
    if(type==='wire'){
      const a=map.get(o.from),b=map.get(o.to);
      const p=a?terminal(a,o.fromPort):{x:x-35,y},q=b?terminal(b,o.toPort):{x:x+35,y};
      const mid=(p.y+q.y)/2;
      path([p,{x:p.x,y:mid},{x:q.x,y:mid},q],null,o.id===selected?brass:ink);
      for(const [end,attached] of [[p,a],[q,b]])if(!attached)circle(end.x,end.y,7,paper);
    }else if(['block','cart','weight','platform','wall','shape','ramp','prism'].includes(type)){
      path(polygon(o),color);
      if(type==='cart'){c.save();c.translate(x,y);c.rotate((o.angle||0)*Math.PI/180);for(const dx of [-1,1])circle(dx*o.width*.32,o.height*.5,8,ink);c.restore()}
    }else if(type==='sphere'||type==='marker'){circle(x,y,o.radius,color);if(type==='sphere')circle(x-o.radius*.28,y-o.radius*.3,Math.max(2,o.radius*.13),paper,null)}
    else if(type==='pendulum'||type==='spring'||type==='pulley'){
      rect(x-19,y-5,38,9,ink);
      if(type==='pendulum'){
        const angle=o.theta??o.release*Math.PI/180,X=x+Math.sin(angle)*o.length,Y=y+Math.cos(angle)*o.length;
        line(x,y,X,Y);circle(X,Y,12+Math.sqrt(o.mass)*3,color);circle(x,y,4,brass);
      }else if(type==='spring'){
        const length=o.length+(o.displacement??o.extension),points=[{x,y}];
        for(let i=1;i<18;i++)points.push({x:x+(i%2?9:-9),y:y+length*i/18});
        points.push({x,y:y+length});path(points,null);rect(x-14,y+length,28,24,color);
      }else{circle(x,y+20,20,brass);circle(x,y+20,5,ink);for(const dir of [-1,1]){const Y=y+o.length+(o.travel||0)*dir;line(x+dir*20,y+20,x+dir*20,Y);rect(x+dir*20-12,Y,24,24,color)}}
    }else if(electric.has(type)){
      line(x-42,y,x-15,y);line(x+15,y,x+42,y);
      if(type==='battery'){line(x-8,y-22,x-8,y+22,ink,4);line(x+8,y-12,x+8,y+12,ink,7);line(x-15,y,x-8,y);line(x+8,y,x+15,y);text('+',x-26,y-14)}
      if(type==='switch'){circle(x-16,y,4,paper);circle(x+16,y,4,paper);line(x-16,y,x+16,y-(o.closed?0:20),color,4)}
      if(type==='capacitor'){line(x-15,y,x-4,y);line(x+4,y,x+15,y);for(const dx of [-4,4])line(x+dx,y-16,x+dx,y+16,ink,3)}
      if(type==='resistor')rect(x-21,y-8,42,16,color);
      if(type==='bulb'||type==='led'||type==='motor'){
        const lit=type==='led'?(o.current||0)>.001:Math.abs(o.current||0)>.001;
        circle(x,y,18,lit&&playing?'#f1bf57':paper);
        if(type==='motor'){c.save();c.translate(x,y);c.rotate(o.phase||0);line(-10,0,10,0);line(0,-10,0,10);c.restore()}
        else{line(x-9,y-9,x+9,y+9);line(x+9,y-9,x-9,y+9)}
      }
      for(const p of ['A','B']){const t=terminal(o,p);circle(t.x,t.y,7,paper);text(p,t.x-3,t.y+17,10)}
      text(o.name,x-30,y+36,12);
      if(playing)text((o.current||0).toFixed(3)+' A'+(type==='capacitor'?'  '+(o.drop||0).toFixed(2)+' V':''),x-30,y+52,12,'#366d63');
    }else{
      c.translate(x,y);c.rotate((o.angle||0)*Math.PI/180);
      if(type==='source'){rect(-23,-10,40,20,ink);line(16,-9,16,9,color,4)}
      if(type==='mirror'){line(0,-o.length/2,0,o.length/2,ink,5);for(let i=-o.length/2;i<o.length/2;i+=12)line(1,i,8,i+5,ink,1)}
      if(type==='lens'){c.beginPath();c.ellipse(0,0,9,o.length/2,0,0,2*Math.PI);c.fillStyle='#a1cbd0';c.fill();c.strokeStyle=ink;c.stroke()}
      if(type==='ruler'){rect(-o.length/2,-9,o.length,18,'#dec694');for(let i=0;i<o.length;i+=10)line(i-o.length/2,-9,i-o.length/2,i%50===0?3:-3,ink,1)}
      if(type==='arrow'){line(-o.length/2,0,o.length/2,0,color,3);path([{x:o.length/2-12,y:-7},{x:o.length/2,y:0},{x:o.length/2-12,y:7}],null,color)}
      if(type==='label')text(o.text,0,0,o.size,color);
    }
    c.restore();
    if(o.id===selected){c.save();c.setLineDash([4,4]);circle(x,y,Math.max(18,(o.radius||0)+5),null,'#aa542f');c.restore();text(o.name,x+20,y-22,13,'#904124');for(const h of handles(o)){if(h.kind==='size')rect(h.x-5,h.y-5,10,10,paper);else circle(h.x,h.y,6,brass)}}
  }
}
