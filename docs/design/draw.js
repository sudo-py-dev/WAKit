// Draws the choice board: node draw.js <folder with the Material Symbols svg files>
const fs=require('fs'),path=require('path');const S=process.argv[2];
const ic=(n,s=24)=>fs.readFileSync(path.join(S,n+'.svg'),'utf8').replace(/width="\d+"/,`width="${s}"`).replace(/height="\d+"/,`height="${s}"`).replace('<svg','<svg fill="currentColor"');
const L={
A:{name:'A. Cutting room',line:'Cool and exact, like a video editor. Cobalt blue, small corners, film frames on the main button.',r:12,c:16,
 light:{bg:'#F3F5F9',card:'#FFFFFF',tx:'#141B2D',sub:'#56607A',m:'#2747D9',on:'#FFFFFF',s:'#DCE3FF',ons:'#14246E',acc:'#2747D9',ln:'#DDE2EC'},
 dark:{bg:'#10141E',card:'#1A2030',tx:'#E6EAF4',sub:'#A0A9BF',m:'#A9B8FF',on:'#101B4D',s:'#28335F',ons:'#DCE3FF',acc:'#A9B8FF',ln:'#2B3346'}},
B:{name:'B. Color tiles',line:'Warm and playful. Raspberry, very round, and every tool has its own color, so you find it fast.',r:22,c:28,
 light:{bg:'#FFF9F3',card:'#FFFFFF',tx:'#2B1B2E',sub:'#6B5A6E',m:'#A3246B',on:'#FFFFFF',s:'#FFC95C',ons:'#3A2600',acc:'#A3246B',ln:'#F0E3DC',t:['#BFE3F5','#D9CCF7','#FFD0BD','#F9C9DE','#D7E3C4']},
 dark:{bg:'#1C141E',card:'#2A1F2D',tx:'#F5EAF3',sub:'#C9B8C7',m:'#FF9CCB',on:'#4A0A2D',s:'#6B4A00',ons:'#FFE6B3',acc:'#FF9CCB',ln:'#3B2D3F',t:['#17455A','#43346E','#6A3420','#672645','#3C4C27']}},
C:{name:'C. Studio light',line:'Calm greys with one amber light. Your photos and videos are the color. Strongest in the dark.',r:16,c:20,
 light:{bg:'#F5F4F1',card:'#FFFFFF',tx:'#1B1A17',sub:'#625E55',m:'#FFB31A',on:'#241800',s:'#33302A',ons:'#F7F3EA',acc:'#835500',ln:'#E4E1DA'},
 dark:{bg:'#121212',card:'#1F1E1C',tx:'#EFECE5',sub:'#ABA69B',m:'#FFB31A',on:'#241800',s:'#37342E',ons:'#F7F3EA',acc:'#FFB31A',ln:'#33312D'}}};
const vars=(l,p)=>`--bg:${p.bg};--card:${p.card};--tx:${p.tx};--sub:${p.sub};--m:${p.m};--on:${p.on};--s:${p.s};--ons:${p.ons};--acc:${p.acc};--ln:${p.ln};--r:${l.r}px;--c:${l.c}px`;
const phone=(l,p,b)=>`<div class=p style="${vars(l,p)}">${b}</div>`;
const film='<div class=film>'+['','','',''].map(()=>'<i></i>').join('')+'</div>';
const home=(l,p,k)=>{const t=(n)=>p.t?`style="background:${p.t[n]}"`:'';const sub=p.t?' style="color:var(--tx)"':'';
 const tile=(n,i,a,b)=>`<div class="card tile" ${t(n)}><span class=i>${ic(i)}</span><b>${a}</b><small${sub}>${b}</small></div>`;
 return phone(l,p,`<div class=h><h2>WAKit</h2>${ic('settings-fill')}</div>
 <div class=big style="background:var(--m);color:var(--on)">${ic('content_cut-fill',34)}<div><b>Split video</b><small>Long video to status parts</small></div>${k=='A'?film:''}</div>
 <div class=big style="background:var(--s);color:var(--ons)">${ic('photo_library-fill',34)}<div><b>Status saver</b><small>Keep photos and videos</small></div></div>
 <div class="card row" ${t(0)}><span class=i>${ic('cleaning_services-fill')}</span><div><b>Clean up</b><small${sub}>Free space used by WhatsApp</small></div></div>
 <div class=g>${tile(1,'chat-fill','Open a chat','Without saving')}${tile(2,'aspect_ratio-fill','Fit photo','No cropping')}${tile(3,'add_reaction-fill','Stickers','From your photos')}${tile(4,'speaker_notes_off-fill','Deleted messages','Off')}</div>`)};
