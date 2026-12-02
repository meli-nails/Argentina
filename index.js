// SOLO SYSTEM — Core rules engine. This module is intentionally separate from the UI.
export const STORAGE_KEY = "solo-system-core-v2";
export const ATTRIBUTES = ["Fuerza","Vitalidad","Agilidad","Inteligencia","Percepción","Voluntad"];
export const QUESTS = [
 {id:"body",title:"Activación física",category:"VITALIDAD",description:"Completa 20 minutos de caminata a ritmo cómodo o tu entrenamiento habitual adaptado a tu nivel. No entrenes con dolor.",reward:35,attribute:"Vitalidad",proof:"Registro de actividad o breve informe de entrenamiento",deadline:"HOY · 21:00",kind:"evidence"},
 {id:"focus",title:"Entrenamiento de enfoque",category:"INTELIGENCIA",description:"Realiza un bloque de estudio concentrado de 25 minutos. Al terminar, responde la prueba de recuperación activa.",reward:30,attribute:"Inteligencia",proof:"Resumen de 5 líneas + prueba de conocimiento",deadline:"HOY · 20:00",kind:"evidence"},
 {id:"discipline",title:"Control del entorno",category:"VOLUNTAD",description:"Ordena tu espacio de estudio o trabajo y elimina tres distracciones concretas.",reward:20,attribute:"Voluntad",proof:"Foto del resultado o lista concreta de cambios",deadline:"HOY · 22:00",kind:"evidence"},
 {id:"read",title:"Expansión de conocimiento",category:"PERCEPCIÓN",description:"Lee o estudia durante 15 minutos un tema que no domines. Escribe tres ideas que puedas explicar sin mirar.",reward:25,attribute:"Percepción",proof:"Tres ideas redactadas con tus palabras",deadline:"HOY · 22:30",kind:"evidence"}
];
export const TRIALS = [
 {q:"¿Qué método ayuda más a comprobar que realmente comprendiste un tema?",a:["Releerlo muchas veces","Explicarlo sin mirar el material","Subrayar todo el texto","Dejarlo para mañana"],correct:1,why:"La recuperación activa obliga a reconstruir la información sin apoyo."},
 {q:"Si una misión no se completa por una emergencia real, ¿qué corresponde?",a:["Ocultarlo para conservar la racha","Compensarlo sin dormir","Registrar la incidencia y solicitar revisión","Inventar una evidencia"],correct:2,why:"El Sistema registra incidencias justificadas sin premiar falsificaciones ni castigar necesidades básicas."},
 {q:"¿Qué dato hace más útil un registro de entrenamiento?",a:["Solo decir «entrené»","Una duración y actividad concretas","Una frase motivacional","Un número inventado"],correct:1,why:"Un registro concreto permite revisar qué actividad se realizó, aunque no demuestra por sí solo que ocurrió."},
 {q:"¿Cuál es una señal de progreso sostenible?",a:["Entrenar con dolor","Aumentar todo de golpe","Mejorar gradualmente y recuperarse","Dormir menos para hacer más"],correct:2,why:"La adaptación progresiva y la recuperación son parte del entrenamiento."}
];
export function freshState(){
 const stats=Object.fromEntries(ATTRIBUTES.map(a=>[a,5]));
 return {version:2,level:1,xp:0,totalXp:0,points:0,stats,streak:0,lastStreakDay:null,dayKey:localDay(),missions:[],history:[],submissions:[],approved:0,failed:0,trial:{date:null,question:null,answered:false},sound:true};
}
export function localDay(date=new Date()){return [date.getFullYear(),String(date.getMonth()+1).padStart(2,"0"),String(date.getDate()).padStart(2,"0")].join("-")}
export function createDailyQuests(day=localDay()){
 return QUESTS.map(q=>({...q,status:"assigned",assignedDay:day,submission:null}));
}
export function normalizeState(raw){
 const base=freshState(); if(!raw||typeof raw!=="object")return {...base,missions:createDailyQuests()};
 const merged={...base,...raw,stats:{...base.stats,...(raw.stats||{})}};
 if(!Array.isArray(merged.missions)||!merged.missions.length)merged.missions=createDailyQuests();
 if(!Array.isArray(merged.history))merged.history=[];
 if(!Array.isArray(merged.submissions))merged.submissions=[];
 return merged;
}
export function levelRequirement(level){return 100+Math.max(0,level-1)*25}
export function addVerifiedReward(state,missionId){
 const m=state.missions.find(x=>x.id===missionId); if(!m||m.status!=="approved")return {ok:false};
 state.xp+=m.reward;state.totalXp+=m.reward;state.approved++;
 while(state.xp>=levelRequirement(state.level)){state.xp-=levelRequirement(state.level);state.level++;state.points+=3;state.history.unshift({type:"level",text:"Nivel "+state.level+" alcanzado · +3 puntos",at:new Date().toISOString()})}
 state.history.unshift({type:"reward",text:"Recompensa validada: "+m.title+" · +"+m.reward+" EXP",at:new Date().toISOString()});
 return {ok:true,reward:m.reward};
}
export function submitQuest(state,missionId,note,fileMeta){
 const m=state.missions.find(x=>x.id===missionId);
 if(!m||m.status!=="assigned")return {ok:false,error:"Esta misión ya fue presentada o no está disponible."};
 if(!note||note.trim().length<25)return {ok:false,error:"Describe el resultado con al menos 25 caracteres."};
 if(!fileMeta)return {ok:false,error:"Adjunta una evidencia antes de presentar la misión."};
 const submission={id:crypto.randomUUID?crypto.randomUUID():String(Date.now()),missionId,note:note.trim(),fileName:fileMeta.name,fileType:fileMeta.type,fileSize:fileMeta.size,submittedAt:new Date().toISOString(),status:"declared"};
 m.status="declared";m.submission=submission.id;state.submissions.unshift(submission);
 state.history.unshift({type:"submission",text:"Declaración presentada: "+m.title+" · pendiente de validación",at:submission.submittedAt});
 return {ok:true,submission};
}
export function answerTrial(state,trialIndex,choice){
 const t=TRIALS[trialIndex];if(!t)return {ok:false};
 const correct=choice===t.correct;
 state.trial={date:localDay(),question:trialIndex,answered:true,correct,explanation:t.why};
 state.history.unshift({type:"trial",text:correct?"Prueba de juicio superada":"Prueba de juicio fallida",at:new Date().toISOString()});
 // Trial score is a knowledge result, not proof of real-world mission completion.
 return {ok:true,correct,explanation:t.why};
}
export function rotateDay(state){
 const today=localDay();
 if(state.dayKey===today)return false;
 const pending=state.missions.filter(m=>m.status==="assigned");
 if(pending.length){state.history.unshift({type:"failure",text:pending.length+" misión(es) no presentadas al cierre del día",at:new Date().toISOString()});state.failed+=pending.length}
 state.dayKey=today;state.missions=createDailyQuests(today);state.trial={date:null,question:null,answered:false};return true;
}
export function recordActiveDay(state){
 const today=localDay();if(state.lastStreakDay===today)return;
 const yesterday=new Date();yesterday.setDate(yesterday.getDate()-1);
 state.streak=state.lastStreakDay===localDay(yesterday)?state.streak+1:1;state.lastStreakDay=today;
}
export function rankFor(level){return level>=50?"S":level>=35?"A":level>=25?"B":level>=15?"C":level>=8?"D":"E"}
