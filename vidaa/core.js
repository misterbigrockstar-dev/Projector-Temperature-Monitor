/* PTM VIDAA: platform-independent read-only monitoring core, ES5. */
(function(root,factory){if(typeof module==="object"&&module.exports)module.exports=factory();else root.PtmCore=factory();}(this,function(){
 "use strict";
 var DAY=86400000, CAP=10080, KEY="ptm.vidaa.history.v1";
 function normalize(raw){
  var out=[], seen=Object.create(null), i,x,unit,v,id;
  if(!Array.isArray(raw))return out;
  for(i=0;i<Math.min(raw.length,64);i++){
   x=raw[i];if(!x||typeof x.id!=="string"||! /^[A-Za-z0-9_.-]{1,48}$/.test(x.id)||seen[x.id])continue;
   if(typeof x.value!=="number"||!isFinite(x.value))continue;
   unit=x.unit;v=x.value;id=x.id;
   if(unit==="mC"){v/=1000;unit="C";}
   if(unit==="C"&&(v< -40||v>150))continue;
   if(unit==="rpm"&&(v<0||v>100000))continue;
   if(unit==="%"&&(v<0||v>100))continue;
   if(unit!=="C"&&unit!=="rpm"&&unit!=="%")continue;
   seen[id]=true;out.push({id:id,unit:unit,value:v});
  }
  return out;
 }
 function prune(rows,now){
  if(!Array.isArray(rows))return [];
  var out=rows.filter(function(x){return x&&typeof x.time==="number"&&isFinite(x.time)&&x.time>=now-7*DAY&&x.time<=now&&normalize(x.sensors).some(function(y){return y.unit==="C";});}).map(function(x){return {time:x.time,sensors:normalize(x.sensors).filter(function(y){return y.unit==="C";})};});
  out.sort(function(a,b){return a.time-b.time;});
  var spaced=[];out.forEach(function(x){if(!spaced.length||x.time-spaced[spaced.length-1].time>=60000)spaced.push(x);});return spaced.slice(-CAP);
 }
 function History(storage,now){
  this.storage=storage;this.rows=[];this.failed=false;
  try{var text=storage.getItem(KEY);if(text&&text.length<=8*1024*1024)this.rows=prune(JSON.parse(text),now);}catch(e){this.failed=true;}
 }
 History.prototype.save=function(){try{this.storage.setItem(KEY,JSON.stringify(this.rows));this.failed=false;}catch(e){this.failed=true;}};
 History.prototype.add=function(raw,now){
  this.rows=prune(this.rows,now);
  var v=normalize(raw).filter(function(x){return x.unit==="C";});
  if(!v.length||this.rows.length&&now-this.rows[this.rows.length-1].time<60000)return false;
  this.rows.push({time:now,sensors:v});this.rows=this.rows.slice(-CAP);this.save();return true;
 };
 History.prototype.clear=function(){this.rows=[];this.save();};
 History.prototype.recent=function(now,period){return prune(this.rows,now).filter(function(x){return x.time>=now-period;});};
 function csv(rows){var lines=["timestamp_utc,sensor,temperature_c"];rows.forEach(function(r){r.sensors.forEach(function(x){lines.push(new Date(r.time).toISOString()+","+x.id+","+x.value);});});return lines.join(String.fromCharCode(10))+String.fromCharCode(10);}
 function locale(tag){var l=String(tag||"").toLowerCase().split(/[-_]/)[0];return /^[a-z]{2,3}$/.test(l)?l:"";}
 function alertSensors(raw,limit){return normalize(raw).filter(function(x){return x.unit==="C"&&x.value>=limit;});}
 return {normalize:normalize,History:History,prune:prune,csv:csv,locale:locale,alertSensors:alertSensors,DAY:DAY,CAP:CAP};
}));
