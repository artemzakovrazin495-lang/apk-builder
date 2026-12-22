import * as T from 'three';
const $=id=>document.getElementById(id), S=.22, TILT=-Math.atan(S), h=z=>z*S, R=Math.random;
const buzz=()=>navigator.vibrate?.(60);

const ren=new T.WebGLRenderer({antialias:true});
ren.setPixelRatio(Math.min(devicePixelRatio,1.5)); ren.shadowMap.enabled=true; ren.shadowMap.type=T.PCFSoftShadowMap;
document.body.prepend(ren.domElement);
const scene=new T.Scene(), cam=new T.PerspectiveCamera(62,1,.1,900);
const resize=()=>{ren.setSize(innerWidth,innerHeight);cam.aspect=innerWidth/innerHeight;cam.updateProjectionMatrix()};
addEventListener('resize',resize); resize();
const hemi=new T.HemisphereLight(0xffffff,0x8899cc,1), sun=new T.DirectionalLight(0xffffff,2);
sun.castShadow=true; sun.shadow.mapSize.set(1024,1024);
Object.assign(sun.shadow.camera,{left:-25,right:25,top:25,bottom:-25,far:120});
scene.add(hemi,sun,sun.target);

const mat=c=>new T.MeshLambertMaterial({color:c});
function mesh(geo,c,x=0,y=0,z=0,p=scene){const m=new T.Mesh(geo,mat(c));m.position.set(x,y,z);m.castShadow=true;p.add(m);return m}
const box=(a,b,c)=>new T.BoxGeometry(a,b,c), cyl=(a,b,c)=>new T.CylinderGeometry(a,b,c,8), ball=r=>new T.SphereGeometry(r,12,10);
const ground=mesh(new T.PlaneGeometry(500,700).rotateX(-Math.PI/2),0xf1f5ff);
ground.rotation.x=TILT; ground.receiveShadow=true; ground.castShadow=false;

// лыжник
const skier=new T.Group(), body=new T.Group(); skier.rotation.order='YXZ'; skier.add(body); scene.add(skier);
for(const s of[-1,1]){
  mesh(box(.16,.07,2),0x263357,s*.22,.05,-.1,skier);
  mesh(box(.2,.22,.36),0x222222,s*.22,.2,0,skier);
  mesh(cyl(.12,.1,.7),0xff8a2a,s*.2,.62,0,body);
}
mesh(cyl(.27,.23,.75),0xb693e6,0,1.32,0,body);
mesh(box(.42,.52,.24),0xffd02e,0,1.38,.32,body);
mesh(ball(.21),0xf0c0a0,0,1.9,0,body); mesh(ball(.25),0x34508f,0,1.98,.03,body);
mesh(box(.36,.11,.1),0x39e0e8,0,1.93,-.21,body);
const arms=[-1,1].map(s=>{const a=new T.Group();a.position.set(s*.34,1.57,0);body.add(a);
  mesh(cyl(.08,.07,.6),0xb693e6,s*.08,-.26,-.05,a);
  mesh(cyl(.022,.022,1.35),0x444455,s*.16,-.9,.1,a).rotation.x=-.35;return a});

// окружение
const inst=(geo,c,n)=>{const m=new T.InstancedMesh(geo,mat(c),n);m.frustumCulled=false;scene.add(m);return m};
const d=new T.Object3D();
function put(m,i,x,y,z,s=1,ry=0,rx=0){d.position.set(x,y,z);d.scale.setScalar(s);d.rotation.set(rx,ry,0,'YXZ');d.updateMatrix();m.setMatrixAt(i,d.matrix);m.instanceMatrix.needsUpdate=true}
const N=320, fir=(r,ht,y)=>new T.ConeGeometry(r,ht,9).translate(0,y,0).toNonIndexed();
const tiers=[];
for(let l=0;l<7;l++){const r=1.8-l*.22,y=1.1+l*.78;
  for(const[g,c]of[[fir(r,1.1,y),0x1f4a45],[fir(r*.72,.6,y+.32),0xeaf3ff]]){const m=inst(g,c,N);m.material.flatShading=true;m.castShadow=true;tiers.push(m)}}
