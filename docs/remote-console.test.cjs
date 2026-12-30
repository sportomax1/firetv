const assert=require("node:assert/strict");
const Sequence=require("./remote-console.js");
let s=new Sequence();
function press(code,t,hold=80){assert.equal(s.accept(code,0,0,t,t),false);return s.accept(code,1,0,t,t+hold);}
for(let round=0;round<2;round++)for(let i=0;i<4;i++)assert.equal(press(23,100+round*2000+i*200),i===3);
s.reset();assert.equal(press(23,100),false);assert.equal(press(19,300),false);
for(let i=0;i<4;i++)assert.equal(press(23,500+i*200),i===3);
s.reset();assert.equal(press(23,100),false);assert.equal(press(23,1500),false);
assert.equal(press(23,1700,800),false);
for(let i=0;i<4;i++)assert.equal(press(i%2?66:23,2700+i*200),i===3);
s.reset();assert.equal(s.accept(23,0,0,100,100),false);assert.equal(s.accept(23,0,1,100,300),false);assert.equal(s.accept(23,1,0,100,400),false);
for(let i=0;i<4;i++)assert.equal(press(23,500+i*200),i===3);
console.log("Remote console sequence tests passed");
