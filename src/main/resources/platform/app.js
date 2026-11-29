import {main,params,$,esc,action,api,notice,field,pageHead,empty,cover,modal} from './ui.js';
import {dashboard,discovery,courseEditor,lessonPage,coursePage} from './courses.js';
import {sample} from './playground.js';
import {adminLogin,adminDashboard} from './admin.js';
function landing(user){
  main.innerHTML='<section class="hero"><div><p class="kicker">Virtual science laboratory</p><h1>Science at the<br>workbench.</h1><p class="lead">Build an apparatus, change a variable, and watch what follows. Teach with your own simulations or follow a course at your own pace.</p><div class="actions"><a class="button primary" href="/courses">Explore courses</a><a class="button" href="'+(user?'/dashboard':'/register?role=teacher')+'">'+(user?'Open workspace':'Create a teaching studio')+'</a></div></div><figure class="plate"><img src="/assets/art/pendulum.svg" alt="Technical drawing of a brass pendulum swinging through its arc"><figcaption><span>Pendulum apparatus</span><span>Mechanics</span></figcaption></figure></section><section><div class="sectionhead"><div><p class="kicker">Open laboratory</p><h2>Try a working bench</h2></div><a href="/experiments">All 15 experiments →</a></div><div class="cards">'+[['Mechanics','Motion & equilibrium','Release a sphere onto a ramp and compare it with a swinging pendulum.'],['Electricity','A closed circuit','Open the switch and measure the change in branch current.'],['Optics','The bending of light','Trace a narrow beam through a prism and onto a mirror.']].map(([k,h,desc])=>'<a class="card" href="/?bench='+k+'">'+cover(k.toLowerCase())+'<div class="meta">'+k+'</div><h3>'+h+'</h3><p>'+desc+'</p></a>').join('')+'</div></section>';
}
function publicBench(topic){
  if(!['Mechanics','Electricity','Optics'].includes(topic))throw Error('Unknown apparatus');
  main.innerHTML='<a href="/">← Open laboratory</a>'+pageHead('Open laboratory',topic+' bench')+'<div class="reading"><div id="bench"></div><aside class="notes"><h2>Bench notes</h2><p>'+({Mechanics:'Press Play and follow the sphere down the incline. Change gravity to compare its acceleration with the period of the pendulum.',Electricity:'Press Play to measure the current. Open the switch to break the circuit, then close it again and compare the readings.',Optics:'Follow the ray as it crosses each face of the prism. The direction changes with the surface normal and refractive index.'}[topic])+'</p><a href="/register?role=teacher">Create your own teaching studio</a></aside></div>';
  sample($('#bench'),topic);
}
function auth(register){
  const next=params.get('next')||'/dashboard';
  const destination=/^\/(?:course|teach|lesson|studio|dashboard|admin)(?:\?|$)/.test(next)?next:'/dashboard';
  const showAdmin=params.get('admin')==='true';
  const roleOptions=showAdmin?'<option value="student">Student</option><option value="teacher" '+(params.get('role')==='teacher'?'selected':'')+'>Teacher</option><option value="admin" '+(params.get('role')==='admin'?'selected':'')+'>Admin</option>':'<option value="student">Student</option><option value="teacher" '+(params.get('role')==='teacher'?'selected':'')+'>Teacher</option>';
  main.innerHTML='<div class="auth">'+pageHead('Fulcrum accounts',register?'Open your notebook':'Welcome back',register?'Create an account to join courses or build your own teaching studio.':'Sign in to your science workspace.')+'<form>'+ (register?field('Your name','name','','text',true)+'<label>Workspace<select name="role">'+roleOptions+'</select></label>':'')+'<label>Email<input name="email" required type="email" maxlength="254" autocomplete="email"></label><label>Password<input name="password" required type="password" '+(register?'minlength="10" autocomplete="new-password"':'autocomplete="current-password"')+' maxlength="256"></label>'+(register?'<small>Use at least 10 characters.</small>':'')+'<button class="primary">'+(register?'Create account':'Sign in')+'</button><p id="authError" role="alert"></p></form><a href="/'+(register?'login':'register')+'?next='+encodeURIComponent(destination)+'">'+(register?'Already have an account? Sign in':'Create an account')+'</a></div>';
  action($('form',main),'submit',async e=>{e.preventDefault();const form=e.target,button=$('button',form);button.disabled=true;$('#authError').textContent='';
    try{await api('auth/'+(register?'register':'login'),Object.fromEntries(new FormData(form)));location.href=destination}catch(error){$('#authError').textContent=error.message}finally{button.disabled=false}});
}
async function init(){
  const {user}=await api('me');const account=$('#account');
  const adminLink=user && user.role==='admin'?'<a href="/admin">Admin panel</a>':'';
  account.innerHTML=user?'<a href="/dashboard">'+(user.role==='teacher'?'Teacher studio':'My notebook')+'</a>'+adminLink+'<button id="logout">Sign out</button>':'<a href="/login">Sign in</a><a class="button primary" href="/register">Create account</a>';
  action($('#logout'),'click',async()=>{await api('auth/logout',{});location.href='/'});
  switch(location.pathname){
    case '/':return params.has('bench')?publicBench(params.get('bench')):landing(user);
    case '/register':case '/login':return auth(location.pathname==='/register');
    case '/admin/login':return adminLogin();
    case '/admin':return adminDashboard(user);
    case '/courses':return discovery();
    case '/course':return coursePage(user);
    case '/dashboard':return dashboard(user);
    case '/studio':location.replace('/dashboard');return;
    case '/teach':return courseEditor(user);
    case '/lesson':return lessonPage(user);
  }
}
init().then(()=>{document.title=(main.querySelector('h1')?.textContent||'Playground')+' · Fulcrum'}).catch(error=>{
  const results=$('#results');if(results){results.innerHTML=empty('Course catalogue unavailable',error.message,'/experiments','Open the experiment library');return}
  main.innerHTML=empty('This workspace could not open',error.message,location.href,'Try again');
});