let trees=[];
const WIDTH=[16,9,19,18];
function tree(i,z){const side=R()<.5?-1:1;let x=side*(WIDTH[zone]+R()*R()*55);
  if(zone==1&&R()<.07)x=(R()-.5)*16;
  trees[i]={x,z,s:.7+R()*.8};tiers.forEach(m=>put(m,i,x,h(z),z,trees[i].s))}
const peaks=new T.Group(); scene.add(peaks);
for(let i=0;i<16;i++){const x=(i-7.5)*60,r=60+R()*50,z=-430-R()*80;
  const a=mesh(new T.ConeGeometry(r,r*1.3,5),0x7f8fc0,x,r*.4-50,z,peaks);
  const b=mesh(new T.ConeGeometry(r*.4,r*.52,5),0xffffff,x,a.position.y+r*.4,z,peaks);a.castShadow=b.castShadow=false}
const ramps=Array.from({length:6},()=>mesh(box(5,.25,4),0xc4d8ff));
const gates=Array.from({length:20},(_,i)=>{const g=new T.Group(),c=i%2?0x2266ff:0xee2b3b;
  for(const x of[-3,3]){mesh(cyl(.09,.09,2.4),c,x,1.2,0,g);mesh(box(.8,.55,.05),c,x*.87,2,0,g)}scene.add(g);return g});

// снег: полосы ратрака и крупинки
const cv=document.createElement('canvas');cv.width=cv.height=256;const cx=cv.getContext('2d');
cx.fillStyle='#fff';cx.fillRect(0,0,256,256);cx.fillStyle='#e4ebf8';
for(let i=0;i<256;i+=8)cx.fillRect(i,0,2,256);
for(let i=0;i<900;i++)cx.fillRect(R()*256,R()*256,3,2);
const tex=new T.CanvasTexture(cv);tex.wrapS=tex.wrapT=T.RepeatWrapping;tex.repeat.set(60,84);tex.colorSpace=T.SRGBColorSpace;tex.anisotropy=8;
ground.material.map=tex;
// подъёмник и вешки
const towers=Array.from({length:7},()=>{const g=new T.Group();
  mesh(cyl(.2,.3,9),0x59606e,0,4.5,0,g);mesh(box(3,.2,.2),0x59606e,0,9,0,g);
  for(const s of[-1.4,1.4]){mesh(box(.05,.05,61.5),0x333844,s,9+h(-30),-30,g).rotation.x=TILT;mesh(box(1,.15,.5),0xc0392b,s,6+h(-15),-15,g);mesh(box(.06,3,.06),0x333844,s,7.5+h(-15),-15,g)}
  scene.add(g);return g});
const flags=Array.from({length:24},()=>mesh(cyl(.05,.05,1.6),0xe0322f));
// колея, снежная пыль, снегопад, сияние
const TR=900, trail=inst(box(.14,.02,.65),0xa9bbe0,TR); let ti=0;
function cloud(n,size){const g=new T.BufferGeometry();g.setAttribute('position',new T.BufferAttribute(new Float32Array(n*3).fill(-9999),3));
  const p=new T.Points(g,new T.PointsMaterial({color:0xffffff,size}));p.frustumCulled=false;scene.add(p);return p}
const dust=cloud(300,.18), flakes=cloud(1200,.12), dv=Array.from({length:300},()=>({v:new T.Vector3(),t:0}));let di=0;
const fa=flakes.geometry.attributes.position.array, da=dust.geometry.attributes.position.array;
for(let i=0;i<3600;i++)fa[i]=(R()-.5)*50;
const aurora=new T.Group();scene.add(aurora);
[0x44ffaa,0x55ccff,0xaa66ff].forEach((c,k)=>{const g=new T.PlaneGeometry(500,45,60,1),p=g.attributes.position;
  for(let i=0;i<p.count;i++)p.setY(i,p.getY(i)+Math.sin(p.getX(i)*.035+k*2)*18);
  aurora.add(new T.Mesh(g,new T.MeshBasicMaterial({color:c,transparent:true,opacity:.22,side:2,fog:false,depthWrite:false})));
  aurora.children[k].position.set(k*30,75+k*22,-420)});
