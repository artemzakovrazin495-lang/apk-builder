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
// рельеф: ровная трасса, по краям мягкие сугробы
const bump=(x,z)=>Math.min(1,Math.max(0,(Math.abs(x)-7)/8))*(1.3*Math.sin(x*.23+z*.07)*Math.sin(z*.11-x*.05)+.3*Math.sin(x*.7+z*.2)*Math.sin(z*.45)+.5);
const snow=(x,z)=>h(z)+bump(x,z);
const gg=new T.PlaneGeometry(240,600,120,300).rotateX(-Math.PI/2), gp=gg.attributes.position;
const ground=new T.Mesh(gg,new T.MeshStandardMaterial({color:0xeef3ff,roughness:.95}));
ground.receiveShadow=true;ground.frustumCulled=false;scene.add(ground);
let gz=1e9;
function shape(z){const n=Math.round((z-240)/20)*20;if(n==gz)return;gz=n;
  for(let i=0;i<gp.count;i++)gp.setY(i,snow(gp.getX(i),gp.getZ(i)+gz));
  gp.needsUpdate=true;gg.computeVertexNormals();ground.position.z=gz;
  ground.material.map.offset.y=ground.material.bumpMap.offset.y=((-gz/4)%1+1)%1}

// лыжник: фигура человека, общая для игрока и ботов
const cap=(r,l)=>new T.CapsuleGeometry(r,l,4,10);
function makeSkier(jacket,pants){const g=new T.Group(),body=new T.Group();g.rotation.order='YXZ';g.add(body);scene.add(g);
  for(const s of[-1,1]){
    mesh(box(.14,.06,1.9),0x263357,s*.21,.05,-.1,g);mesh(cap(.11,.14),0x222831,s*.21,.22,0,g);
    mesh(cap(.11,.32),pants,s*.21,.52,-.06,body).rotation.x=.25;
    mesh(cap(.13,.3),pants,s*.17,.93,0,body).rotation.x=-.3}
  mesh(ball(.21),pants,0,1.1,.05,body);mesh(cap(.25,.42),jacket,0,1.45,0,body);
  mesh(cap(.16,.22),0xffd02e,0,1.48,.28,body);
  mesh(ball(.17),0xf0c0a0,0,1.96,-.02,body);
  mesh(new T.SphereGeometry(.21,14,8,0,Math.PI*2,0,Math.PI*.55),0x34508f,0,1.99,0,body);
  mesh(box(.3,.09,.08),0xffa020,0,1.99,-.18,body);
  const arms=[-1,1].map(s=>{const a=new T.Group();a.position.set(s*.32,1.65,0);body.add(a);
    mesh(cap(.09,.25),jacket,s*.08,-.17,0,a).rotation.z=s*.35;
    mesh(cap(.075,.25),jacket,s*.16,-.47,-.1,a).rotation.x=.6;
    mesh(ball(.08),0x222831,s*.17,-.62,-.22,a);
    mesh(cyl(.02,.02,1.25),0x555a66,s*.2,-1.1,.05,a).rotation.x=-.45;return a});
  return{g,body,arms}}
const me=makeSkier(0xb693e6,0xff8a2a), skier=me.g, body=me.body, arms=me.arms;
// парашют
const para=new T.Group();skier.add(para);para.visible=false;
for(let i=0;i<8;i++){const m=mesh(new T.SphereGeometry(2.4,4,6,i*Math.PI/4,Math.PI/4,0,1.1),i%2?0xff5a36:0xffffff,0,3.4,0,para);m.material.side=2}
for(const s of[-1,1]){const l=mesh(cyl(.012,.012,3.1),0x222831,s*.95,3.1,0,para);l.rotation.z=-s*.6}
// боты
const bots=[[0x2f7de1,0x222831],[0xe0322f,0x39414f],[0x2fae66,0x1d2740],[0xffc21a,0x5a3d8a]].map(([j,p],i)=>({...makeSkier(j,p),x:0,z:-1e9,v:12+i*2,p:i*1.7,air:0,vy:0}));
// закрытые кабинки: одна ветка вверх, другая вниз
const cabins=Array.from({length:10},(_,i)=>{const g=new T.Group();
  mesh(cap(.9,.5),0xc92f36,0,0,0,g);mesh(box(1.84,.7,1.84),0x1c2b45,0,.15,0,g);
  mesh(box(1.5,.15,1.5),0xe8edf5,0,1.2,0,g);mesh(box(.1,1,.1),0x333844,0,1.7,0,g);
  scene.add(g);return{g,q:-i*42,dir:i%2?1:-1}});
