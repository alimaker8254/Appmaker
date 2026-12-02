import { useState } from 'react'
import { Activity, ArrowLeftRight, Bell, CalendarDays, ChevronLeft, CircleDollarSign, Crown, Dumbbell, Home, Mail, Menu, Settings, Shield, Shirt, Sparkles, Swords, Trophy, Users, X, Zap } from 'lucide-react'

const menu = [
  { id: 'home', label: 'داشبورد', icon: Home },
  { id: 'squad', label: 'تیم من', icon: Users },
  { id: 'tactics', label: 'تاکتیک‌ها', icon: Swords },
  { id: 'transfers', label: 'نقل‌وانتقالات', icon: ArrowLeftRight },
  { id: 'training', label: 'تمرینات', icon: Dumbbell },
  { id: 'club', label: 'باشگاه', icon: CircleDollarSign },
]
const stars = [
  { name: 'A. VARELA', role: 'دروازه‌بان', pos: 'GK', rating: 87, color: 'gold' },
  { name: 'M. SILVA', role: 'مدافع مرکزی', pos: 'CB', rating: 84, color: 'blue' },
  { name: 'K. MENSAH', role: 'هافبک مرکزی', pos: 'CM', rating: 91, color: 'purple' },
  { name: 'D. COSTA', role: 'مهاجم نوک', pos: 'ST', rating: 93, color: 'gold' },
]
export default function App() {
  const [active, setActive] = useState('home')
  const [menuOpen, setMenuOpen] = useState(false)
  const [toast, setToast] = useState('')
  const notify = (message: string) => { setToast(message); window.setTimeout(() => setToast(''), 2400) }
  return <div className="game" dir="rtl">
    <aside className={menuOpen ? 'sidebar open' : 'sidebar'}>
      <div className="brand"><div className="brand-mark"><Shield size={25}/><span>✦</span></div><div><b>TOUCHLINE</b><small>ULTIMATE MANAGER</small></div><button className="close-menu" onClick={()=>setMenuOpen(false)}><X/></button></div>
      <div className="side-label">منوی مربی</div>
      <nav className="nav-list">{menu.map(item=><button key={item.id} className={active===item.id?'nav-item active':'nav-item'} onClick={()=>{setActive(item.id);setMenuOpen(false);if(item.id!=='home')notify('این بخش در نسخه آزمایشی بعدی فعال می‌شود')}}><span className="nav-icon"><item.icon size={18}/></span>{item.label}{active===item.id&&<i/>}</button>)}</nav>
      <div className="side-spacer"/>
      <div className="season-card"><div className="season-icon"><Crown size={18}/></div><small>فصل ۲۰۲۶ / ۲۷</small><b>مسیر قهرمانی<br/>از اینجا شروع می‌شود.</b><div className="progress"><i/></div><span>پیشرفت فصل <strong>۶۸٪</strong></span></div>
      <button className="nav-item settings" onClick={()=>notify('تنظیمات در نسخه بعدی اضافه می‌شود')}><span className="nav-icon"><Settings size={18}/></span>تنظیمات</button>
      <div className="profile"><div className="avatar">AM</div><div><b>سرمربی</b><small>سطح ۱۲ · حرفه‌ای</small></div><ChevronLeft size={17}/></div>
    </aside>
    {menuOpen&&<button className="scrim" onClick={()=>setMenuOpen(false)} aria-label="بستن منو"/>}
    <main className="main">
      <header className="topbar"><div className="top-right"><button className="mobile-menu" onClick={()=>setMenuOpen(true)}><Menu/></button><div className="season-chip"><i/> فصل جدید <b>۲۰۲۶/۲۷</b></div><span className="separator"/><span className="current-page">{menu.find(x=>x.id===active)?.label}</span></div><div className="top-left"><div className="wallet"><span>₡</span><b>۲۴.۸M</b><i>+</i></div><div className="wallet gems"><Sparkles size={15}/><b>۱٬۲۵۰</b><i>+</i></div><button className="top-icon" onClick={()=>notify('پیام جدیدی نداری')}><Mail size={17}/></button><button className="top-icon bell" onClick={()=>notify('اعلان جدیدی وجود ندارد')}><Bell size={17}/><i/></button><div className="top-avatar">AM</div></div></header>
      <div className="content">
        <section className="hero">
          <div className="hero-copy"><div className="kicker"><i/> CAREER MODE <span/></div><h1>امپراتوری فوتبالی<br/><strong>خودت را بساز.</strong></h1><p>هر تصمیم تو، سرنوشت باشگاه را تغییر می‌دهد.</p><div className="hero-buttons"><button className="primary-btn" onClick={()=>notify('مدیریت ترکیب در نسخه بعدی فعال می‌شود')}>مدیریت تیم <ChevronLeft size={16}/></button><button className="secondary-btn" onClick={()=>notify('بخش تاکتیک‌ها به‌زودی آماده می‌شود')}>تغییر تاکتیک <Swords size={15}/></button></div></div>
          <div className="hero-emblem"><div className="orbit orbit-a"/><div className="orbit orbit-b"/><div className="glow"/><div className="big-crest"><div className="crest-stars">✦ ✦ ✦</div><Shield size={53} strokeWidth={1.5}/><b>NS</b><small>NORTHSTAR</small></div><span className="orbit-text">EST. 2026</span><i className="spark spark-a">✦</i><i className="spark spark-b">✧</i></div>
          <div className="hero-foot"><span><Zap size={13}/> THE ROAD TO GLORY</span><span>۰۴ / ۱۰ <i/></span></div>
        </section>
        <section className="club-stats">
          <div className="club-id"><div className="mini-crest"><Shield size={23}/><b>NS</b></div><div><small>باشگاه فعلی تو</small><b>NORTHSTAR FC</b><span><i/> آماده برای مسابقه</span></div></div>
          <div className="stat"><small>رتبه لیگ</small><b className="lime">۰۳ <sup>RD</sup></b><span>از ۲۰ تیم</span></div>
          <div className="stat"><small>قدرت تیم</small><b>۸۷.۶ <em>▲ ۲</em></b><span>امتیاز کلی</span></div>
          <div className="stat"><small>ارزش باشگاه</small><b>€ ۲۴۸M</b><span>ارزش تخمینی</span></div>
          <div className="stat confidence"><small>اعتماد هیئت‌مدیره</small><b className="lime">۸۶٪</b><div className="confidence-bar"><i/></div></div>
        </section>
        <div className="dashboard">
          <section className="panel match-panel"><div className="panel-head"><div><small className="eyebrow">UP NEXT · MATCHDAY ۱۸</small><h2>مسابقه بعدی</h2></div><span className="tag">بازی خانگی</span></div><div className="match-card"><div className="team"><div className="team-logo home-logo"><Shield size={29}/><b>NS</b></div><b>NORTHSTAR</b><small>رتبه ۳</small></div><div className="kickoff"><small>شروع مسابقه</small><b>۲۰:۴۵</b><span>امشب · ۲۱ آذر</span><i>VS</i></div><div className="team"><div className="team-logo away-logo"><Trophy size={29}/></div><b>RED WOLVES</b><small>رتبه ۵</small></div></div><div className="match-foot"><span><CalendarDays size={14}/> ورزشگاه نورت‌استار</span><button onClick={()=>notify('مرکز مسابقه در نسخه بعدی فعال می‌شود')}>آماده‌سازی مسابقه <ChevronLeft size={15}/></button></div></section>
          <section className="panel squad-panel"><div className="panel-head"><div><small className="eyebrow">SQUAD OVERVIEW</small><h2>ستاره‌های تیم</h2></div><button className="text-link" onClick={()=>notify('فهرست کامل بازیکنان در نسخه بعدی')}>مشاهده تیم <ChevronLeft size={14}/></button></div><div className="players">{stars.map(p=><div className="player" key={p.name}><div className={'player-shirt '+p.color}><Shirt size={19}/><small>{p.pos}</small></div><div className="player-name"><b>{p.name}</b><span>{p.role}</span></div><div className="rating"><b>{p.rating}</b><small>OVR</small></div><div className="rating-line"><i style={{width:p.rating+'%'}}/></div></div>)}</div></section>
          <section className="panel command-panel"><div className="panel-head"><div><small className="eyebrow">CLUB MANAGEMENT</small><h2>مرکز فرماندهی</h2></div><span className="tag">۴ مأموریت</span></div><div className="commands"><button onClick={()=>notify('تاکتیک‌ها در نسخه بعدی فعال می‌شود')}><span className="command-icon green"><Swords/></span><b>تاکتیک</b><small>آرایش و استراتژی</small><ChevronLeft/></button><button onClick={()=>notify('بازار نقل‌وانتقالات در نسخه بعدی فعال می‌شود')}><span className="command-icon blue"><ArrowLeftRight/></span><b>بازار نقل‌وانتقال</b><small>خرید و فروش بازیکن</small><ChevronLeft/></button><button onClick={()=>notify('تمرینات در نسخه بعدی فعال می‌شود')}><span className="command-icon purple"><Dumbbell/></span><b>تمرینات</b><small>آمادگی و پیشرفت</small><ChevronLeft/></button><button onClick={()=>notify('امور باشگاه در نسخه بعدی فعال می‌شود')}><span className="command-icon orange"><CircleDollarSign/></span><b>امور باشگاه</b><small>مالی و امکانات</small><ChevronLeft/></button></div></section>
          <section className="panel goals-panel"><div className="panel-head"><div><small className="eyebrow">SEASON OBJECTIVES</small><h2>اهداف فصل</h2></div><Trophy className="goal-trophy"/></div><div className="goal"><div><span>قهرمانی لیگ</span><b>۳ / ۱۰ برد</b></div><div className="goal-bar"><i style={{width:'30%'}}/></div></div><div className="goal"><div><span>توسعه استعدادها</span><b>۷۰٪</b></div><div className="goal-bar blue-bar"><i style={{width:'70%'}}/></div></div><div className="goal"><div><span>تراز مالی مثبت</span><b>۸۵٪</b></div><div className="goal-bar gold-bar"><i style={{width:'85%'}}/></div></div><button className="goal-link" onClick={()=>notify('جزئیات اهداف فصل به‌زودی')}>جزئیات مأموریت‌ها <ChevronLeft size={14}/></button></section>
        </div>
        <footer className="footer"><span>TOUCHLINE MANAGER <b>•</b> نسخه آزمایشی ۰.۱</span><span><i/> سیستم آماده است</span></footer>
      </div>
      {toast&&<div className="toast"><Activity size={16}/>{toast}</div>}
    </main>
  </div>
}