const clean=(l,p)=>{const R=[['movie-fill','Videos','214 files','3.1 GB',48],['image-fill','Photos','5,820 files','1.9 GB',30],['mic-fill','Voice messages','1,204 files','640 MB',10],['description-fill','Documents','96 files','510 MB',8],['content_copy-fill','The same file twice','88 files','250 MB',4]];
 return phone(l,p,`<div class=h>${ic('arrow_back')}<h2 style="flex:1">Clean up</h2></div><div class=seg><i class=o>Regular</i><i>Business</i></div>
 <div class=card style="text-align:center"><div style="font-size:32px;font-weight:700">6.4 GB</div><small>used by WhatsApp files</small><div class=bar>${R.map((r,n)=>`<i style="flex:${r[4]};opacity:${1-n*.18};background:var(--m)"></i>`).join('')}</div></div>
 <div class="card list">${R.map((r,n)=>`<div class=row><span class=i ${p.t?`style="background:${p.t[n]};color:var(--tx)"`:''}>${ic(r[0],22)}</span><div style="flex:1"><b>${r[1]}</b><small>${r[2]}</small></div><span>${r[3]}</span>${ic('chevron_right',20)}</div>`).join('')}
 <div class=row><span class=i ${p.t?`style="background:var(--ln);color:var(--tx)"`:''}>${ic('delete-fill',22)}</span><div style="flex:1"><b>Bin</b><small>12 files, kept 7 days</small></div><span>180 MB</span>${ic('chevron_right',20)}</div></div>
 <div style="flex:1"></div><div class=btn>Review the biggest files</div>`)};
