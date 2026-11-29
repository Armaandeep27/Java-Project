import {main,$,params,recordId,esc,api,notice,action,pageHead,empty,protect,modal,options,field,icon} from './ui.js';

export async function adminLogin(){
  const next=params.get('next')||'/admin';
  main.innerHTML='<div class="auth">'+pageHead('Admin access', 'Admin sign in','Sign in to access the administration dashboard.')+
    '<form>'+
    field('Email','email','','email',true)+
    field('Password','password','','password',true)+
    '<button class="primary">Sign in</button>'+
    '<p id="authError" role="alert"></p>'+
    '</form>'+
    '<a href="/register?admin=true&next='+encodeURIComponent(next)+'">Create admin account</a>'+
    '</div>';
  action($('form',main),'submit',async e=>{
    e.preventDefault();
    const form=e.target,button=$('button',form);
    button.disabled=true;
    $('#authError').textContent='';
    try{
      await api('auth/login',Object.fromEntries(new FormData(form)));
      const {user}=await api('me');
      if(user && user.role==='admin'){
        location.href=next;
      }else{
        $('#authError').textContent='Admin access required.';
      }
    }catch(error){
      $('#authError').textContent=error.message;
    }finally{
      button.disabled=false;
    }
  });
}

function statCard(label,value,iconName,color){
  return '<div class="statCard" style="--accent:'+color+'"><div class="statIcon">'+icon(iconName)+'</div><div class="statValue">'+esc(value)+'</div><div class="statLabel">'+esc(label)+'</div></div>';
}

export async function adminDashboard(user){
  if(!protect(user,'admin'))return;
  const stats=await api('admin');
  main.innerHTML='<a href="/">← Home</a>'+pageHead('Administration','Dashboard','Platform statistics and user management.')+
    '<div class="statsGrid">'+
    statCard('Total users',stats.totalUsers,'save','#a44826')+
    statCard('Students',stats.students,'preview','#2b7a5e')+
    statCard('Teachers',stats.teachers,'connect','#1a5a7a')+
    statCard('Admins',stats.admins,'publish','#7a3a1a')+
    statCard('Total courses',stats.totalCourses,'connect','#5a4a1a')+
    statCard('Published courses',stats.publishedCourses,'publish','#3a7a3a')+
    statCard('Total enrollments',stats.totalEnrollments,'preview','#6a4a7a')+
    statCard('Saved experiments',stats.totalScenes,'save','#7a5a3a')+
    '</div>'+
    '<div class="sectionhead"><h2>Recent users</h2></div>'+
    (stats.recentUsers && stats.recentUsers.length?
      '<div class="cards">'+stats.recentUsers.map(u=>
        '<div class="item spread"><div><small>'+esc(u.role)+'</small><h3>'+esc(u.name)+'</h3></div><span>'+esc(u.email.replace('sha256:fulcrum/email/',''))+'</span></div>'
      ).join('')+'</div>'
    :empty('No users yet','Users will appear here once they register.'));

  const style=document.createElement('style');
  style.textContent=`
    .statsGrid{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:16px;margin:24px 0}
    .statCard{background:var(--surface);border:1px solid var(--rule);border-radius:8px;padding:20px;display:flex;flex-direction:column;gap:8px}
    .statIcon{width:36px;height:36px;display:flex;align-items:center;justify-content:center;background:color-mix(in srgb,var(--accent) 15%,transparent);border-radius:6px;color:var(--accent)}
    .statIcon svg{width:22px;height:22px}
    .statValue{font:700 36px/1 var(--serif);color:var(--ink)}
    .statLabel{color:var(--muted);font-size:.9rem}
  `;
  document.head.appendChild(style);
}