// небо, туман, цвет солнца, яркость солнца, рассеянный свет
const SKY=[[0xf4a98a,0xffb070,2,1],[0x86c5f5,0xffffff,2.2,1.2],[0x0b1435,0x8fb0ff,.8,.55],[0xaeb9c9,0xdde4ff,.9,1.2]];
let mood=1;
function setMood(){const[bg,c,i,a]=SKY[mood];scene.background=new T.Color(bg);scene.fog=new T.Fog(bg,mood==3?20:60,mood==3?130:520);
  sun.color.set(c);sun.intensity=i;hemi.intensity=a;aurora.visible=mood==2;flakes.visible=mood==3}

// звук
let ac,wind,crunch,noise;
function audio(){if(ac)return ac.resume();ac=new AudioContext();noise=ac.createBuffer(1,ac.sampleRate*2,ac.sampleRate);
  const a=noise.getChannelData(0);for(let i=0;i<a.length;i++)a[i]=R()*2-1;
  const loop=(type,f)=>{const s=ac.createBufferSource(),q=ac.createBiquadFilter(),g=ac.createGain();s.buffer=noise;s.loop=true;q.type=type;q.frequency.value=f;g.gain.value=0;s.connect(q).connect(g).connect(ac.destination);s.start();return{q,g}};
  wind=loop('bandpass',400);crunch=loop('highpass',2500)}
function thud(){if(!ac)return;const s=ac.createBufferSource(),q=ac.createBiquadFilter(),g=ac.createGain();s.buffer=noise;q.frequency.value=300;
  g.gain.setValueAtTime(.9,ac.currentTime);g.gain.exponentialRampToValueAtTime(.01,ac.currentTime+.3);s.connect(q).connect(g).connect(ac.destination);s.start();s.stop(ac.currentTime+.3)}

// состояние
let score=0,mult=1,zone=0,x=0,z=0,v=0,a=0,air=0,vy=0,crouch=0,push=0,steer=0,brake=0,hit=0,msgT=0,race=null,paused=false;
const say=t=>{$('msg').textContent=t;msgT=2};
const best=()=>+(localStorage.getItem('skiBest')||0);
function go(n){zone=n;x=0;z=-n*3000;v=0;a=0;air=0;vy=0;crouch=0;
  for(let i=0;i<N;i++)tree(i,z+15-R()*520);
  ramps.forEach((r,i)=>{r.visible=n==2;r.position.set(i?(R()-.5)*18:0,h(z-45-i*45)+.3,z-45-i*45);r.rotation.x=.12});
  gates.forEach((g,i)=>{g.visible=n==3;const gz=z-40-i*28,gx=i%2?5:-5;g.position.set(gx,h(gz),gz)});
  towers.forEach((t,i)=>{const q=z+20-i*60;t.position.set(-22,h(q),q)});
  flags.forEach((f,i)=>{const q=z-(i>>1)*16;f.position.set(i%2?13:-13,h(q)+.8,q)});
  score=0;mult=1;
  race=n==3?{t:0,i:0,miss:0,done:false}:null;
  for(let i=0;i<TR;i++)put(trail,i,0,-9999,0);
  cam.position.set(0,h(z)+5,z+9);say(['Вершина','Лесной спуск','Парк трамплинов','Пройдите между флагами'][n])}

// управление
let joy=null,useTilt=false;
$('pad').onpointerdown=e=>{joy={id:e.pointerId,x:e.clientX,y:e.clientY};$('pad').setPointerCapture(e.pointerId);
  Object.assign($('knob').style,{left:e.clientX-35+'px',bottom:innerHeight-e.clientY-35+'px'})};
$('pad').onpointermove=e=>{if(joy?.id!=e.pointerId)return;const c=n=>Math.max(-1,Math.min(1,n/60)),X=c(e.clientX-joy.x),Y=c(e.clientY-joy.y);
  steer=X;brake=Math.max(0,Y);$('knob').style.transform=`translate(${X*40}px,${Y*40}px)`};