const row=(i,a,b,e)=>`<div class=row>${ic(i)}<div style="flex:1"><b>${a}</b>${b?`<small>${b}</small>`:''}</div>${ic(e||'chevron_right',20)}</div>`;
const grp=(t,...r)=>`<div class=gt>${t}</div><div class="card list">${r.join('')}</div>`;
const settings=(l,p)=>phone(l,p,`<div class=h>${ic('arrow_back')}<h2 style="flex:1">Settings</h2></div>${grp('Appearance',row('contrast','Theme','Same as phone'),row('language','Language','Same as phone'))}${grp('WhatsApp',row('timer','Length of each part','60 seconds'),row('chat','Send with','Ask each time'),row('folder_open','WhatsApp folder','Regular: connected'))}${grp('Support',row('download','Check for updates','Only in the GitHub version'),row('campaign',"What's new"),row('feedback','Send feedback','','open_in_new'),row('info','About','0.0.1'))}`);
// Icons, on a 108 grid
const I={
1:['A video, cut in parts','#2747D9',`<g fill="#fff"><path d="M28 34h14v40H28a5 5 0 0 1-5-5V39a5 5 0 0 1 5-5z"/><path d="M46 34h16v40H46z"/><path d="M66 34h14a5 5 0 0 1 5 5v30a5 5 0 0 1-5 5H66z"/></g><path d="M49.5 46v16l11-8z" fill="#2747D9" stroke="#2747D9" stroke-width="2" stroke-linejoin="round"/>`],
2:['A status ring around a play button','#A3246B',`<circle cx="54" cy="54" r="27" fill="none" stroke="#fff" stroke-width="7" pathLength="100" stroke-dasharray="26.333 7" transform="rotate(-78 54 54)"/><path d="M47 42v24l19-12z" fill="#FFC95C" stroke="#FFC95C" stroke-width="4" stroke-linejoin="round"/>`],
3:['A chat bubble with a tool','#26241F',`<path d="M30 28h48a8 8 0 0 1 8 8v30a8 8 0 0 1-8 8H50L36 86V74h-6a8 8 0 0 1-8-8V36a8 8 0 0 1 8-8z" fill="#FFB31A"/><g transform="translate(38 35) scale(.0335) translate(0 960)" fill="#26241F">${ic('build-fill').match(/<path.*\/>/)[0]}</g>`]};
const icon=(n,s,r)=>`<svg width=${s} height=${s} viewBox="18 18 72 72" style="border-radius:${r};background:${I[n][1]};display:block"><g transform="translate(54 54) scale(.8) translate(-54 -54)">${I[n][2]}</g></svg>`;
const about=(l,p,n)=>phone(l,p,`<div class=h>${ic('arrow_back')}<h2 style="flex:1">About</h2></div><div style="display:grid;place-items:center;gap:6px;padding:14px 0;text-align:center">${icon(n,88,'24px')}<b style="font-size:22px">WAKit</b><small>Version 0.0.1</small><div>Tools for WhatsApp, on your phone only. Not made by WhatsApp.</div></div>${grp('Project',row('code','Source code','GitHub','open_in_new'),row('gavel','License','MIT'))}${grp('Privacy',row('shield','Privacy','Nothing leaves your phone by itself'),row('bug_report','Crash reports','You see it before you send it'))}`);
const strip=n=>[['#fff'],['#16181D']].map(([b])=>`<div style="background:${b};border-radius:16px;padding:16px;display:flex;gap:16px;align-items:center;justify-content:center">${icon(n,48,'50%')}${icon(n,48,'13px')}${icon(n,24,'50%')}${icon(n,24,'7px')}</div>`).join('');
const css=`*{box-sizing:border-box}body{margin:0;background:#E9EAED;font:15px/1.35 Inter,sans-serif;color:#16181D;width:1600px;padding:40px}h1{font-size:34px;margin:36px 0 4px}h1:first-child{margin-top:0}.d{font-size:19px;margin-bottom:18px}
.four{display:grid;grid-template-columns:repeat(4,360px);gap:26px}.p{background:var(--bg);color:var(--tx);border-radius:34px;padding:22px 16px;height:800px;width:360px;display:flex;flex-direction:column;gap:12px}
h2{margin:0;font-size:24px}.h{display:flex;align-items:center;gap:12px;justify-content:space-between;height:40px;padding:0 4px}small{display:block;color:var(--sub);font-size:13px}b{font-weight:600}svg{flex:none}
.big{border-radius:var(--c);padding:22px 18px;display:flex;align-items:center;gap:16px;min-height:112px;position:relative;overflow:hidden}.big b{font-size:21px}.big small{color:inherit;font-size:14px}
.film{position:absolute;inset:auto 0 0 0;height:12px;display:flex;gap:6px}.film i{flex:1;background:currentColor;opacity:.35}
.card{background:var(--card);border-radius:var(--c);padding:14px}.g{display:grid;grid-template-columns:1fr 1fr;gap:12px}.tile b{display:block;margin-top:8px}.i{color:var(--acc);display:inline-grid}.list .i[style]{width:36px;height:36px;border-radius:12px;place-items:center}
.row{display:flex;align-items:center;gap:14px}.list{padding:4px 14px}.list .row{min-height:58px}.list .row+.row{border-top:1px solid var(--ln)}.list .row>svg:last-child{color:var(--sub)}.gt{color:var(--acc);font-weight:600;font-size:14px;margin:2px 0 -6px 6px}
.seg{display:flex;background:var(--card);border-radius:var(--r);padding:4px}.seg i{flex:1;font-style:normal;text-align:center;padding:9px;border-radius:calc(var(--r) - 3px)}.seg .o{background:var(--s);color:var(--ons);font-weight:600}
.bar{display:flex;gap:3px;height:12px;margin-top:12px;border-radius:6px;overflow:hidden}.btn{background:var(--m);color:var(--on);border-radius:var(--r);padding:17px;text-align:center;font-weight:600;font-size:17px}`;
const html=`<meta charset=utf8><style>${css}</style><h1>Icons</h1><div class=d>Big, then small as a circle and a square, on light and dark.</div>
<div style="display:grid;grid-template-columns:repeat(3,1fr);gap:26px">${[1,2,3].map(n=>`<div style="background:#fff;border-radius:28px;padding:26px;display:grid;gap:16px;justify-items:center"><b style="font-size:22px">Icon ${n}</b>${icon(n,190,'48px')}<div style="font-size:17px">${I[n][0]}</div><div style="display:grid;gap:8px;width:100%;background:#E9EAED;padding:8px;border-radius:22px">${strip(n)}</div></div>`).join('')}</div>
${Object.entries(L).map(([k,l])=>`<h1>Look ${l.name}</h1><div class=d>${l.line}</div><div class=four>${home(l,l.light,k)}${clean(l,l.light)}${home(l,l.dark,k)}${clean(l,l.dark)}</div>`).join('')}
<h1>Settings and About</h1><div class=d>The same rows in every look. Shown here in look C.</div><div class=four>${settings(L.C,L.C.light)}${about(L.C,L.C.light,1)}${settings(L.C,L.C.dark)}${about(L.C,L.C.dark,1)}</div>`;
fs.writeFileSync('board.html',html);
// contrast
const lum=h=>{const c=[1,3,5].map(i=>parseInt(h.slice(i,i+2),16)/255).map(v=>v<=.03928?v/12.92:((v+.055)/1.055)**2.4);return .2126*c[0]+.7152*c[1]+.0722*c[2]};const cr=(a,b)=>{const[x,y]=[lum(a),lum(b)].sort((p,q)=>q-p);return(x+.05)/(y+.05)};
for(const k in L)for(const m of['light','dark']){const p=L[k][m];const v=[[p.tx,p.bg],[p.sub,p.card],[p.sub,p.bg],[p.on,p.m],[p.ons,p.s],[p.acc,p.bg],[p.acc,p.card],...(p.t||[]).map(t=>[p.tx,t]),...(p.t||[]).map(t=>[p.acc,t])].map(x=>cr(...x).toFixed(1));console.log(k,m,'min',Math.min(...v),v.join(' '))}
(async()=>{const b=await require('playwright').chromium.launch();const g=await b.newPage({viewport:{width:1600,height:900},deviceScaleFactor:2});await g.goto('file://'+process.cwd()+'/board.html');await g.screenshot({path:'board.png',fullPage:true});
console.log(await g.evaluate(()=>[...document.querySelectorAll('.p')].map(e=>e.scrollHeight-e.clientHeight).join()));const h=await g.evaluate(()=>document.body.scrollHeight);await g.setViewportSize({width:1600,height:900});
const c=await b.newPage({viewport:{width:1600,height:900}});await c.goto('file://'+process.cwd()+'/board.html');for(let i=0,y=0;y<h;i++,y+=1000)await c.screenshot({path:`/tmp/claude-0/s/837605496966/scratchpad/v${i}.png`,fullPage:true,clip:{x:0,y,width:1600,height:Math.min(1000,h-y)}});await b.close()})()
