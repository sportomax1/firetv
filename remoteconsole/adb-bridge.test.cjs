const assert=require("node:assert/strict");
const {Trigger,parse,remotePath}=require("./adb-bridge.cjs");
const path="/dev/input/event4";
assert.equal(remotePath('add device 1: /dev/input/event4\n  name: "Amazon Fire TV Remote"\nadd device 2: /dev/input/event3'),path);
assert.deepEqual(parse("[ 681115.156669] /dev/input/event4: EV_KEY KEY_KPENTER DOWN",path),{time:681115157,key:"KEY_KPENTER",state:"DOWN"});
assert.equal(parse("[ 681115.156669] /dev/input/event3: EV_KEY KEY_KPENTER DOWN",path),null);
assert.deepEqual(parse("[ 681115.256533] EV_KEY KEY_KPENTER UP",path),{time:681115257,key:"KEY_KPENTER",state:"UP"});
assert.equal(parse("[ 681115.256533] EV_MSC MSC_SCAN 00070058",path),null);
const t=new Trigger();
function press(time,key="KEY_KPENTER",hold=80){assert.equal(t.accept({key,state:"DOWN",time}),false);return t.accept({key,state:"UP",time:time+hold});}
for(let r=0;r<2;r++)for(let i=0;i<4;i++)assert.equal(press(100+r*2000+i*200),i===3);
t.reset();press(100);press(300,"KEY_UP");for(let i=0;i<4;i++)assert.equal(press(500+i*200),i===3);
t.reset();press(100);press(1400);press(1600,"KEY_KPENTER",900);for(let i=0;i<4;i++)assert.equal(press(2700+i*200),i===3);
t.reset();t.accept({key:"KEY_KPENTER",state:"DOWN",time:100});t.accept({key:"KEY_KPENTER",state:"REPEAT",time:300});assert.equal(t.accept({key:"KEY_KPENTER",state:"UP",time:400}),false);
for(let i=0;i<4;i++)assert.equal(press(600+i*200),i===3);
console.log("ADB remote parser and trigger tests passed");