// небо: градиент и солнце
const skyU={top:{value:new T.Color()},hor:{value:new T.Color()},sunC:{value:new T.Color()}};
const dome=new T.Mesh(new T.SphereGeometry(800,32,16),new T.ShaderMaterial({uniforms:skyU,side:1,depthWrite:false,
  vertexShader:'varying vec3 p;void main(){p=position;gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}',
  fragmentShader:`uniform vec3 top,hor,sunC;varying vec3 p;void main(){vec3 n=normalize(p);
    vec3 c=mix(hor,top,pow(max(n.y,0.),.55));float d=max(dot(n,normalize(vec3(-.45,.3,-.85))),0.);
    c+=sunC*(pow(d,900.)*2.+pow(d,12.)*.25);gl_FragColor=vec4(c,1.);
    #include <colorspace_fragment>
  }`}));
scene.add(dome);
ren.toneMapping=T.ACESFilmicToneMapping;ren.toneMappingExposure=1.15;
// искры на снегу
ground.material.onBeforeCompile=sh=>{
  sh.vertexShader='varying vec3 vW;\n'+sh.vertexShader.replace('#include <begin_vertex>','#include <begin_vertex>\nvW=(modelMatrix*vec4(transformed,1.)).xyz;');
  sh.fragmentShader='varying vec3 vW;\n'+sh.fragmentShader.replace('#include <tonemapping_fragment>',`
    float n=fract(sin(dot(floor(vW.xz*14.),vec2(12.99,78.23)))*43758.5);
    float sp=step(.994,fract(n+dot(normalize(cameraPosition-vW),vec3(7.,5.,3.))));
    gl_FragColor.rgb+=sp*1.5*smoothstep(35.,4.,distance(cameraPosition,vW));
    #include <tonemapping_fragment>`)};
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
  trees[i]={x,z,s:.7+R()*.8};tiers.forEach(m=>put(m,i,x,snow(x,z)-.2,z,trees[i].s))}
const peaks=new T.Group(); scene.add(peaks);
for(let i=0;i<16;i++){const x=(i-7.5)*60,r=60+R()*50,z=-430-R()*80;
  const a=mesh(new T.ConeGeometry(r,r*1.3,5),0x7f8fc0,x,r*.4-50,z,peaks);
  const b=mesh(new T.ConeGeometry(r*.4,r*.52,5),0xffffff,x,a.position.y+r*.4,z,peaks);a.castShadow=b.castShadow=false}
const ramps=Array.from({length:6},()=>mesh(box(5,.25,4),0xc4d8ff));
const gates=Array.from({length:20},(_,i)=>{const g=new T.Group(),c=i%2?0x2266ff:0xee2b3b;
  for(const x of[-3,3]){mesh(cyl(.09,.09,2.4),c,x,1.2,0,g);mesh(box(.8,.55,.05),c,x*.87,2,0,g)}scene.add(g);return g});

// фактура: вельвет и зерно
function canvasTex(draw){const c=document.createElement('canvas');c.width=c.height=256;draw(c.getContext('2d'));
  const t=new T.CanvasTexture(c);t.wrapS=t.wrapT=T.RepeatWrapping;t.repeat.set(60,150);t.anisotropy=8;return t}
ground.material.map=canvasTex(g=>{g.fillStyle='#fff';g.fillRect(0,0,256,256);g.fillStyle='#e8eefb';for(let i=0;i<256;i+=12)g.fillRect(i,0,5,256)});
ground.material.map.colorSpace=T.SRGBColorSpace;
ground.material.bumpMap=canvasTex(g=>{g.fillStyle='#888';g.fillRect(0,0,256,256);
  for(let i=0;i<256;i+=12){g.fillStyle='#bbb';g.fillRect(i,0,6,256)}
  for(let i=0;i<2500;i++){g.fillStyle=R()<.5?'#555':'#ccc';g.fillRect(R()*256,R()*256,3,3)}});
