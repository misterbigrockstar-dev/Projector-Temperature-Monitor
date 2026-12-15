(function(){
 "use strict";
 var C=window.PtmCore, provider=window.PtmProvider, version="0.1.0-alpha", lang=C.locale(navigator.language||navigator.userLanguage), ru=lang==="ru";
 var strings=ru?["Версия","Датчики","История температур","Настройки","Диагностика","Включить мониторинг","Остановить мониторинг","Порог предупреждения, °C","Очистить историю","Экспорт CSV","Доступ к датчикам пока не подтверждён","Мониторинг остановлен","Мониторинг активен","Записей","История недоступна","Высокая температура","Только чтение. Фоновая работа и виджет VIDAA пока не подтверждены.","Отчёты не отправляются. Данные хранятся локально.","Подтвердите повторным нажатием","Экспорт не поддерживается браузером","Нет данных"]:["Version","Sensors","Temperature history","Settings","Diagnostics","Start monitoring","Stop monitoring","Warning threshold, °C","Clear history","Export CSV","Sensor access not yet verified","Monitoring stopped","Monitoring active","Samples","History storage unavailable","High temperature","Read only. VIDAA background monitoring and overlay are not verified.","No reports are sent. Data stays local.","Press again to confirm","Export is not supported by this browser","No data"];
 function $(id){return document.getElementById(id);}
 function set(id,text){$(id).textContent=text;}
 document.documentElement.lang=ru?"ru":"en";
 set("version",strings[0]+": "+version);set("sensors-title",strings[1]);set("history-title",strings[2]);set("controls-title",strings[3]);set("diagnostics-title",strings[4]);set("limit-label",strings[7]);set("clear",strings[8]);set("export",strings[9]);set("limitations",strings[16]);set("privacy",strings[17]);
 var store;try{store=window.localStorage;}catch(e){store={getItem:function(){return null;},setItem:function(){throw new Error("storage");}};}
 var history=new C.History(store,Date.now()),active=true,timer=null,generation=0,period=24*3600000,clearUntil=0,values=[],lastRead=0;
 function visible(){return !document.hidden;}
 function draw(){
  var cv=$("chart"),ctx=cv.getContext&&cv.getContext("2d");if(!ctx)return;
  var rows=history.recent(Date.now(),period), groups=Object.create(null), colors=["#69bfff","#ffbc78","#75dfb2","#cfadff"], i=0, min=Infinity,max=-Infinity;
  ctx.clearRect(0,0,cv.width,cv.height);ctx.font="18px Arial";ctx.fillStyle="#aabed0";
  rows.forEach(function(r){r.sensors.forEach(function(x){if(!groups[x.id])groups[x.id]=[];groups[x.id].push([r.time,x.value]);min=Math.min(min,x.value);max=Math.max(max,x.value);});});
  if(!rows.length){ctx.fillText(strings[20],20,35);return;}
  min=Math.floor(min/5)*5-5;max=Math.ceil(max/5)*5+5;
  var end=Date.now(),start=end-period;
  Object.keys(groups).slice(0,8).forEach(function(id){
   ctx.beginPath();ctx.strokeStyle=colors[i%colors.length];ctx.lineWidth=2;
   groups[id].forEach(function(p,j){var x=42+(p[0]-start)/period*(cv.width-55), y=12+(max-p[1])/(max-min)*(cv.height-45);if(j&&p[0]-groups[id][j-1][0]<180000)ctx.lineTo(x,y);else ctx.moveTo(x,y);ctx.rect(x-1,y-1,2,2);});
   ctx.stroke();ctx.fillStyle=colors[i%colors.length];ctx.fillText(id,48+(i%4)*230,cv.height-9-Math.floor(i/4)*19);i++;
  });ctx.fillStyle="#aabed0";ctx.fillText(max+"°",4,18);ctx.fillText(min+"°",4,cv.height-25);
 }
 function render(){
  set("toggle",active?strings[6]:strings[5]);set("state",active?(values.length?strings[12]:strings[10]):strings[11]);
  var box=$("sensors");while(box.firstChild)box.removeChild(box.firstChild);
  if(!values.length)box.textContent="—";
  values.forEach(function(x){var card=document.createElement("div"),v=document.createElement("strong");card.className="sensor";card.textContent=x.id;v.textContent=x.value.toFixed(1)+(x.unit==="C"?" °C":" "+x.unit);card.appendChild(v);box.appendChild(card);});
  set("warning",C.alertSensors(values,Number($("limit").value)).map(function(x){return strings[15]+": "+x.id+" "+x.value.toFixed(1)+" °C";}).join(" | "));
  set("history-state",history.failed?strings[14]:strings[13]+": "+history.rows.length);
  set("diagnostics","Provider: "+provider.name+" | Locale: "+(lang||"und")+" | "+(values.length?strings[12]:strings[10]));
  draw();
 }
 function stop(){generation++;if(timer!==null)clearTimeout(timer);timer=null;values=[];render();}
 function poll(){
  if(!active||!visible())return;
  var token=++generation,finished=false;
  var timeout=setTimeout(function(){finish(new Error("timeout"),[]);},5000);
  function finish(err,raw){if(finished)return;finished=true;clearTimeout(timeout);if(token!==generation||!active||!visible())return;values=err?[]:C.normalize(raw);lastRead=Date.now();if(values.length)history.add(values,lastRead);render();timer=setTimeout(poll,10000);}
  try{provider.read(finish);}catch(e){finish(e,[]);}
 }
 $("toggle").onclick=function(){active=!active;stop();if(active)poll();};
 $("limit").onchange=render;
 [["h1",3600000],["h24",24*3600000],["h7",7*C.DAY]].forEach(function(x){$(x[0]).onclick=function(){period=x[1];["h1","h24","h7"].forEach(function(id){$(id).setAttribute("aria-pressed",id===x[0]?"true":"false");});draw();};});$("h24").setAttribute("aria-pressed","true");
 $("clear").onclick=function(){var now=Date.now();if(now>clearUntil){clearUntil=now+5000;set("clear",strings[18]);setTimeout(function(){if(Date.now()>=clearUntil)set("clear",strings[8]);},5100);return;}history.clear();clearUntil=0;set("clear",strings[8]);render();};
 $("export").onclick=function(){try{var a=document.createElement("a");if(!("download" in a)||!window.Blob||!window.URL||!URL.createObjectURL)throw new Error("unsupported");var url=URL.createObjectURL(new Blob([C.csv(history.recent(Date.now(),7*C.DAY))],{type:"text/csv;charset=utf-8"}));a.href=url;a.download="PTM-VIDAA.csv";document.body.appendChild(a);a.click();document.body.removeChild(a);setTimeout(function(){URL.revokeObjectURL(url);},1000);}catch(e){set("history-state",strings[19]);}};
 document.addEventListener("visibilitychange",function(){stop();if(active&&visible())poll();});
 window.addEventListener("pagehide",stop);
 document.addEventListener("keydown",function(e){
  var key=e.keyCode;if([37,38,39,40].indexOf(key)<0)return;
  if(document.activeElement&&document.activeElement.tagName==="SELECT")return;
  var list=Array.prototype.slice.call(document.querySelectorAll("button,select")),index=list.indexOf(document.activeElement);
  e.preventDefault();list[(index<0?0:(index+(key===37||key===38?-1:1)+list.length)%list.length)].focus();
 });
 $("toggle").focus();render();poll();
}());