$('pad').onpointerup=$('pad').onpointercancel=()=>{joy=null;steer=brake=0;$('knob').style.transform=''};
$('jump').onpointerdown=()=>{if(!air&&!crouch)crouch=.18};
$('push').onpointerdown=()=>{if(!air&&push<=0)push=.6};
addEventListener('pointerdown',audio);
addEventListener('deviceorientation',e=>{if(!useTilt||joy)return;const q=screen.orientation?.angle??90;
  const t=q==90?e.beta:q==270?-e.beta:e.gamma;steer=Math.max(-1,Math.min(1,(t||0)/25))});
$('tilt').onclick=()=>{useTilt=!useTilt;steer=0;$('tilt').textContent='Наклон: '+(useTilt?'вкл':'выкл')};
$('sky').onclick=()=>{mood=(mood+1)%4;setMood();say(['Закат','Ясный день','Северное сияние','Снегопад'][mood])};
$('open').onclick=()=>{paused=true;$('map').style.display='grid'};
$('map').onclick=e=>{const n=e.target.dataset.z;if(n===undefined)return;$('map').style.display='none';paused=false;if(n>=0)go(+n)};
const TIPS=['Быстрое путешествие — Откройте карту для выбора точки (спавн, гонки, вершины)','Ведите пальцем слева: в стороны — поворот, вниз — торможение','Справа: прыжок и толчок палками','В слаломе проезжайте между флагами. Пропуск: +3 секунды'];
let tip=0;const showTip=()=>$('tip').textContent=`(${tip+1}/4) ${TIPS[tip]}`;showTip();
$('tip').onclick=()=>{if(++tip>3)$('top').remove();else showTip()};
$('skip').onclick=()=>$('top').remove();

const mc=$('mini').getContext('2d'),mp=p=>[25+70*p+Math.sin(p*9)*12,10+120*p];
function drawMap(){mc.fillStyle='#dfeae4';mc.fillRect(0,0,140,140);mc.strokeStyle='#c22f3a';mc.lineWidth=3;mc.beginPath();
  for(let p=0;p<=1;p+=.05)mc.lineTo(...mp(p));mc.stroke();
  const dot=(p,c,r)=>{mc.fillStyle=c;mc.beginPath();mc.arc(...mp(p),r,0,7);mc.fill()};
  for(let n=0;n<4;n++)dot(n*.3,'#1d2740',4);dot(Math.min(1,-z/10000),'#1677ff',6)}