ground.material.bumpScale=2;
// подъёмник и вешки
const towers=Array.from({length:7},()=>{const g=new T.Group();
  mesh(cyl(.2,.3,9),0x59606e,0,4.5,0,g);mesh(box(3,.2,.2),0x59606e,0,9,0,g);
  for(const s of[-1.4,1.4]){mesh(box(.05,.05,61.5),0x333844,s,9+h(-30),-30,g).rotation.x=TILT;}
  scene.add(g);return g});
const flags=Array.from({length:24},()=>mesh(cyl(.05,.05,1.6),0xe0322f));
// колея, снежная пыль, снегопад, сияние
const rim=inst(box(.08,.07,.65),0xffffff,900);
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
const SKY=[[0xf4a98a,0xffb070,2,1],[0x86c5f5,0xfff1dd,1.9,1.1],[0x0b1435,0x8fb0ff,.8,.55],[0xaeb9c9,0xdde4ff,.9,1.2]];
let mood=1;
function setMood(){const[bg,c,i,a]=SKY[mood];scene.background=new T.Color(bg);skyU.hor.value.set(bg);skyU.top.value.set([0x4a4f8c,0x1f6fd0,0x02061a,0x7f8ca3][mood]);skyU.sunC.value.set([0xffc080,0xfff2d0,0x6070a0,0x000000][mood]);scene.fog=new T.Fog(bg,mood==3?20:60,mood==3?130:520);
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
let fp=false,chute=false,flip=0,flipping=false,score=0,mult=1,zone=0,x=0,z=0,v=0,a=0,air=0,vy=0,crouch=0,push=0,steer=0,brake=0,hit=0,msgT=0,race=null,paused=false;
const say=t=>{$('msg').textContent=t;msgT=2};
const best=()=>+(localStorage.getItem('skiBest')||0);
function go(n){zone=n;x=0;z=-n*3000;v=0;a=0;air=0;vy=0;crouch=0;
  for(let i=0;i<N;i++)tree(i,z+15-R()*520);
  ramps.forEach((r,i)=>{r.visible=n==2;r.position.set(i?(R()-.5)*18:0,h(z-45-i*45)+.3,z-45-i*45);r.rotation.x=.12});
  gates.forEach((g,i)=>{g.visible=n==3;const gz=z-40-i*28,gx=i%2?5:-5;g.position.set(gx,h(gz),gz)});
  towers.forEach((t,i)=>{const q=z+20-i*60;t.position.set(-22,h(q),q)});
  flags.forEach((f,i)=>{const q=z-(i>>1)*16;f.position.set(i%2?13:-13,h(q)+.8,q)});
  score=0;mult=1;chute=false;flip=0;flipping=false;bots.forEach(b=>b.z=1e9);
  race=n==3?{t:0,i:0,miss:0,done:false}:null;
  for(let i=0;i<TR;i++){put(trail,i,0,-9999,0);put(rim,i,0,-9999,0)}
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
$('salto').onpointerdown=()=>{if(air>.3&&!chute&&!flipping)flipping=true};
$('chute').onpointerdown=()=>{if(flipping)return;if(air)chute=!chute;else{vy=17;air=.01;chute=true}};
$('view').onclick=()=>{fp=!fp;body.children.forEach(c=>c.visible=!fp||arms.includes(c));$('view').textContent=fp?'Вид: от 1 лица':'Вид: сзади'};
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
  if(flipping){flip+=dt*9;if(flip>=Math.PI*2){flipping=false;flip=0;score+=500*mult;mult=Math.min(5,mult+1);say('Сальто! +'+500)}}
  if(air){vy-=15*dt;if(chute&&vy<-3)vy=-3;air+=vy*dt;if(air<=0){air=0;vy=0;chute=false;thud();buzz();
    if(flipping){if(flip<5.3){v*=.25;mult=1;say('Падение!')}flipping=false;flip=0}}}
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
  const y=snow(x,z)+air;
  skier.position.set(x,y+1.1*(1-Math.cos(flip)),z-1.1*Math.sin(flip));skier.rotation.set(TILT+flip,-a,0);
  para.visible=chute&&vy<3;
  const tuck=crouch||(air&&!chute)?1:0;
  body.rotation.z+=(-steer*.4-body.rotation.z)*dt*8;
  body.scale.y+=((tuck?.72:1)-body.scale.y)*dt*10;
  body.rotation.x+=((tuck?-.3:-.1)-body.rotation.x)*dt*8;
  skier.children.forEach(c=>{if(c!==body&&c!==para)c.rotation.z=-steer*.25});
  arms.forEach(m=>m.rotation.x=push>0?Math.sin((.6-push)/.6*Math.PI*2)*1.1:tuck?.9:0);
  if(!air&&v>1){const n=Math.ceil(v*dt/.5);
    for(let k=0;k<n;k++){const bz=z+(pz-z)*k/n;for(const s of[-.22,.22]){put(rim,ti%TR,x+Math.cos(a)*s*1.6-(z-bz)*Math.tan(a),snow(x,bz)+.03,bz+Math.sin(a)*s*1.6,1,-a,TILT);put(trail,ti++%TR,x+Math.cos(a)*s-(z-bz)*Math.tan(a),snow(x,bz)+.03,bz+Math.sin(a)*s,1,-a,TILT)}}}
  const carve=!air&&v>6&&(Math.abs(steer)>.5||brake>.3);
  if(carve)for(let k=0;k<6;k++){const i=di++%300;da.set([x+(R()-.5),y+.1,z+R()],i*3);dv[i].t=.7;dv[i].v.set(-steer*5+(R()-.5)*3,1+R()*3,R()*3-v*.5)}
  dv.forEach((p,i)=>{if(p.t<=0)return;p.t-=dt;p.v.y-=9*dt;da[i*3]+=p.v.x*dt;da[i*3+1]+=p.v.y*dt;da[i*3+2]+=p.v.z*dt;if(p.t<=0)da[i*3+1]=-9999});
  dust.geometry.attributes.position.needsUpdate=true;
  if(mood==3){for(let i=0;i<3600;i+=3){fa[i+1]-=4*dt;fa[i]+=Math.sin(time+i)*dt;if(fa[i+1]<-8)fa[i+1]+=30}
    flakes.position.set(x,y+4,z-10);flakes.geometry.attributes.position.needsUpdate=true}
  if(ac){wind.g.gain.value=Math.min(.35,v/90);wind.q.frequency.value=250+v*30;crunch.g.gain.value=carve?.18:!air&&v>2?.03:0}
  for(const b of bots){if(b.z>z+25||b.z<z-160){b.z=z-20-R()*90;b.x=(R()-.5)*20}
    b.p+=dt;const turn=Math.sin(b.p)*.45;b.x=Math.max(-14,Math.min(14,b.x+Math.sin(turn)*b.v*dt));b.z-=Math.cos(turn)*b.v*dt;
    if(!b.air&&R()<dt*.15){b.vy=6;b.air=.01}if(b.air){b.vy-=15*dt;b.air=Math.max(0,b.air+b.vy*dt)}
    b.g.position.set(b.x,snow(b.x,b.z)+b.air,b.z);b.g.rotation.set(TILT,-turn,0);b.body.rotation.z=-turn*.6}
  for(const c of cabins){c.q+=c.dir*6*dt;const q=z+40-((z+40-c.q)%420+420)%420;c.q=q;c.g.position.set(-22+c.dir*1.4,h(q)+7,q)}
  msgT-=dt;if(msgT<=0)$('msg').textContent='';
  $('hud').textContent=Math.round(v*3.6)+'\nкм/ч'+(race?`\n${(race.t+race.miss*3).toFixed(1)} с\nРекорд: ${best()?best().toFixed(2):'—'}`:'');
}
let last=0;
ren.setAnimationLoop(ms=>{const dt=Math.min(.05,(ms-last)/1000);last=ms;
  if(!paused&&!document.hidden)update(dt,ms/1000);else if(ac){wind.g.gain.value=crunch.g.gain.value=0}
  const y=snow(x,z);
  shape(z);peaks.position.set(x*.8,y,z);aurora.position.set(x,y+Math.sin(ms/1500)*5,z);
  sun.position.set(x-20,y+25,z+8);sun.target.position.set(x,y,z-5);
  if(fp){cam.position.set(x,y+air+1.95,z-.1);cam.lookAt(x+Math.sin(a)*10,y+air-.3,z-Math.cos(a)*10);if(flip)cam.rotateX(flip)}
  else{cam.position.lerp(d.position.set(x*.95,y+air*.7+4.2,z+8),Math.min(1,dt*6));cam.lookAt(x,y+air*.7+1.4,z-10)}
  dome.position.copy(cam.position);
  ren.render(scene,cam)});
setMood();go(0);
