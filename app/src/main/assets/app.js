const $=s=>document.querySelector(s);
const fa=n=>new Intl.NumberFormat('fa-IR').format(n);
const KEY='mindkeep-v1';
let data=JSON.parse(localStorage.getItem(KEY)||'{"notes":[],"streak":0,"lastDay":""}');
const save=()=>{localStorage.setItem(KEY,JSON.stringify(data));render()};
const today=()=>new Date().toISOString().slice(0,10);
const addDays=(d,n)=>{const x=new Date(d+'T12:00:00');x.setDate(x.getDate()+n);return x.toISOString().slice(0,10)};
const esc=s=>String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
document.querySelectorAll('.tab').forEach(b=>b.onclick=()=>show(b.dataset.tab));
document.querySelectorAll('[data-go]').forEach(b=>b.onclick=()=>show(b.dataset.go));
function show(id){document.querySelectorAll('.page').forEach(p=>p.classList.toggle('active',p.id===id));document.querySelectorAll('.tab').forEach(t=>t.classList.toggle('active',t.dataset.tab===id));render()}
$('#learnForm').onsubmit=e=>{
 e.preventDefault();const title=$('#topic').value.trim();if(!title)return;
 const now=today();
 if(data.lastDay!==now){data.streak=data.lastDay===addDays(now,-1)?(data.streak||0)+1:1;data.lastDay=now}
 data.notes.unshift({id:Date.now(),title,note:$('#note').value.trim(),question:$('#question').value.trim(),answer:$('#answer').value.trim(),created:now,review:0,due:addDays(now,1),mastered:false});
 e.target.reset();save();show('review');
};
// Deliberately no network fallback: local inference will be connected through a
// narrow Android bridge after the native llama.cpp engine is integrated.
function runAI(){
 const status=$('#aiStatus');
 status.textContent='هوش مصنوعی محلی هنوز در حال آماده‌سازی است؛ فعلاً هیچ متنی به اینترنت یا سرور ارسال نمی‌شود.';
}
$('#aiSummarize').onclick=runAI;
$('#aiFlashcard').onclick=runAI;
function dueNotes(){return data.notes.filter(n=>!n.mastered&&n.due<=today())}
function render(){
 const due=dueNotes();
 $('#streak').textContent=fa(data.streak||0);$('#learnedCount').textContent=fa(data.notes.length);
 $('#dueCount').textContent=fa(due.length);$('#masteredCount').textContent=fa(data.notes.filter(n=>n.mastered).length);
 $('#notesList').innerHTML=data.notes.length?data.notes.map(n=>`<article class="note-card"><h3>${esc(n.title)}</h3><p>${esc(n.note||'برای این یادگیری خلاصه‌ای ثبت نشده است.')}</p><div class="meta">ثبت‌شده: ${esc(n.created)} · مرور ${fa(n.review)} بار</div></article>`).join(''):'<div class="empty">هنوز یادگیری ثبت نکردی. اولین موضوعت رو اضافه کن.</div>';
 renderReview();renderQuiz();
}
function renderReview(){
 const n=dueNotes()[0];
 if(!n){$('#reviewArea').innerHTML='<div class="empty">🎉 فعلاً مروری نداری!<br>یک موضوع جدید ثبت کن یا بعداً برگرد.</div>';return}
 $('#reviewArea').innerHTML=`<article class="review-card"><span class="eyebrow">یادآوری · ${fa(dueNotes().length)} مورد باقی‌مانده</span><h3>${esc(n.title)}</h3><p>${esc(n.question||'بدون نگاه کردن به یادداشت، سه نکته‌ای را که درباره این موضوع به خاطر داری بیان کن.')}</p><button class="primary" id="reveal">نمایش یادداشت و پاسخ</button><div id="revealed" hidden><p>${esc(n.note||'خلاصه‌ای ثبت نشده است.')}</p>${n.answer?`<div class="feedback">پاسخ: ${esc(n.answer)}</div>`:''}<div class="controls"><button id="again">نیاز به مرور دوباره</button><button class="known" id="known">بلدم ✓</button></div></div></article>`;
 $('#reveal').onclick=()=>{$('#revealed').hidden=false;$('#reveal').hidden=true};
 $('#again').onclick=()=>{n.due=addDays(today(),1);n.review++;save()};
 $('#known').onclick=()=>{n.review++;const intervals=[3,7,14,30];if(n.review>=5)n.mastered=true;else n.due=addDays(today(),intervals[Math.min(n.review-1,3)]);save()};
}
const questions=[
 {q:'کدام بخش سلول بیشتر انرژی مورد نیاز آن را تولید می‌کند؟',a:['هسته','میتوکندری','ریبوزوم','غشای سلولی'],c:1,e:'میتوکندری با فرایندهای سوخت‌وساز، بخش زیادی از ATP سلول را تولید می‌کند.'},
 {q:'کدام سیاره به سیاره سرخ معروف است؟',a:['زهره','مشتری','مریخ','عطارد'],c:2,e:'وجود اکسید آهن در سطح مریخ، رنگ سرخ‌مانند آن را ایجاد می‌کند.'},
 {q:'واحد پایه اندازه‌گیری نیرو در SI چیست؟',a:['ژول','نیوتن','وات','پاسکال'],c:1,e:'نیرو در دستگاه SI با نیوتن اندازه‌گیری می‌شود.'},
 {q:'کدام اقیانوس بزرگ‌ترین اقیانوس زمین است؟',a:['اطلس','هند','منجمد شمالی','آرام'],c:3,e:'اقیانوس آرام بزرگ‌ترین و عمیق‌ترین اقیانوس زمین است.'},
 {q:'فرایند تبدیل آب مایع به بخار چه نام دارد؟',a:['میعان','تبخیر','انجماد','ذوب'],c:1,e:'در تبخیر، مولکول‌های سطح مایع انرژی می‌گیرند و وارد حالت گاز می‌شوند.'}
];
let qi=0;
function renderQuiz(){
 const q=questions[qi%questions.length];
 $('#quizArea').innerHTML=`<article class="quiz-card"><span class="eyebrow">پرسش ${fa(qi+1)} · دانش عمومی</span><h3>${q.q}</h3><div class="answers">${q.a.map((a,i)=>`<button class="answer" data-answer="${i}">${fa(i+1)}. ${a}</button>`).join('')}</div><div id="quizFeedback"></div><div class="controls"><button id="nextQ">سؤال بعدی ←</button></div></article>`;
 document.querySelectorAll('[data-answer]').forEach(b=>b.onclick=()=>{const ok=Number(b.dataset.answer)===q.c;$('#quizFeedback').innerHTML=`<p class="feedback">${ok?'آفرین! پاسخ درست است.':'این بار پاسخ درست نبود.'} ${q.e}</p>`;document.querySelectorAll('[data-answer]').forEach(x=>x.disabled=true)});
 $('#nextQ').onclick=()=>{qi++;renderQuiz()};
}
render();