$('mini').onclick=()=>$('open').click();
function update(dt,time){
  a+=(steer*1.1-a)*Math.min(1,dt*(air?1:4));
  if(push>0){push-=dt;v+=7*dt}
  v=Math.max(0,v+(6*Math.cos(a)-.006*v*v-(air?0:brake*15))*dt);
  const pz=z;x+=Math.sin(a)*v*dt;z-=Math.cos(a)*v*dt;x=Math.max(-45,Math.min(45,x));
  if(crouch>0){crouch-=dt;if(crouch<=0){crouch=0;vy=7;air=.01}}
  if(!air&&zone==2)for(const r of ramps)if(pz>r.position.z&&z<=r.position.z&&Math.abs(x-r.position.x)<2.8){vy=5+v*.2;air=.01}
  if(air){vy-=15*dt;air+=vy*dt;if(air<=0){air=0;vy=0;thud();buzz();mult=Math.min(5,mult+1)}}
  hit-=dt;
  trees.forEach((t,i)=>{if(t.z>z+20)tree(i,t.z-520);
    else if(hit<=0&&air<2&&Math.hypot(t.x-x,t.z-z)<.5+t.s*.6){v*=.15;mult=1;hit=1;x+=x<t.x?-1.5:1.5;buzz();thud();say('Ёлка!')}});
  if(zone==2)for(const r of ramps)if(r.position.z>z+15){const nz=r.position.z-270;r.position.set((R()-.5)*18,h(nz)+.3,nz)}
  for(const t of towers)if(t.position.z>z+40){const q=t.position.z-420;t.position.set(-22,h(q),q)}
  for(const f of flags)if(f.position.z>z+10){const q=f.position.z-192;f.position.set(f.position.x,h(q)+.8,q)}
  score+=(pz-z)*mult;$('score').textContent=`×${mult}  ${Math.floor(score)}`;drawMap();
  if(race&&!race.done){race.t+=dt;const g=gates[race.i];
    if(z<=g.position.z){if(Math.abs(x-g.position.x)<3){buzz();say('Ворота '+(race.i+1))}else{race.miss++;say('Мимо! +3 с')}
      if(++race.i==gates.length){race.done=true;const res=race.t+race.miss*3,rec=!best()||res<best();
        if(rec)localStorage.setItem('skiBest',res);say((rec?'Новый рекорд: ':'Финиш: ')+res.toFixed(2)+' с');msgT=8}}}
  const y=h(z)+air;
  skier.position.set(x,y,z);skier.rotation.set(TILT,-a,0);
  const tuck=crouch||air?1:0;
  body.rotation.z+=(-steer*.4-body.rotation.z)*dt*8;
  body.scale.y+=((tuck?.72:1)-body.scale.y)*dt*10;
  body.rotation.x+=((tuck?-.3:-.1)-body.rotation.x)*dt*8;
  skier.children.forEach(c=>{if(c!==body)c.rotation.z=-steer*.25});
  arms.forEach(m=>m.rotation.x=push>0?Math.sin((.6-push)/.6*Math.PI*2)*1.1:tuck?.9:0);
  if(!air&&v>1){const n=Math.ceil(v*dt/.5);
    for(let k=0;k<n;k++){const bz=z+(pz-z)*k/n;for(const s of[-.22,.22])put(trail,ti++%TR,x+Math.cos(a)*s-(z-bz)*Math.tan(a),h(bz)+.02,bz+Math.sin(a)*s,1,-a,TILT)}}
  const carve=!air&&v>6&&(Math.abs(steer)>.5||brake>.3);
  if(carve)for(let k=0;k<6;k++){const i=di++%300;da.set([x+(R()-.5),y+.1,z+R()],i*3);dv[i].t=.7;dv[i].v.set(-steer*5+(R()-.5)*3,1+R()*3,R()*3-v*.5)}
  dv.forEach((p,i)=>{if(p.t<=0)return;p.t-=dt;p.v.y-=9*dt;da[i*3]+=p.v.x*dt;da[i*3+1]+=p.v.y*dt;da[i*3+2]+=p.v.z*dt;if(p.t<=0)da[i*3+1]=-9999});
  dust.geometry.attributes.position.needsUpdate=true;
  if(mood==3){for(let i=0;i<3600;i+=3){fa[i+1]-=4*dt;fa[i]+=Math.sin(time+i)*dt;if(fa[i+1]<-8)fa[i+1]+=30}
    flakes.position.set(x,y+4,z-10);flakes.geometry.attributes.position.needsUpdate=true}
  if(ac){wind.g.gain.value=Math.min(.35,v/90);wind.q.frequency.value=250+v*30;crunch.g.gain.value=carve?.18:!air&&v>2?.03:0}
  msgT-=dt;if(msgT<=0)$('msg').textContent='';
  $('hud').textContent=Math.round(v*3.6)+'\nкм/ч'+(race?`\n${(race.t+race.miss*3).toFixed(1)} с\nРекорд: ${best()?best().toFixed(2):'—'}`:'');
}
let last=0;
ren.setAnimationLoop(ms=>{const dt=Math.min(.05,(ms-last)/1000);last=ms;
  if(!paused&&!document.hidden)update(dt,ms/1000);else if(ac){wind.g.gain.value=crunch.g.gain.value=0}
  const y=h(z);
  ground.position.set(0,h(z-200),z-200);tex.offset.y=((-(z-200)*84/684)%1+1)%1;peaks.position.set(x*.8,y,z);aurora.position.set(x,y+Math.sin(ms/1500)*5,z);
  sun.position.set(x-20,y+25,z+8);sun.target.position.set(x,y,z-5);
  cam.position.lerp(d.position.set(x*.95,y+air*.7+4.2,z+8),Math.min(1,dt*6));cam.lookAt(x,y+air*.7+1.4,z-10);
  ren.render(scene,cam)});
setMood();go(0);
